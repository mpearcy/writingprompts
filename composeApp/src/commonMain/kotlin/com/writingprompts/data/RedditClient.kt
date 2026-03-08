package com.writingprompts.data

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

class RedditClient {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    suspend fun fetchWritingPrompts(after: String? = null, limit: Int = 100): RedditListing {
        return client.get("https://www.reddit.com/r/writingprompts/hot.json") {
            parameter("limit", limit)
            parameter("raw_json", 1)
            if (after != null) parameter("after", after)
            header("User-Agent", "WritingPromptsApp/1.0")
        }.body()
    }
}
