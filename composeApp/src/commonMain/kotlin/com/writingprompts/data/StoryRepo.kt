package com.writingprompts.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.writingprompts.db.Stories
import com.writingprompts.db.WritingPromptsDb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock

class StoryRepo(private val db: WritingPromptsDb) {
    private val queries = db.writingPromptsQueries

    fun getStoryForPrompt(promptId: String): Flow<Stories?> =
        queries.getStoryForPrompt(promptId).asFlow().mapToOneOrNull(Dispatchers.Default)

    fun saveStory(promptId: String, content: String) {
        val now = Clock.System.now().epochSeconds
        queries.upsertStory(
            prompt_id = promptId,
            content = content,
            created_at = now,
            updated_at = now
        )
    }
}
