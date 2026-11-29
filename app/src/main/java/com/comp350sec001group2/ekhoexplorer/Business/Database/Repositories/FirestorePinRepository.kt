package com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPin
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetOwnPinsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPinPhotoQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPublicPinsInAreaQuery
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins.PinRepository

class FirestorePinRepository(
    private val service: FirestoreService,
    private val ownerIdProvider: () -> String = { EhkoCache.activeUser.userId },
) : PinRepository {

    override suspend fun ownPins(): List<MapPin> {
        val owner = ownerIdProvider().takeIf { it.isNotBlank() }
            ?: throw FirestoreException(FirestoreErrorKind.PERMISSION_DENIED, "Sign in to see your pins")
        return service.execute(GetOwnPinsQuery(owner))
    }

    override suspend fun publicPinsIn(cells: Set<String>): List<MapPin> = service.execute(GetPublicPinsInAreaQuery(cells))

    override suspend fun pinPhoto(pinId: String): ByteArray? = service.execute(GetPinPhotoQuery(pinId))?.bytes
}
