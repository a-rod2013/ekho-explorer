package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.google.firebase.Timestamp
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalObservationFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPin
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPinMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PhotoFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PinFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostPhotoMapper

class GetOwnPinsQuery(private val ownerId: String, private val limit: Int = 500) : FirestoreQuery<List<MapPin>>() {
    override suspend fun run(db: FirestoreContext): List<MapPin> =
        db.getDocuments(db.collection(PinFields.COLLECTION).whereEqualTo(PinFields.OWNER_ID, ownerId), limit, MapPinMapper)
}

class GetPublicPinsInAreaQuery(private val cells: Set<String>, private val limit: Int = 200) : FirestoreQuery<List<MapPin>>() {
    override suspend fun run(db: FirestoreContext): List<MapPin> {
        if (cells.isEmpty()) return emptyList()
        return db.getDocuments(
            db.collection(PinFields.COLLECTION)
                .whereEqualTo(PinFields.VISIBILITY, JournalObservationFields.PUBLIC)
                .whereIn(PinFields.GEOHASH, cells.toList())
                .whereGreaterThan(PinFields.EXPIRES_AT, Timestamp.now()),
            limit,
            MapPinMapper,
        )
    }
}

class GetJournalPrivateQuery(private val ownerId: String) : FirestoreQuery<Boolean>() {
    override suspend fun run(db: FirestoreContext): Boolean =
        db.getDocument(db.document("users", ownerId), JournalPrivateReader) ?: false
}

private object JournalPrivateReader : com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader<Boolean> {
    override fun read(doc: com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentData): Boolean =
        doc.booleanOrNull("journalPrivate") ?: false
}

class GetPinPhotoQuery(private val pinId: String) : FirestoreQuery<PostPhoto?>() {
    override suspend fun run(db: FirestoreContext): PostPhoto? =
        db.getDocument(db.document(PinFields.COLLECTION, pinId, PinFields.PHOTO, "0"), PostPhotoMapper)
}
