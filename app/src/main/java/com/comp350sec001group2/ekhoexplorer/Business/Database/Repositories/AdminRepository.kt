package com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories

import com.google.firebase.firestore.Source
import com.comp350sec001group2.ekhoexplorer.Business.Database.Streams.ObservePendingReportsStream
import kotlinx.coroutines.flow.Flow
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPostPhotoQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.RemoveReportedPhotoCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.RemoveReportedPostCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.ResolveContentReportCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetReportedPostQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ContentReport
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.SubmitContentReportCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetContentReportsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.BanAppealRequest
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ModerationAction
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetBanAppealsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetModerationHistoryQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.ResolveBanAppealCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfile
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetUsersQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.SetUserFlagCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetAccountModerationQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.SuspendUserCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.LiftSuspensionCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.BanUserCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.UnbanUserCommand

interface AdminRepository {

    fun observePendingAppeals(): Flow<Int>

    fun observePendingReports(): Flow<Int>

    suspend fun removeReportedPost(
        reportId: String,
        adminId: String,
        resolution: String
    )

    suspend fun getReportedPhoto(
        postId: String,
        index: Int
    ): ByteArray?

    suspend fun removeReportedPhoto(
        reportId: String,
        adminId: String,
        photoIndex: Int,
        expectedCount: Int,
        expectedBytes: ByteArray,
        resolution: String
    )
    suspend fun submitContentReport(
        postId: String,
        reporterId: String,
        reason: String,
        details: String
    )

    suspend fun dismissContentReport(
        reportId: String,
        adminId: String,
        resolution: String
    )

    suspend fun getReportedPost(postId: String): Post?

    suspend fun getContentReports(): List<ContentReport>

    suspend fun getBanAppeals(): List<BanAppealRequest>

    suspend fun getModerationHistory(): List<ModerationAction>

    suspend fun resolveBanAppeal(
        adminId: String,
        userId: String,
        banActionId: String,
        approved: Boolean,
        reason: String
    )

    suspend fun banUser(
        adminId: String,
        targetUserId: String,
        reason: String
    )

    suspend fun unbanUser(
        adminId: String,
        targetUserId: String,
        reason: String
    )
    suspend fun liftSuspension(
        adminId: String,
        targetUserId: String,
        reason: String
    )

    suspend fun getUsers(): List<UserProfile>

    suspend fun setUserFlag(
        adminId: String,
        targetUserId: String,
        isFlagged: Boolean,
        reason: String
    )

    suspend fun suspendUser(
        adminId: String,
        targetUserId: String,
        suspensionDays: Int,
        reason: String
    )
}

class FirestoreAdminRepository(
    private val service: FirestoreService,
) : AdminRepository {

    override fun observePendingAppeals(): Flow<Int> =
        service.stream(ObservePendingReportsStream(appeals = true))

    override fun observePendingReports(): Flow<Int> =
        service.stream(ObservePendingReportsStream(appeals = false))

    override suspend fun removeReportedPost(
        reportId: String,
        adminId: String,
        resolution: String
    ) {
        service.execute(
            RemoveReportedPostCommand(reportId, adminId, resolution)
        )
    }

    override suspend fun getReportedPhoto(
        postId: String,
        index: Int
    ): ByteArray? =
        service.execute(
            GetPostPhotoQuery(postId, index, Source.SERVER)
        )?.bytes

    override suspend fun removeReportedPhoto(
        reportId: String,
        adminId: String,
        photoIndex: Int,
        expectedCount: Int,
        expectedBytes: ByteArray,
        resolution: String
    ) {
        service.execute(
            RemoveReportedPhotoCommand(
                reportId,
                adminId,
                photoIndex,
                expectedCount,
                expectedBytes,
                resolution
            )
        )
    }

    override suspend fun submitContentReport(
        postId: String,
        reporterId: String,
        reason: String,
        details: String
    ) {
        service.execute(
            SubmitContentReportCommand(
                postId, reporterId, reason, details
            )
        )
    }

    override suspend fun dismissContentReport(
        reportId: String,
        adminId: String,
        resolution: String
    ) {
        service.execute(
            ResolveContentReportCommand(
                reportId, adminId, resolution
            )
        )
    }

    override suspend fun getReportedPost(postId: String): Post? =
        service.execute(GetReportedPostQuery(postId))

    override suspend fun getContentReports(): List<ContentReport> =
        service.execute(GetContentReportsQuery())


    override suspend fun getBanAppeals(): List<BanAppealRequest> =
        service.execute(GetBanAppealsQuery())

    override suspend fun getModerationHistory(): List<ModerationAction> =
        service.execute(GetModerationHistoryQuery())

    override suspend fun resolveBanAppeal(
        adminId: String,
        userId: String,
        banActionId: String,
        approved: Boolean,
        reason: String
    ) {
        service.execute(
            ResolveBanAppealCommand(
                adminId, userId, banActionId, approved, reason
            )
        )
    }


    override suspend fun banUser(
        adminId: String,
        targetUserId: String,
        reason: String
    ) {
        service.execute(
            BanUserCommand(adminId, targetUserId, reason)
        )
    }

    override suspend fun unbanUser(
        adminId: String,
        targetUserId: String,
        reason: String
    ) {
        service.execute(
            UnbanUserCommand(adminId, targetUserId, reason)
        )
    }

    override suspend fun liftSuspension(
        adminId: String,
        targetUserId: String,
        reason: String
    ) {
        service.execute(
            LiftSuspensionCommand(
                adminId = adminId,
                targetUserId = targetUserId,
                reason = reason
            )
        )
    }

    override suspend fun getUsers(): List<UserProfile> {
        val users = service.execute(GetUsersQuery())

        val moderation = service.execute(GetAccountModerationQuery())
            .associateBy { it.userId }

        return users.map { user ->
            user.copy(
                isFlagged = moderation[user.userId]?.isFlagged ?: false
            )
        }
    }

    override suspend fun setUserFlag(
        adminId: String,
        targetUserId: String,
        isFlagged: Boolean,
        reason: String
    ) {
        service.execute(
            SetUserFlagCommand(
                adminId = adminId,
                targetUserId = targetUserId,
                isFlagged = isFlagged,
                reason = reason
            )
        )
    }

    override suspend fun suspendUser(
        adminId: String,
        targetUserId: String,
        suspensionDays: Int,
        reason: String
    ) {
        service.execute(
            SuspendUserCommand(
                adminId = adminId,
                targetUserId = targetUserId,
                suspensionDays = suspensionDays,
                reason = reason
            )
        )
    }
}
