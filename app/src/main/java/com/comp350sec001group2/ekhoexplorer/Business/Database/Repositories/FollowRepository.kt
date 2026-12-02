package com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.SetFollowCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.IsFollowingQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowStatsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.FollowStats

class FollowRepository(
    private val service: FirestoreService
) {
    suspend fun setFollowing(targetUserId: String, follow: Boolean) {
        val me = EhkoCache.activeUser

        require(me.isSignedIn)
        require(!follow || me.canInteract) {
            "Following users is temporarily restricted."
        }

        service.execute(
            SetFollowCommand(me.userId, targetUserId, follow)
        )
    }

    suspend fun isFollowing(targetUserId: String): Boolean {
        val me = EhkoCache.activeUser

        if (!me.isSignedIn || me.userId == targetUserId) return false

        return service.execute(
            IsFollowingQuery(me.userId, targetUserId)
        )
    }

    suspend fun getStats(userId: String): FollowStats {
        return service.execute(GetFollowStatsQuery(userId))
    }
}
