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
            val listing = redditClient.fetchWritingPrompts()
            promptRepo.insertPrompts(listing.data.children.map { it.data })
            promptRepo.pruneOld()
            queries.updateLastSync(Clock.System.now().epochSeconds)
        } catch (e: Exception) {
            // Silent fail — offline or Reddit down. Cached prompts still work.
        }
    }

    fun stop() {
        syncJob?.cancel()
    }
}
