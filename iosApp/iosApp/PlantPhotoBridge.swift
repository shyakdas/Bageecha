import FirebaseAILogic
import FirebaseCore
import Foundation
import Shared
import UIKit

/// Bageecha's own camera (`PlantCameraViewController`), and Gemini through Firebase AI Logic (Gemini
/// Developer API): it names the plant on Add plant, checks a plant's health from a photo, and
/// answers the plant helper chat (streamed, so words show as they come). Photos cross to Kotlin and
/// back as base64 JPEGs, at most 768 px a side: one of Gemini's image tiles. The main model thinks at
/// its LOW level when Kotlin says so (`lowThinking`); each call's time is logged as "Bageecha AI".
final class PlantPhotoBridgeImpl: NSObject, PlantPhotoBridge {
    private static let maxSide: CGFloat = 768
    private static let quality: CGFloat = 0.85

    func takePhoto(texts: CameraTexts, animate: Bool, onDone: @escaping (String?) -> Void) {
        guard let presenter = Self.topViewController() else { return onDone(nil) }
        let camera = PlantCameraViewController(texts: texts, animate: animate) { image in
            onDone(image.flatMap(Self.smallJpeg)?.base64EncodedString())
        }
        presenter.present(camera, animated: animate)
    }

    func identify(
        photoBase64: String,
        prompt: String,
        model: String,
        lowThinking: Bool,
        onDone: @escaping (String?, String?) -> Void
    ) {
        guard FirebaseApp.app() != nil else { return onDone(nil, "not_set_up") }
        guard let data = Data(base64Encoded: photoBase64), let image = UIImage(data: data) else {
            return onDone(nil, "bad_photo")
        }
        let gemini = FirebaseAI.firebaseAI(backend: .googleAI()).generativeModel(
            modelName: model,
            generationConfig: GenerationConfig(
                responseMIMEType: "application/json",
                thinkingConfig: Self.thinking(low: lowThinking)
            )
        )
        let started = Date()
        Task {
            do {
                let response = try await gemini.generateContent(image, prompt)
                Self.logTime("Photo answer", since: started, model: model, ended: "took")
                let text = response.text
                await MainActor.run { onDone(text, text == nil ? "empty" : nil) }
            } catch {
                Self.logTime("Photo answer", since: started, model: model, ended: "failed after")
                NSLog("Bageecha AI: %@", String(describing: error))
                let problem = Self.problemCode(for: error)
                await MainActor.run { onDone(nil, problem) }
            }
        }
    }

    /// The plant helper chat: `turnsJson` is a JSON array of {"role", "text"} (role "user" or
    /// "model"), ending with the owner's question; `instructions` describe the plant and language.
    /// Each piece of the answer goes to `onChunk` as it arrives; `onDone` then gets nil, or an error code.
    func chat(
        instructions: String,
        turnsJson: String,
        model: String,
        lowThinking: Bool,
        onChunk: @escaping (String) -> Void,
        onDone: @escaping (String?) -> Void
    ) {
        guard FirebaseApp.app() != nil else { return onDone("not_set_up") }
        guard let data = turnsJson.data(using: .utf8),
              let turns = try? JSONDecoder().decode([ChatTurnJson].self, from: data) else {
            return onDone("other")
        }
        let gemini = FirebaseAI.firebaseAI(backend: .googleAI()).generativeModel(
            modelName: model,
            generationConfig: lowThinking ? GenerationConfig(thinkingConfig: Self.thinking(low: true)) : nil,
            systemInstruction: ModelContent(role: "system", parts: instructions)
        )
        // A turn may carry a photo (the owner's question about it): it goes before the words.
        let history = turns.map { turn -> ModelContent in
            var parts: [any Part] = []
            if let photo = turn.photo, let jpeg = Data(base64Encoded: photo) {
                parts.append(InlineDataPart(data: jpeg, mimeType: "image/jpeg"))
            }
            parts.append(TextPart(turn.text))
            return ModelContent(role: turn.role, parts: parts)
        }
        let started = Date()
        Task {
            do {
                var first = true
                let stream = try await gemini.generateContentStream(history)
                for try await chunk in stream {
                    guard let piece = chunk.text, !piece.isEmpty else { continue }
                    if first {
                        first = false
                        Self.logTime("Plant chat first words", since: started, model: model, ended: "after")
                    }
                    await MainActor.run { onChunk(piece) }
                }
                Self.logTime("Plant chat", since: started, model: model, ended: "took")
                await MainActor.run { onDone(nil) }
            } catch {
                Self.logTime("Plant chat", since: started, model: model, ended: "failed after")
                NSLog("Bageecha AI: %@", String(describing: error))
                let problem = Self.problemCode(for: error)
                await MainActor.run { onDone(problem) }
            }
        }
    }

    /// LOW thinking for the main model, which thinks at MEDIUM unless told; none for the lighter one.
    private static func thinking(low: Bool) -> ThinkingConfig? {
        low ? ThinkingConfig(thinkingLevel: .low) : nil
    }

    /// Writes how long a Gemini call took to the device log, such as
    /// "Bageecha AI: Plant chat took 2140 ms on gemini-3.8-flash".
    private static func logTime(_ what: String, since started: Date, model: String, ended: String) {
        let millis = Int(Date().timeIntervalSince(started) * 1000)
        NSLog("Bageecha AI: %@ %@ %ld ms on %@", what, ended, millis, model)
    }

    /// "busy: ..." when Gemini is overloaded or out of free quota, so the shared code can try again or
    /// switch to the other model; "other: ..." for anything else. The error itself follows the colon,
    /// so debug builds can show the real cause (App Check, AI Logic turned off) on the health check.
    private static func problemCode(for error: Error) -> String {
        let description = String(describing: error)
        let text = description.lowercased()
        let busyWords = ["overloaded", "try again later", "unavailable", "503", "429", "quota"]
        let code = busyWords.contains { text.contains($0) } ? "busy" : "other"
        return "\(code): \(description.prefix(500))"
    }

    /// Draws the photo upright at no more than `maxSide` a side, as a JPEG.
    private static func smallJpeg(_ image: UIImage) -> Data? {
        let longest = max(image.size.width, image.size.height)
        let scale = longest > maxSide ? maxSide / longest : 1
        let size = CGSize(width: image.size.width * scale, height: image.size.height * scale)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let resized = UIGraphicsImageRenderer(size: size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
        return resized.jpegData(compressionQuality: quality)
    }

    private static func topViewController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive }
        var top = scene?.windows.first { $0.isKeyWindow }?.rootViewController
        while let presented = top?.presentedViewController { top = presented }
        return top
    }
}

/// One chat message as the Kotlin side sends it.
private struct ChatTurnJson: Decodable {
    let role: String
    let text: String
    /// A JPEG, base64, when the owner sent a photo with this question.
    let photo: String?
}
