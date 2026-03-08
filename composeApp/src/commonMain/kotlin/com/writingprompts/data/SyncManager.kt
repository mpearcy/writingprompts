package com.writingprompts.data

import com.writingprompts.db.WritingPromptsDb
import kotlinx.coroutines.*
import kotlinx.datetime.Clock

class SyncManager(
    private val db: WritingPromptsDb,
    private val redditClient: RedditClient,
    private val promptRepo: PromptRepo
) {
    private val queries = db.writingPromptsQueries
    private var syncJob: Job? = null

    fun startPeriodicSync(scope: CoroutineScope, intervalMs: Long = 30 * 60 * 1000L) {
        syncJob?.cancel()
        syncJob = scope.launch {
            while (isActive) {
                syncNow()
                delay(intervalMs)
            }
        }
    }

    suspend fun syncNow() {
        try {
            println("WritingPrompts: Starting sync...")
            val listing = redditClient.fetchWritingPrompts()
            val posts = listing.data.children.map { it.data }
            println("WritingPrompts: Fetched ${posts.size} posts from Reddit")
            promptRepo.insertPrompts(posts)
            promptRepo.pruneOld()
            queries.updateLastSync(Clock.System.now().epochSeconds)
            println("WritingPrompts: Sync complete")
        } catch (e: Exception) {
            println("WritingPrompts: Sync failed - ${e::class.simpleName}: ${e.message}")
            e.printStackTrace()
        }
    }

    fun stop() {
        syncJob?.cancel()
    }
}
