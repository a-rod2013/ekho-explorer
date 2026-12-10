
package com.comp350sec001group2.ekhoexplorer.Business.Database.Models

object PostFields {
    const val COLLECTION = "posts"
    const val USER_ID = "userId"
    const val USERNAME = "username"
    const val AVATAR_URL = "avatarUrl"
    const val IMAGE_URLS = "imageUrls"
    const val CAPTION = "caption"
    const val UP_COUNT = "upCount"
    const val DOWN_COUNT = "downCount"
    const val COMMENT_COUNT = "commentCount"

    const val PHOTO_COUNT = "photoCount"
    const val CREATED_AT = "createdAt"

    // Controls whether a post is eligible for the public activity feed.
    const val IS_PUBLIC = "isPublic"

    /** Absent on normal posts. */
    const val TYPE = "type"
    const val POLL_ID = "pollId"
    const val TYPE_VERIFICATION = "verification"
}
