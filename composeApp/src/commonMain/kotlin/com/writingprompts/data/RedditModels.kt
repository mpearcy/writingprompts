package com.writingprompts.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RedditListing(
    val data: RedditListingData
)

@Serializable
data class RedditListingData(
    val children: List<RedditChild>,
    val after: String? = null
)

@Serializable
data class RedditChild(
    val data: RedditPost
)

@Serializable
data class RedditPost(
    val id: String,
    val title: String,
    val author: String,
    val permalink: String,
    val score: Int,
    @SerialName("created_utc") val createdUtc: Double,
    @SerialName("link_flair_text") val linkFlairText: String? = null
)
