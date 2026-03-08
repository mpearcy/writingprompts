package com.writingprompts.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.writingprompts.db.Prompts
import com.writingprompts.db.WritingPromptsDb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock

class PromptRepo(private val db: WritingPromptsDb) {
    private val queries = db.writingPromptsQueries

    fun getActivePrompts(): Flow<List<Prompts>> =
        queries.getActivePrompts().asFlow().mapToList(Dispatchers.Default)

    fun getCompletedPrompts(): Flow<List<Prompts>> =
        queries.getCompletedPrompts().asFlow().mapToList(Dispatchers.Default)

    fun getPromptById(id: String): Flow<Prompts?> =
        queries.getPromptById(id).asFlow().mapToOneOrNull(Dispatchers.Default)

    fun markCompleted(id: String) = queries.markCompleted(id)
    fun markActive(id: String) = queries.markActive(id)

    fun insertPrompts(posts: List<RedditPost>) {
        val now = Clock.System.now().epochSeconds
        db.transaction {
            posts.filter { it.linkFlairText == "Writing Prompt" || it.title.startsWith("[WP]") }
                .forEach { post ->
                    queries.insertPrompt(
                        id = post.id,
                        title = post.title,
                        author = post.author,
                        reddit_url = "https://reddit.com${post.permalink}",
                        score = post.score.toLong(),
                        fetched_at = now
                    )
                }
        }
    }

    fun pruneOld() {
        val thirtyDaysAgo = Clock.System.now().epochSeconds - (30 * 24 * 60 * 60)
        queries.pruneOldPrompts(thirtyDaysAgo)
    }
}
