package com.comp350sec001group2.ekhoexplorer.ui.pages.journal

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoErrorKind


fun FirestoreErrorKind.journalMessage(): String = when (this) {
    FirestoreErrorKind.UNAVAILABLE, FirestoreErrorKind.TIMEOUT ->
        "There is no connection right now. Check your network and try again."
    FirestoreErrorKind.PERMISSION_DENIED -> "You do not have permission to do that."
    FirestoreErrorKind.UNAUTHENTICATED -> "Sign in again to use your journal."
    FirestoreErrorKind.NOT_FOUND -> "That is no longer available."
    FirestoreErrorKind.INVALID_ARGUMENT -> "Something in this entry is not valid. Please check it and try again."
    FirestoreErrorKind.RESOURCE_EXHAUSTED -> "Too many requests right now. Please try again in a moment."
    FirestoreErrorKind.PRECONDITION_FAILED ->
        "The journal is not ready yet. A database index may be missing or still being built. Try again in a few minutes."
    FirestoreErrorKind.ALREADY_EXISTS,
    FirestoreErrorKind.CONTENTION,
    FirestoreErrorKind.SCHEMA_MISMATCH,
    FirestoreErrorKind.UNKNOWN,
        -> "Something went wrong. Please try again."
}

fun PhotoErrorKind.journalMessage(): String = when (this) {
    PhotoErrorKind.UNSUPPORTED_TYPE -> "Only JPEG, PNG and WebP pictures can be used."
    PhotoErrorKind.INVALID_IMAGE -> "One of the pictures could not be read."
    PhotoErrorKind.INPUT_TOO_LARGE -> "One of the pictures is too large."
    PhotoErrorKind.TOO_DETAILED -> "One of the pictures is too detailed to shrink enough. Try another."
    PhotoErrorKind.TOO_MANY_PHOTOS -> "An observation can have at most 3 pictures."
}

fun noteProblem(text: String): String? {
    val trimmed = text.trim()
    return when {
        trimmed.isEmpty() -> "Write something first."
        trimmed.length > 500 -> "A note can be at most 500 characters."
        else -> null
    }
}
