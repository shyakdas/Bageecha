package com.bageecha.platform

/**
 * What the iOS app's Swift code gives the shared app: Firebase Auth, Cloud Firestore and Google
 * Sign-In run in Swift with the official Firebase iOS SDK (Swift Package Manager), and talk to
 * Kotlin through these small interfaces. Data crosses as JSON strings, so no Firebase type leaks
 * into the shared code. Errors are short codes: wrong_code, too_many, not_set_up, cancelled, other.
 */
interface BridgeListener {
    fun remove()
}

interface AuthBridge {
    /** The signed-in owner as JSON (uid, name, method: "google" or "phone"), or null. */
    fun currentUser(): String?

    /** Calls [onChange] with the owner JSON (or null) now and on every sign-in change. */
    fun listen(onChange: (String?) -> Unit): BridgeListener

    /** Texts a code; [onDone] gets the verification id, or an error code. */
    fun sendCode(phoneNumber: String, onDone: (String?, String?) -> Unit)

    /** [onDone] gets null on success, or an error code. */
    fun verifyCode(verificationId: String, code: String, onDone: (String?) -> Unit)

    /** Shows Google's sign-in sheet; [onDone] gets null on success, or an error code. */
    fun signInWithGoogle(onDone: (String?) -> Unit)

    fun signOut()
}

interface FirestoreBridge {
    /** [onChange] gets a JSON array of {"id", "fields"}, or an error message. */
    fun listenCollection(path: String, onChange: (String?, String?) -> Unit): BridgeListener

    /** [onChange] gets {"id", "fields"}, both arguments null while the document doesn't exist, or an error. */
    fun listenDocument(path: String, onChange: (String?, String?) -> Unit): BridgeListener

    /** Merges the JSON fields into the document. [onFailed] is called only if the cloud refuses it. */
    fun mergeDocument(path: String, json: String, onFailed: (String) -> Unit)

    fun deleteDocument(path: String, onFailed: (String) -> Unit)

    // Not newId: Objective-C treats names starting with "new" as owning, so Kotlin renames them.
    fun makeId(): String
}

/** The words on Bageecha's own camera screen, in the app's language (the Swift side draws it). */
@Suppress("LongParameterList")
class CameraTexts(
    val hint: String,
    val failed: String,
    val close: String,
    val shutter: String,
    val lightOn: String,
    val lightOff: String,
    val gallery: String,
    val usePhoto: String,
    val retake: String,
    val accessTitle: String,
    val accessSettings: String,
    val openSettings: String,
    val unavailable: String,
)

interface PlantPhotoBridge {
    /**
     * Shows Bageecha's own camera full screen (AVFoundation), with "Pick from gallery" too; [animate]
     * is false when motion should be cut down. [onDone] gets the photo as a base64 JPEG, or null
     * if the person closed the camera.
     */
    fun takePhoto(texts: CameraTexts, animate: Boolean, onDone: (String?) -> Unit)

    /**
     * Asks Gemini [model] about the photo through Firebase AI Logic, for a JSON answer (the plant's
     * name, or its health); [lowThinking] sets the model's thinking level to LOW. [onDone] gets the
     * answer text, or null and an error code.
     */
    fun identify(
        photoBase64: String,
        prompt: String,
        model: String,
        lowThinking: Boolean,
        onDone: (String?, String?) -> Unit,
    )

    /**
     * Continues a plant helper chat with Gemini [model] through Firebase AI Logic, streaming the
     * answer. [instructions] go in as the system instruction; [turnsJson] is a JSON array of
     * {"role": "user" or "model", "text"}, ending with the owner's question; [lowThinking] sets the
     * model's thinking level to LOW. [onChunk] gets each new piece of the answer as it arrives, on the
     * main thread; then [onDone] gets null when the answer is complete, or an error code.
     */
    @Suppress("LongParameterList") // Swift implements it; each argument is one plain value or callback.
    fun chat(
        instructions: String,
        turnsJson: String,
        model: String,
        lowThinking: Boolean,
        onChunk: (String) -> Unit,
        onDone: (String?) -> Unit,
    )
}

/** Speech to text with Apple's Speech framework, for the plant helper's microphone button. */
interface SpeechBridge {
    /** Whether speech in [languageTag] (BCP 47, such as "hi") can be turned into text on this phone. */
    fun isAvailable(languageTag: String): Boolean

    /**
     * Asks for speech recognition and microphone access the first time, then listens until the
     * person pauses or [stop] is called. [onWords] gets the words heard so far; [onDone] gets the
     * final words (or null) and an error code (denied, unavailable, other) or null.
     */
    fun listen(languageTag: String, onWords: (String) -> Unit, onDone: (String?, String?) -> Unit)

    /** Stops listening and calls the listen call's onDone before returning. */
    fun stop()
}

/**
 * The phone's rough location for Today's weather, from CoreLocation in Swift (approximate accuracy,
 * "While using the app"). Statuses: "granted", "not_asked", or "denied" (only Settings can change it).
 */
interface LocationBridge {
    fun authorization(): String

    /** Calls [onChange] with the status now and whenever it changes, also after a visit to Settings. */
    fun listenAuthorization(onChange: (String) -> Unit): BridgeListener

    /** Shows iOS's location prompt; the answer comes through [listenAuthorization]. */
    fun requestPermission()

    /** One rough fix named by CLGeocoder; [onDone] gets {"latitude", "longitude", "name", "region"}, or null. */
    fun locate(onDone: (String?) -> Unit)

    /** Opens Bageecha's page in Settings. */
    fun openSettings()
}
