import AVFoundation
import Foundation
import Shared
import Speech

/// Speech to text for the plant helper's microphone button, with Apple's Speech framework. It asks
/// for speech recognition and microphone access the first time, shows the words as they come, and
/// stops by itself when the person pauses.
final class SpeechBridgeImpl: NSObject, SpeechBridge {
    /// How long to wait for the first words, and how long a pause ends listening.
    private static let firstWordsSeconds: TimeInterval = 6
    private static let pauseSeconds: TimeInterval = 2

    private let audio = AVAudioEngine()
    private var request: SFSpeechAudioBufferRecognitionRequest?
    private var task: SFSpeechRecognitionTask?
    private var silence: Timer?
    private var heard = ""
    /// Counts listen and stop calls, so a stop during the permission questions cancels that listen.
    private var attempt = 0
    private var onDone: ((String?, String?) -> Void)?

    func isAvailable(languageTag: String) -> Bool {
        Self.recognizer(for: languageTag) != nil
    }

    func listen(
        languageTag: String,
        onWords: @escaping (String) -> Void,
        onDone: @escaping (String?, String?) -> Void
    ) {
        stop()
        let current = attempt
        SFSpeechRecognizer.requestAuthorization { status in
            DispatchQueue.main.async {
                guard current == self.attempt else { return onDone(nil, nil) }
                guard status == .authorized else { return onDone(nil, "denied") }
                AVAudioSession.sharedInstance().requestRecordPermission { granted in
                    DispatchQueue.main.async {
                        guard current == self.attempt else { return onDone(nil, nil) }
                        guard granted else { return onDone(nil, "denied") }
                        self.start(languageTag: languageTag, onWords: onWords, onDone: onDone)
                    }
                }
            }
        }
    }

    func stop() {
        attempt += 1
        finish(problem: nil)
    }

    private func start(
        languageTag: String,
        onWords: @escaping (String) -> Void,
        onDone: @escaping (String?, String?) -> Void
    ) {
        guard let recognizer = Self.recognizer(for: languageTag), recognizer.isAvailable else {
            return onDone(nil, "unavailable")
        }
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.record, mode: .measurement, options: .duckOthers)
            try session.setActive(true, options: .notifyOthersOnDeactivation)
        } catch {
            return onDone(nil, "other")
        }
        let request = SFSpeechAudioBufferRecognitionRequest()
        request.shouldReportPartialResults = true
        let input = audio.inputNode
        input.installTap(onBus: 0, bufferSize: 1024, format: input.outputFormat(forBus: 0)) { buffer, _ in
            request.append(buffer)
        }
        audio.prepare()
        do {
            try audio.start()
        } catch {
            input.removeTap(onBus: 0)
            try? session.setActive(false, options: .notifyOthersOnDeactivation)
            return onDone(nil, "other")
        }
        heard = ""
        self.request = request
        self.onDone = onDone
        task = recognizer.recognitionTask(with: request) { [weak self] result, error in
            DispatchQueue.main.async {
                guard let self, self.onDone != nil else { return }
                if let result {
                    self.heard = result.bestTranscription.formattedString
                    onWords(self.heard)
                    if result.isFinal { return self.finish(problem: nil) }
                    self.waitForPause(Self.pauseSeconds)
                } else if error != nil {
                    self.finish(problem: self.heard.isEmpty ? "other" : nil)
                }
            }
        }
        waitForPause(Self.firstWordsSeconds)
    }

    /// Ends listening after `seconds` with no new words.
    private func waitForPause(_ seconds: TimeInterval) {
        silence?.invalidate()
        silence = Timer.scheduledTimer(withTimeInterval: seconds, repeats: false) { [weak self] _ in
            self?.finish(problem: nil)
        }
    }

    /// Stops the microphone and hands back what was heard, once.
    private func finish(problem: String?) {
        guard let callback = onDone else { return }
        onDone = nil
        silence?.invalidate()
        silence = nil
        if audio.isRunning { audio.stop() }
        audio.inputNode.removeTap(onBus: 0)
        request?.endAudio()
        task?.cancel()
        request = nil
        task = nil
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
        let words = heard.trimmingCharacters(in: .whitespacesAndNewlines)
        callback(words.isEmpty ? nil : words, problem)
    }

    /// Apple's recognizer for the app language, preferring its Indian English or Indian-language
    /// version (en-IN, hi-IN …), or nil where Apple has none.
    private static func recognizer(for languageTag: String) -> SFSpeechRecognizer? {
        let locales = SFSpeechRecognizer.supportedLocales()
        let wanted = locales.first { normalized($0.identifier) == "\(languageTag)-in" }
            ?? locales.first { normalized($0.identifier).hasPrefix("\(languageTag)-") }
        return wanted.flatMap { SFSpeechRecognizer(locale: $0) }
    }

    private static func normalized(_ identifier: String) -> String {
        identifier.replacingOccurrences(of: "_", with: "-").lowercased()
    }
}
