package com.bageecha.core.data

/**
 * Where each owner's data lives in Firestore. Everything an owner writes sits under `users/{uid}`,
 * and the security rules (docs/firestore.rules) let only that owner read or write it.
 */
object OwnerPaths {
    fun beds(uid: String) = "users/$uid/beds"

    fun bed(uid: String, bedId: String) = "${beds(uid)}/$bedId"

    fun plants(uid: String) = "users/$uid/plants"

    fun plant(uid: String, plantId: String) = "${plants(uid)}/$plantId"

    fun events(uid: String, plantId: String) = "${plant(uid, plantId)}/events"

    fun event(uid: String, plantId: String, eventId: String) = "${events(uid, plantId)}/$eventId"

    /** Each plant's own photo, kept apart from the plant so lists of plants stay small. */
    fun plantPhotos(uid: String) = "users/$uid/plantPhotos"

    fun plantPhoto(uid: String, plantId: String) = "${plantPhotos(uid)}/$plantId"

    fun reminders(uid: String) = "users/$uid/reminders"

    fun reminder(uid: String, reminderId: String) = "${reminders(uid)}/$reminderId"

    /** Plus status, written only by the server or by hand in the console. The owner can read it. */
    fun plus(uid: String) = "plus/$uid"
}
