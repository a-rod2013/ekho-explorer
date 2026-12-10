package com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfile
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.AdminRepository
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache

data class AdminUserManagementUiState(
    val users: List<UserProfile> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val roleFilter: String = "All",
    val isSubmitting: Boolean = false,
    val actionError: String? = null,
    val errorMessage: String? = null
) {
    val filteredUsers: List<UserProfile>
        get() = users.filter { user ->
            val matchesSearch = user.username.contains(
                searchQuery.trim(), ignoreCase = true
            )

            val matchesRole = when (roleFilter) {
                "Admin" -> user.permission == "admin"
                "General" -> user.permission == "user"
                else -> true
            }

            matchesSearch && matchesRole
        }
}

class AdminUserManagementViewModel(
    private val repository: AdminRepository
) : ViewModel() {

    private val mutableState =
        MutableStateFlow(AdminUserManagementUiState())

    val uiState = mutableState.asStateFlow()

    init {
        loadUsers()
    }

    fun loadUsers() {
        mutableState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                users = emptyList()
            )
        }

        viewModelScope.launch {
            try {
                val users = repository.getUsers()

                mutableState.update {
                    it.copy(
                        users = users,
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "AdminUserManagement",
                    "Could not load users",
                    e
                )

                mutableState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Could not load users."
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(value: String) {
        mutableState.update {
            it.copy(searchQuery = value)
        }
    }

    fun onRoleFilterChange(value: String) {
        mutableState.update {
            it.copy(roleFilter = value)
        }
    }

    fun setUserFlag(user: UserProfile, reason: String) {
        if (mutableState.value.isSubmitting) return

        val admin = EhkoCache.activeUser

        if (!admin.isSignedIn || !admin.isAdmin) return

        if (reason.trim().length !in 1..500) {
            mutableState.update {
                it.copy(
                    actionError = "Reason must contain 1 to 500 characters."
                )
            }
            return
        }

        mutableState.update {
            it.copy(isSubmitting = true, actionError = null)
        }

        viewModelScope.launch {
            try {
                repository.setUserFlag(
                    adminId = admin.userId,
                    targetUserId = user.userId,
                    isFlagged = !user.isFlagged,
                    reason = reason.trim()
                )

                mutableState.update {
                    it.copy(isSubmitting = false)
                }

                loadUsers()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("AdminUserManagement", "Could not update flag", e)

                mutableState.update {
                    it.copy(
                        isSubmitting = false,
                        actionError = "Could not update account flag."
                    )
                }
            }
        }
    }

    fun setUserBan(user: UserProfile, reason: String) {
        if (mutableState.value.isSubmitting) return

        val admin = EhkoCache.activeUser

        if (!admin.isSignedIn || !admin.isAdmin) return
        if (user.permission == "admin") return

        if (reason.trim().length !in 1..500) {
            mutableState.update {
                it.copy(
                    actionError = "Reason must contain 1 to 500 characters."
                )
            }
            return
        }

        mutableState.update {
            it.copy(isSubmitting = true, actionError = null)
        }

        viewModelScope.launch {
            try {
                if (user.effectiveAccountStatus == "banned") {
                    repository.unbanUser(
                        admin.userId, user.userId, reason.trim()
                    )
                } else {
                    repository.banUser(
                        admin.userId, user.userId, reason.trim()
                    )
                }

                mutableState.update {
                    it.copy(isSubmitting = false)
                }

                loadUsers()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("AdminUserManagement", "Could not update ban", e)

                mutableState.update {
                    it.copy(
                        isSubmitting = false,
                        actionError = "Could not update account ban."
                    )
                }
            }
        }
    }

    fun liftSuspension(user: UserProfile, reason: String) {
        if (mutableState.value.isSubmitting) return

        val admin = EhkoCache.activeUser

        if (!admin.isSignedIn || !admin.isAdmin) return

        if (reason.trim().length !in 1..500) {
            mutableState.update {
                it.copy(
                    actionError = "Reason must contain 1 to 500 characters."
                )
            }
            return
        }

        mutableState.update {
            it.copy(isSubmitting = true, actionError = null)
        }

        viewModelScope.launch {
            try {
                repository.liftSuspension(
                    adminId = admin.userId,
                    targetUserId = user.userId,
                    reason = reason.trim()
                )

                mutableState.update {
                    it.copy(isSubmitting = false)
                }

                loadUsers()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "AdminUserManagement",
                    "Could not lift suspension",
                    e
                )

                mutableState.update {
                    it.copy(
                        isSubmitting = false,
                        actionError = "Could not lift suspension."
                    )
                }
            }
        }
    }

    fun suspendUser(
        user: UserProfile,
        suspensionDays: Int,
        reason: String
    ) {
        if (mutableState.value.isSubmitting) return

        val admin = EhkoCache.activeUser

        if (!admin.isSignedIn || !admin.isAdmin) return

        if (reason.trim().length !in 1..500) {
            mutableState.update {
                it.copy(
                    actionError = "Reason must contain 1 to 500 characters."
                )
            }
            return
        }

        mutableState.update {
            it.copy(isSubmitting = true, actionError = null)
        }

        viewModelScope.launch {
            try {
                repository.suspendUser(
                    adminId = admin.userId,
                    targetUserId = user.userId,
                    suspensionDays = suspensionDays,
                    reason = reason.trim()
                )

                mutableState.update {
                    it.copy(isSubmitting = false)
                }

                loadUsers()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.w(
                    "AdminUserManagement",
                    "Could not suspend account",
                    e
                )

                mutableState.update {
                    it.copy(
                        isSubmitting = false,
                        actionError = "Could not suspend account."
                    )
                }
            }
        }
    }
}

val adminUserManagementViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp

        AdminUserManagementViewModel(
            repository = app.container.adminRepository
        )
    }
}
