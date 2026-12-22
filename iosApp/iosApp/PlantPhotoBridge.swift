import FirebaseAILogic
import FirebaseCore
import Foundation
import Shared
import UIKit

/// Bageecha's own camera (`PlantCameraViewController`), and Gemini through Firebase AI Logic (Gemini
/// Developer API): it names the plant on Add plant, checks a plant's health from a photo, and
/// answers the plant helper chat. Photos cross to Kotlin and back as base64 JPEGs.
final class PlantPhotoBridgeImpl: NSObject, PlantPhotoBridge {
    private static let maxSide: CGFloat = 1024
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
        onDone: @escaping (String?, String?) -> Void
    ) {
        guard FirebaseApp.app() != nil else { return onDone(nil, "not_set_up") }
        guard let data = Data(base64Encoded: photoBase64), let image = UIImage(data: data) else {
            return onDone(nil, "bad_photo")
        }
        let gemini = FirebaseAI.firebaseAI(backend: .googleAI()).generativeModel(
            modelName: model,
            generationConfig: GenerationConfig(responseMIMEType: "application/json")
        )
        Task {
            do {
                let response = try await gemini.generateContent(image, prompt)
                let text = response.text
                await MainActor.run { onDone(text, text == nil ? "empty" : nil) }
            } catch {
                NSLog("Bageecha AI: %@", String(describing: error))
                let problem = Self.problemCode(for: error)
                await MainActor.run { onDone(nil, problem) }
            }
        }
    }

    /// The plant helper chat: `turnsJson` is a JSON array of {"role", "text"} (role "user" or
    /// "model"), ending with the owner's question; `instructions` describe the plant and language.
    func chat(
        instructions: String,
        turnsJson: String,
        model: String,
        onDone: @escaping (String?, String?) -> Void
    ) {
        guard FirebaseApp.app() != nil else { return onDone(nil, "not_set_up") }
        guard let data = turnsJson.data(using: .utf8),
              let turns = try? JSONDecoder().decode([ChatTurnJson].self, from: data) else {
            return onDone(nil, "other")
        }
        let gemini = FirebaseAI.firebaseAI(backend: .googleAI()).generativeModel(
            modelName: model,
            systemInstruction: ModelContent(role: "system", parts: instructions)
        )
        let history = turns.map { ModelContent(role: $0.role, parts: $0.text) }
        Task {
            do {
                let response = try await gemini.generateContent(history)
                let text = response.text?.trimmingCharacters(in: .whitespacesAndNewlines)
                let answer = (text?.isEmpty ?? true) ? nil : text
                await MainActor.run { onDone(answer, answer == nil ? "empty" : nil) }
            } catch {
                NSLog("Bageecha AI: %@", String(describing: error))
                let problem = Self.problemCode(for: error)
                await MainActor.run { onDone(nil, problem) }
            }
        }
    }

    /// "busy" when Gemini is overloaded or out of free quota, so the shared code can try again or
    /// switch to the lighter model; "other" for anything else.
    private static func problemCode(for error: Error) -> String {
        let text = String(describing: error).lowercased()
        let busyWords = ["overloaded", "try again later", "unavailable", "503", "429", "quota"]
        return busyWords.contains { text.contains($0) } ? "busy" : "other"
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
}
