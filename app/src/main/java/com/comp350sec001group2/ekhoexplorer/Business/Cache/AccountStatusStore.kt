package com.comp350sec001group2.ekhoexplorer.Business.Cache

import android.content.Context

class AccountStatusStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("ekho_account_status", Context.MODE_PRIVATE)

    fun restore(user: ActiveUser): ActiveUser {
        return user.copy(
            accountStatus = prefs.getString(
                "${user.userId}_status", "active"
            ) ?: "active",
            suspendedUntil = prefs.getLong(
                "${user.userId}_expiration", 0L
            ).takeIf { it > 0L }
        )
    }

    fun save(userId: String, status: String, expiration: Long?) {
        prefs.edit()
            .putString("${userId}_status", status)
            .putLong("${userId}_expiration", expiration ?: 0L)
            .apply()
    }
}