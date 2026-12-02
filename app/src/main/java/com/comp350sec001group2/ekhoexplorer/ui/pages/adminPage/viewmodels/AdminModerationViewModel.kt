package com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.viewmodels

import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoLoader
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.AppContainer
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.*
import com.comp350sec001group2.ekhoexplorer.EkhoApp

class AdminModerationViewModel(
    private val container: AppContainer
) : ViewModel() {

    val photos: PhotoLoader = PhotoLoader { postId, index ->
        requireAdmin()
        container.adminRepository.getReportedPhoto(postId, index)
    }

    suspend fun removeReportedPost(
        report: ContentReport,
        resolution: String
    ) {
        requireAdmin()

        container.adminRepository.removeReportedPost(
            report.id,
            EhkoCache.activeUser.userId,
            resolution
        )

        container.photoRepository.forget(report.postId)
    }

    suspend fun removeReportedPhoto(
        report: ContentReport,
        photoIndex: Int,
        expectedCount: Int,
        expectedBytes: ByteArray,
        resolution: String
    ) {
        requireAdmin()

        container.adminRepository.removeReportedPhoto(
            report.id,
            EhkoCache.activeUser.userId,
            photoIndex,
            expectedCount,
            expectedBytes,
            resolution
        )

        container.photoRepository.forget(report.postId)
    }

    private fun requireAdmin() {
        val user = EhkoCache.activeUser
        check(user.isSignedIn && user.isAdmin)
    }

    suspend fun getReportedPost(postId: String): Post? {
        requireAdmin()
        return container.adminRepository.getReportedPost(postId)
    }

    suspend fun getContentReports(): List<ContentReport> {
        requireAdmin()
        return container.adminRepository.getContentReports()
    }

    suspend fun dismissReport(
        report: ContentReport,
        resolution: String
    ) {
        requireAdmin()
        container.adminRepository.dismissContentReport(
            report.id,
            EhkoCache.activeUser.userId,
            resolution
        )
    }

    suspend fun getAppeals(): List<BanAppealRequest> {
        requireAdmin()
        return container.adminRepository.getBanAppeals()
    }

    suspend fun getUsernames(): Map<String, String> {
        requireAdmin()
        return container.adminRepository.getUsers()
            .associate { it.userId to it.username }
    }

    suspend fun getHistory(): List<ModerationAction> {
        requireAdmin()
        return container.adminRepository.getModerationHistory()
    }

    suspend fun resolveAppeal(
        appeal: BanAppealRequest,
        approved: Boolean,
        reason: String
    ) {
        requireAdmin()
        container.adminRepository.resolveBanAppeal(
            EhkoCache.activeUser.userId,
            appeal.userId,
            appeal.banActionId,
            approved,
            reason
        )
    }
}

val adminModerationViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        AdminModerationViewModel(app.container)
    }
}