package com.comp350sec001group2.ekhoexplorer.Business.Database.Models

import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentData
import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCategory

object PollFields {
    const val COLLECTION = "polls"
    const val PHOTOS = "photos"
    const val VOTES = "votes"

    const val OWNER_ID = "ownerId"
    const val CARD_ID = "cardId"
    const val TAXON_ID = "taxonId"
    const val COMMON_NAME = "commonName"
    const val SCIENTIFIC_NAME = "scientificName"
    const val CATEGORY = "category"
    const val PHOTO_COUNT = "photoCount"
    const val STARTS_AT = "startsAt"
    const val ENDS_AT = "endsAt"
    const val YES_COUNT = "yesCount"
    const val NO_COUNT = "noCount"
    const val STATUS = "status"
    const val CLOSED_AT = "closedAt"

    const val VOTE = "vote"
    const val VOTED_AT = "votedAt"
}

enum class PollStatus { OPEN, PASSED, FAILED, INCONCLUSIVE, CANCELLED;
    val stored: String get() = name.lowercase()

    companion object {
        fun fromStored(value: String?): PollStatus? = entries.firstOrNull { it.stored == value }
    }
}

enum class PollChoice { YES, NO }

data class Poll(
    val id: String,
    val ownerId: String,
    val cardId: String,
    val taxonId: Int?,
    val commonName: String,
    val scientificName: String,
    val category: JournalCategory,
    val photoCount: Int,
    val startsAtMillis: Long,
    val endsAtMillis: Long,
    val yesCount: Int,
    val noCount: Int,
    val status: PollStatus,
    val closedAtMillis: Long,
) {
    val totalVotes: Int get() = yesCount + noCount
}

object PollMapper : DocumentReader<Poll> {
    override fun read(doc: DocumentData): Poll {
        val categoryName = doc.string(PollFields.CATEGORY)
        val category = JournalCategory.entries.firstOrNull { it.name == categoryName }
            ?: throw doc.mismatch("field '${PollFields.CATEGORY}' has unknown category '$categoryName'")
        val statusName = doc.string(PollFields.STATUS)
        val status = PollStatus.fromStored(statusName)
            ?: throw doc.mismatch("field '${PollFields.STATUS}' has unknown status '$statusName'")
        return Poll(
            id = doc.id,
            ownerId = doc.string(PollFields.OWNER_ID),
            cardId = doc.string(PollFields.CARD_ID),
            taxonId = doc.longOrNull(PollFields.TAXON_ID)?.toInt(),
            commonName = doc.stringOrNull(PollFields.COMMON_NAME) ?: "",
            scientificName = doc.stringOrNull(PollFields.SCIENTIFIC_NAME) ?: "",
            category = category,
            photoCount = doc.int(PollFields.PHOTO_COUNT),
            startsAtMillis = doc.instantOrNull(PollFields.STARTS_AT)?.toEpochMilli() ?: 0L,
            endsAtMillis = doc.instantOrNull(PollFields.ENDS_AT)?.toEpochMilli() ?: 0L,
            yesCount = doc.longOrNull(PollFields.YES_COUNT)?.toInt() ?: 0,
            noCount = doc.longOrNull(PollFields.NO_COUNT)?.toInt() ?: 0,
            status = status,
            closedAtMillis = doc.instantOrNull(PollFields.CLOSED_AT)?.toEpochMilli() ?: 0L,
        )
    }
}

object PollVoteMapper : DocumentReader<PollChoice> {
    override fun read(doc: DocumentData): PollChoice {
        val raw = doc.string(PollFields.VOTE)
        return PollChoice.entries.firstOrNull { it.name == raw }
            ?: throw doc.mismatch("field '${PollFields.VOTE}' has unknown value '$raw'")
    }
}
