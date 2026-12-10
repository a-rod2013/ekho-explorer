package com.comp350sec001group2.ekhoexplorer.Business.Feed

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollStatus
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class FeedRankingTest {

    private val now = 1_000L
    private val following = setOf("followed")

    @Test
    fun `all four groups follow the required order regardless of age`() {
        val posts = listOf(
            post("ordinary", "other", createdAt = 900L),
            post("followed-post", "followed", createdAt = 800L),
            post("other-poll", "other", "p2", createdAt = 200L),
            post("followed-poll", "followed", "p1", createdAt = 100L),
        )
        val polls = listOf(poll("p1"), poll("p2")).associateBy { it.id }

        val result = posts.sortedWith(
            FeedRanking.comparator(following, polls, now),
        )

        assertEquals(
            listOf(
                "followed-poll",
                "other-poll",
                "followed-post",
                "ordinary",
            ),
            result.map { it.id },
        )
    }

    @Test
    fun `poll expiring exactly now loses active priority`() {
        assertEquals(
            FeedPriority.FOLLOWED_POST,
            FeedRanking.priority(
                post("post", "followed", "p1"),
                following,
                mapOf("p1" to poll("p1", endsAt = now)),
                now,
            ),
        )
    }

    @Test
    fun `every closed status loses active priority`() {
        PollStatus.entries.filter { it != PollStatus.OPEN }.forEach { status ->
            assertEquals(
                FeedPriority.OTHER_POST,
                FeedRanking.priority(
                    post("post", "other", "p1"),
                    following,
                    mapOf("p1" to poll("p1", status = status)),
                    now,
                ),
            )
        }
    }

    @Test
    fun `missing poll does not receive active priority`() {
        assertEquals(
            FeedPriority.OTHER_POST,
            FeedRanking.priority(
                post("post", "other", "missing"),
                following,
                emptyMap(),
                now,
            ),
        )
    }

    @Test
    fun `each group uses newest first with deterministic ties`() {
        val posts = listOf(
            post("z", "other", createdAt = 100L),
            post("b", "other", createdAt = 200L),
            post("a", "other", createdAt = 200L),
        )

        val result = posts.sortedWith(
            FeedRanking.comparator(following, emptyMap(), now),
        )

        assertEquals(listOf("a", "b", "z"), result.map { it.id })
    }

    private fun post(
        id: String,
        author: String,
        pollId: String = "",
        createdAt: Long = 0L,
    ) = Post(
        id = id,
        username = author,
        avatarUrl = null,
        imageUrls = emptyList(),
        caption = "",
        upCount = 0,
        downCount = 0,
        userId = author,
        type = if (pollId.isEmpty()) "" else PostFields.TYPE_VERIFICATION,
        pollId = pollId,
        createdAtMillis = createdAt,
    )

    private fun poll(
        id: String,
        endsAt: Long = now + 1_000L,
        status: PollStatus = PollStatus.OPEN,
    ) = Poll(
        id = id,
        ownerId = "author",
        cardId = "1",
        taxonId = 1,
        commonName = "",
        scientificName = "",
        category = JournalCategory.entries.first(),
        photoCount = 1,
        startsAtMillis = 0L,
        endsAtMillis = endsAt,
        yesCount = 0,
        noCount = 0,
        status = status,
        closedAtMillis = 0L,
    )
}
