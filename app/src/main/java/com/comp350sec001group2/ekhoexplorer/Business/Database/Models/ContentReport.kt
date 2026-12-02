package com.comp350sec001group2.ekhoexplorer.Business.Database.Models

object ContentReportFields {
    const val COLLECTION = "contentReports"

    val reasons = listOf(
        "Inappropriate content",
        "Harassment or bullying",
        "Spam or misleading content",
        "Inaccurate species identification"
    )

    fun reportId(postId: String, reporterId: String): String =
        "${postId}_${reporterId}"
}

data class ContentReport(
    val id: String,
    val postId: String,
    val reporterId: String,
    val authorId: String,
    val reason: String,
    val details: String,
    val status: String,
    val createdAt: java.time.Instant?,
    val resolvedBy: String? = null,
    val resolution: String? = null
)