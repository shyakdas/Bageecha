import AVFoundation
import PhotosUI
import Shared
import UIKit

/// Bageecha's own camera, full screen, the same as on Android: the live picture with a leaf-green
/// frame to fit the plant in, a big round shutter, the light and "Pick from gallery"; then the
/// photo with Use photo and Retake. `onDone` gets the photo, or nil when the person closes it.
/// The words come from the shared app in its language (`CameraTexts`).
final class PlantCameraViewController: UIViewController {
    private enum Mode {
        case starting, live, review, message
    }

    private let texts: CameraTexts
    private let animate: Bool
    private let onDone: (UIImage?) -> Void

    private let session = AVCaptureSession()
    private let photoOutput = AVCapturePhotoOutput()
    private let sessionQueue = DispatchQueue(label: "io.github.shyakdas.bageecha.camera")
    private let captureHandler = PhotoCaptureHandler()
    private var camera: AVCaptureDevice?
    private var previewLayer: AVCaptureVideoPreviewLayer?
    private var photo: UIImage?
    private var configured = false
    private var finished = false

    private let previewView = UIView()
    private let reviewView = UIImageView()
    private let frameGuide = UIView()
    private let hintPill = UIView()
    private let hintLabel = UILabel()
    private let guideStack = UIStackView()
    private let messageCard = UIStackView()
    private let messageTitle = UILabel()
    private let messageBody = UILabel()
    private let shutterButton = UIButton(type: .custom)
    private let shutterCore = UIView()
    private let shutterSpinner = UIActivityIndicatorView(style: .medium)
    private let loadingSpinner = UIActivityIndicatorView(style: .large)
    private let bottomStack = UIStackView()
    private let reviewControls = UIStackView()
    private lazy var closeButton = CameraStyle.roundButton(symbol: "xmark", label: self.texts.close)
    private lazy var lightButton = CameraStyle.roundButton(symbol: "flashlight.off.fill", label: self.texts.lightOn)
    private lazy var galleryButton = CameraStyle.pillButton(
        self.texts.gallery, symbol: "photo.on.rectangle", background: CameraStyle.control, foreground: .white
    )
    private lazy var retakeButton = CameraStyle.pillButton(
        self.texts.retake, symbol: "arrow.counterclockwise", background: CameraStyle.control, foreground: .white
    )
    private lazy var useButton = CameraStyle.pillButton(
        self.texts.usePhoto, symbol: "checkmark", background: CameraStyle.lime, foreground: CameraStyle.onLime
    )
    private lazy var settingsButton = CameraStyle.pillButton(
        self.texts.openSettings, symbol: nil, background: CameraStyle.forestFill, foreground: .white
    )

    init(texts: CameraTexts, animate: Bool, onDone: @escaping (UIImage?) -> Void) {
        self.texts = texts
        self.animate = animate
        self.onDone = onDone
        super.init(nibName: nil, bundle: nil)
        modalPresentationStyle = .fullScreen
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not used")
    }

    override var prefersStatusBarHidden: Bool { true }

