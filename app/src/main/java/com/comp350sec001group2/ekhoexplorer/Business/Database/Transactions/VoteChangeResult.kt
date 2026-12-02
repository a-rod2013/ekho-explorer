package com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote

/** Identifies the committed vote transition and its notification event. */
data class VoteChangeResult(
    val previousVote: Vote,
    val vote: Vote,
    val previousEventId: String?,
    val eventId: String?,
)