    override var supportedInterfaceOrientations: UIInterfaceOrientationMask { .portrait }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = CameraStyle.dark
        buildViews()
        layoutViews()
        show(.starting)
        checkAccess()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        previewLayer?.frame = previewView.bounds
    }

    override func viewDidDisappear(_ animated: Bool) {
        super.viewDidDisappear(animated)
        stopSession()
    }

    // MARK: Camera

    private func checkAccess() {
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized:
            startCamera()
        case .notDetermined:
            AVCaptureDevice.requestAccess(for: .video) { [weak self] granted in
                Task { @MainActor in self?.accessAnswered(granted) }
            }
        default:
            showNoAccess()
        }
    }

    private func accessAnswered(_ granted: Bool) {
        if granted { startCamera() } else { showNoAccess() }
    }

    private func startCamera() {
        if !configured {
            guard let device = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back),
                  let input = try? AVCaptureDeviceInput(device: device) else {
                return showMessage(texts.unavailable, settings: false)
            }
            session.beginConfiguration()
            session.sessionPreset = .photo
            guard session.canAddInput(input), session.canAddOutput(photoOutput) else {
                session.commitConfiguration()
                return showMessage(texts.unavailable, settings: false)
            }
            session.addInput(input)
            session.addOutput(photoOutput)
            session.commitConfiguration()
            if let connection = photoOutput.connection(with: .video) { Self.makePortrait(connection) }
            let layer = AVCaptureVideoPreviewLayer(session: session)
            layer.videoGravity = .resizeAspectFill
            layer.frame = previewView.bounds
            if let connection = layer.connection { Self.makePortrait(connection) }
            previewView.layer.addSublayer(layer)
            previewLayer = layer
            camera = device
            configured = true
        }
        hintLabel.text = texts.hint
        show(.live)
        updateLightButton(on: false)
        sessionQueue.async { [session] in
            if !session.isRunning { session.startRunning() }
        }
    }

    private func stopSession() {
        sessionQueue.async { [session] in
            if session.isRunning { session.stopRunning() }
        }
    }

    private static func makePortrait(_ connection: AVCaptureConnection) {
        if #available(iOS 17.0, *) {
            if connection.isVideoRotationAngleSupported(90) { connection.videoRotationAngle = 90 }
        } else if connection.isVideoOrientationSupported {
            connection.videoOrientation = .portrait
        }
    }

    // MARK: Actions

    @objc private func closeTapped() {
        finish(with: nil)
    }

    @objc private func shutterTapped() {
        guard configured, session.isRunning else { return }
        shutterButton.isEnabled = false
        galleryButton.isEnabled = false
        shutterSpinner.startAnimating()
        captureHandler.onImage = { [weak self] image in
            Task { @MainActor in self?.shotTaken(image) }
        }
        photoOutput.capturePhoto(with: AVCapturePhotoSettings(), delegate: captureHandler)
    }

    private func shotTaken(_ image: UIImage?) {
        shutterSpinner.stopAnimating()
        galleryButton.isEnabled = true
        guard let image else {
            hintLabel.text = texts.failed
            shutterButton.isEnabled = true
            return
        }
        showReview(image)
    }

    @objc private func lightTapped() {
        guard let camera, camera.hasTorch else { return }
        let turnOn = camera.torchMode != .on
        do {
            try camera.lockForConfiguration()
            camera.torchMode = turnOn ? .on : .off
            camera.unlockForConfiguration()
        } catch {
            return
        }
        updateLightButton(on: turnOn)
    }

    @objc private func galleryTapped() {
        var config = PHPickerConfiguration()
        config.filter = .images
        config.selectionLimit = 1
        let picker = PHPickerViewController(configuration: config)
        picker.delegate = self
        present(picker, animated: animate)
    }

    fileprivate func galleryLoaded(_ image: UIImage?) {
        loadingSpinner.stopAnimating()
        if let image {
            showReview(image)
        } else {
            hintLabel.text = texts.failed
        }
    }

    @objc private func retakeTapped() {
        photo = nil
        reviewView.image = nil
        if configured {
            startCamera()
        } else {
            checkAccess()
        }
    }

    @objc private func useTapped() {
        finish(with: photo)
    }

    @objc private func settingsTapped() {
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        UIApplication.shared.open(url)
    }

    private func finish(with image: UIImage?) {
        guard !finished else { return }
        finished = true
        stopSession()
        let done = onDone
        dismiss(animated: animate) { done(image) }
    }

    // MARK: What shows

    private func show(_ mode: Mode) {
        let live = mode == .live || mode == .starting
        previewView.isHidden = !live
        guideStack.isHidden = !live
        shutterButton.isHidden = !live
        shutterButton.isEnabled = mode == .live
        galleryButton.isHidden = mode == .review
        galleryButton.isEnabled = true
        reviewControls.isHidden = mode != .review
        reviewView.isHidden = mode != .review
        messageCard.isHidden = mode != .message
        lightButton.isHidden = !(mode == .live && camera?.hasTorch == true)
    }

    private func showReview(_ image: UIImage) {
        photo = image
        reviewView.image = image
        stopSession()
        show(.review)
        UIAccessibility.post(notification: .screenChanged, argument: useButton)
    }

    private func showNoAccess() {
        showMessage(texts.accessSettings, settings: true)
    }

    private func showMessage(_ body: String, settings: Bool) {
        messageTitle.isHidden = !settings
        messageBody.text = body
        settingsButton.isHidden = !settings
        show(.message)
        UIAccessibility.post(notification: .screenChanged, argument: messageCard)
    }

    private func updateLightButton(on: Bool) {
        var config = lightButton.configuration
        config?.image = UIImage(
            systemName: on ? "flashlight.on.fill" : "flashlight.off.fill",
            withConfiguration: CameraStyle.symbolSize
        )
        config?.baseBackgroundColor = on ? CameraStyle.lime : CameraStyle.control
        config?.baseForegroundColor = on ? CameraStyle.onLime : .white
        lightButton.configuration = config
        lightButton.accessibilityLabel = on ? texts.lightOff : texts.lightOn
    }

    // MARK: Building the screen

    private func buildViews() {
        [previewView, reviewView, guideStack, messageCard, bottomStack, closeButton, lightButton, loadingSpinner]
            .forEach { subview in
                subview.translatesAutoresizingMaskIntoConstraints = false
                view.addSubview(subview)
            }
        previewView.backgroundColor = CameraStyle.dark
        reviewView.contentMode = .scaleAspectFit
        loadingSpinner.color = .white
        loadingSpinner.hidesWhenStopped = true

        hintLabel.font = UIFont.preferredFont(forTextStyle: .headline)
        hintLabel.adjustsFontForContentSizeCategory = true
        hintLabel.textColor = .white
        hintLabel.textAlignment = .center
        hintLabel.numberOfLines = 0
        hintLabel.text = texts.hint
        hintLabel.translatesAutoresizingMaskIntoConstraints = false
        hintPill.backgroundColor = CameraStyle.dark.withAlphaComponent(0.6)
        hintPill.layer.cornerRadius = 20
        hintPill.addSubview(hintLabel)
        frameGuide.layer.borderColor = CameraStyle.lime.cgColor
        frameGuide.layer.borderWidth = 3
        frameGuide.layer.cornerRadius = 32
        frameGuide.isAccessibilityElement = false
        guideStack.axis = .vertical
        guideStack.alignment = .center
        guideStack.spacing = 14
        guideStack.addArrangedSubview(hintPill)
        guideStack.addArrangedSubview(frameGuide)

        buildMessageCard()
        buildShutter()
        buildBottomControls()

        closeButton.addTarget(self, action: #selector(closeTapped), for: .touchUpInside)
        lightButton.addTarget(self, action: #selector(lightTapped), for: .touchUpInside)
    }

    private func buildMessageCard() {
        messageCard.axis = .vertical
        messageCard.spacing = 12
        messageCard.backgroundColor = CameraStyle.card
        messageCard.layer.cornerRadius = 24
        messageCard.isLayoutMarginsRelativeArrangement = true
        messageCard.directionalLayoutMargins = NSDirectionalEdgeInsets(top: 20, leading: 20, bottom: 20, trailing: 20)
        messageTitle.text = texts.accessTitle
        messageTitle.font = UIFont.preferredFont(forTextStyle: .title3)
        messageTitle.textColor = CameraStyle.forest
        messageBody.font = UIFont.preferredFont(forTextStyle: .body)
        messageBody.textColor = CameraStyle.inkSoft
        [messageTitle, messageBody].forEach { label in
            label.numberOfLines = 0
            label.adjustsFontForContentSizeCategory = true
        }
        messageCard.addArrangedSubview(messageTitle)
        messageCard.addArrangedSubview(messageBody)
        messageCard.addArrangedSubview(settingsButton)
        settingsButton.addTarget(self, action: #selector(settingsTapped), for: .touchUpInside)
    }

    private func buildShutter() {
        shutterButton.translatesAutoresizingMaskIntoConstraints = false
        shutterButton.layer.cornerRadius = CameraStyle.shutterSize / 2
        shutterButton.layer.borderWidth = 4
        shutterButton.layer.borderColor = UIColor.white.cgColor
        shutterButton.accessibilityLabel = texts.shutter
        shutterCore.translatesAutoresizingMaskIntoConstraints = false
        shutterCore.backgroundColor = CameraStyle.lime
        shutterCore.layer.cornerRadius = CameraStyle.shutterSize / 2 - 7
        shutterCore.isUserInteractionEnabled = false
        shutterSpinner.translatesAutoresizingMaskIntoConstraints = false
        shutterSpinner.color = CameraStyle.onLime
        shutterSpinner.hidesWhenStopped = true
        shutterButton.addSubview(shutterCore)
        shutterButton.addSubview(shutterSpinner)
        NSLayoutConstraint.activate([
            shutterButton.widthAnchor.constraint(equalToConstant: CameraStyle.shutterSize),
            shutterButton.heightAnchor.constraint(equalToConstant: CameraStyle.shutterSize),
            shutterCore.topAnchor.constraint(equalTo: shutterButton.topAnchor, constant: 7),
            shutterCore.leadingAnchor.constraint(equalTo: shutterButton.leadingAnchor, constant: 7),
            shutterCore.trailingAnchor.constraint(equalTo: shutterButton.trailingAnchor, constant: -7),
            shutterCore.bottomAnchor.constraint(equalTo: shutterButton.bottomAnchor, constant: -7),
            shutterSpinner.centerXAnchor.constraint(equalTo: shutterButton.centerXAnchor),
            shutterSpinner.centerYAnchor.constraint(equalTo: shutterButton.centerYAnchor),
        ])
        shutterButton.addTarget(self, action: #selector(shutterTapped), for: .touchUpInside)
    }

    private func buildBottomControls() {
        reviewControls.axis = .horizontal
        reviewControls.spacing = 12
        reviewControls.distribution = .fillEqually
        reviewControls.addArrangedSubview(retakeButton)
        reviewControls.addArrangedSubview(useButton)
        bottomStack.axis = .vertical
        bottomStack.alignment = .center
        bottomStack.spacing = 16
        bottomStack.addArrangedSubview(shutterButton)
        bottomStack.addArrangedSubview(galleryButton)
        bottomStack.addArrangedSubview(reviewControls)
        galleryButton.addTarget(self, action: #selector(galleryTapped), for: .touchUpInside)
        retakeButton.addTarget(self, action: #selector(retakeTapped), for: .touchUpInside)
        useButton.addTarget(self, action: #selector(useTapped), for: .touchUpInside)
    }

    private func layoutViews() {
        let safe = view.safeAreaLayoutGuide
        let middle = UILayoutGuide()
        view.addLayoutGuide(middle)
        // The frame is 84% of the width and 5:4 tall, smaller where the screen is short.
        let frameWidth = frameGuide.widthAnchor.constraint(equalTo: view.widthAnchor, multiplier: 0.84)
        frameWidth.priority = .defaultHigh
        NSLayoutConstraint.activate([
            previewView.topAnchor.constraint(equalTo: view.topAnchor),
            previewView.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            previewView.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            previewView.bottomAnchor.constraint(equalTo: view.bottomAnchor),
            reviewView.topAnchor.constraint(equalTo: view.topAnchor),
            reviewView.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            reviewView.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            reviewView.bottomAnchor.constraint(equalTo: view.bottomAnchor),

            closeButton.topAnchor.constraint(equalTo: safe.topAnchor, constant: 16),
            closeButton.leadingAnchor.constraint(equalTo: safe.leadingAnchor, constant: 16),
            lightButton.topAnchor.constraint(equalTo: safe.topAnchor, constant: 16),
            lightButton.trailingAnchor.constraint(equalTo: safe.trailingAnchor, constant: -16),

            bottomStack.centerXAnchor.constraint(equalTo: view.centerXAnchor),
            bottomStack.leadingAnchor.constraint(greaterThanOrEqualTo: safe.leadingAnchor, constant: 16),
            bottomStack.bottomAnchor.constraint(equalTo: safe.bottomAnchor, constant: -16),
            reviewControls.widthAnchor.constraint(equalTo: view.widthAnchor, constant: -32),

            middle.topAnchor.constraint(equalTo: closeButton.bottomAnchor, constant: 12),
            middle.bottomAnchor.constraint(equalTo: bottomStack.topAnchor, constant: -12),
            middle.leadingAnchor.constraint(equalTo: safe.leadingAnchor, constant: 16),
            middle.trailingAnchor.constraint(equalTo: safe.trailingAnchor, constant: -16),

            guideStack.centerXAnchor.constraint(equalTo: middle.centerXAnchor),
            guideStack.centerYAnchor.constraint(equalTo: middle.centerYAnchor),
            guideStack.topAnchor.constraint(greaterThanOrEqualTo: middle.topAnchor),
            guideStack.bottomAnchor.constraint(lessThanOrEqualTo: middle.bottomAnchor),
            guideStack.widthAnchor.constraint(lessThanOrEqualTo: middle.widthAnchor),
            frameWidth,
            frameGuide.widthAnchor.constraint(lessThanOrEqualTo: view.widthAnchor, multiplier: 0.84),
            frameGuide.heightAnchor.constraint(equalTo: frameGuide.widthAnchor, multiplier: 1.25),
            hintPill.widthAnchor.constraint(lessThanOrEqualTo: middle.widthAnchor),
            hintLabel.topAnchor.constraint(equalTo: hintPill.topAnchor, constant: 8),
            hintLabel.bottomAnchor.constraint(equalTo: hintPill.bottomAnchor, constant: -8),
            hintLabel.leadingAnchor.constraint(equalTo: hintPill.leadingAnchor, constant: 16),
            hintLabel.trailingAnchor.constraint(equalTo: hintPill.trailingAnchor, constant: -16),

            messageCard.centerYAnchor.constraint(equalTo: middle.centerYAnchor),
            messageCard.leadingAnchor.constraint(equalTo: middle.leadingAnchor),
            messageCard.trailingAnchor.constraint(equalTo: middle.trailingAnchor),

            loadingSpinner.centerXAnchor.constraint(equalTo: view.centerXAnchor),
            loadingSpinner.centerYAnchor.constraint(equalTo: view.centerYAnchor),
        ])
    }
}

extension PlantCameraViewController: PHPickerViewControllerDelegate {
    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        picker.dismiss(animated: animate)
        guard let provider = results.first?.itemProvider, provider.canLoadObject(ofClass: UIImage.self) else {
            return
        }
        loadingSpinner.startAnimating()
        provider.loadObject(ofClass: UIImage.self) { [weak self] object, _ in
            let image = object as? UIImage
            Task { @MainActor in self?.galleryLoaded(image) }
        }
    }
}

/// Receives the shot from AVFoundation (on its own queue) and hands it on as a `UIImage`.
private final class PhotoCaptureHandler: NSObject, AVCapturePhotoCaptureDelegate {
    var onImage: ((UIImage?) -> Void)?

    func photoOutput(_ output: AVCapturePhotoOutput, didFinishProcessingPhoto photo: AVCapturePhoto, error: Error?) {
        let image = error == nil ? photo.fileDataRepresentation().flatMap { UIImage(data: $0) } : nil
        onImage?(image)
    }
}

/// Bageecha's colours and button styles for the camera (the same tokens as `ui/theme/Color.kt`).
private enum CameraStyle {
    static let dark = rgb(0x0B1F16)
    static let lime = rgb(0xC8F169)
    static let onLime = rgb(0x0E3B2A)
    static let control = UIColor.white.withAlphaComponent(0.16)
    static let forestFill = UIColor { $0.userInterfaceStyle == .dark ? CameraStyle.rgb(0x1B5741) : CameraStyle.rgb(0x0E3B2A) }
    static let forest = UIColor { $0.userInterfaceStyle == .dark ? CameraStyle.rgb(0xD3EBDB) : CameraStyle.rgb(0x0E3B2A) }
    static let inkSoft = UIColor { $0.userInterfaceStyle == .dark ? CameraStyle.rgb(0xA9B8AE) : CameraStyle.rgb(0x5B6B60) }
    static let card = UIColor { $0.userInterfaceStyle == .dark ? CameraStyle.rgb(0x16231C) : UIColor.white }
    static let shutterSize: CGFloat = 84
    static let symbolSize = UIImage.SymbolConfiguration(pointSize: 22, weight: .semibold)

    static func rgb(_ hex: UInt32) -> UIColor {
        UIColor(
            red: CGFloat((hex >> 16) & 0xFF) / 255,
            green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255,
            alpha: 1
        )
    }

    /// A 56-point round button with a symbol, on see-through white.
    static func roundButton(symbol: String, label: String) -> UIButton {
        var config = UIButton.Configuration.filled()
        config.image = UIImage(systemName: symbol, withConfiguration: symbolSize)
        config.baseBackgroundColor = control
        config.baseForegroundColor = .white
        config.cornerStyle = .capsule
        let button = UIButton(configuration: config)
        button.accessibilityLabel = label
        button.translatesAutoresizingMaskIntoConstraints = false
        NSLayoutConstraint.activate([
            button.widthAnchor.constraint(equalToConstant: 56),
            button.heightAnchor.constraint(equalToConstant: 56),
        ])
        return button
    }

    /// A big rounded button with a title (and a symbol), at least 56 points tall.
    static func pillButton(_ title: String, symbol: String?, background: UIColor, foreground: UIColor) -> UIButton {
        var config = UIButton.Configuration.filled()
        config.title = title
        if let symbol { config.image = UIImage(systemName: symbol) }
        config.imagePadding = 8
        config.baseBackgroundColor = background
        config.baseForegroundColor = foreground
        config.cornerStyle = .large
        config.contentInsets = NSDirectionalEdgeInsets(top: 14, leading: 20, bottom: 14, trailing: 20)
        config.titleLineBreakMode = .byWordWrapping
        config.titleTextAttributesTransformer = UIConfigurationTextAttributesTransformer { incoming in
            var outgoing = incoming
            outgoing.font = UIFont.preferredFont(forTextStyle: .headline)
            return outgoing
        }
        let button = UIButton(configuration: config)
        button.translatesAutoresizingMaskIntoConstraints = false
        button.heightAnchor.constraint(greaterThanOrEqualToConstant: 56).isActive = true
        return button
    }
}
