# WritingPrompts Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Build a minimal KMP writing app that fetches Reddit r/writingprompts and provides a distraction-free story editor.

**Architecture:** Compose Multiplatform for shared UI across Android and Desktop. SQLDelight for local persistence. Ktor for Reddit API. Single shared module with platform-specific entry points.

**Tech Stack:** Kotlin 2.1+, Compose Multiplatform 1.7+, SQLDelight 2.0+, Ktor 3.0+, Kotlinx Coroutines, Kotlinx Serialization

---

### Task 1: Project Scaffolding

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts` (root)
- Create: `gradle.properties`
- Create: `gradle/libs.versions.toml`
- Create: `composeApp/build.gradle.kts`
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/App.kt`
- Create: `composeApp/src/androidMain/kotlin/com/writingprompts/MainActivity.kt`
- Create: `composeApp/src/androidMain/AndroidManifest.xml`
- Create: `composeApp/src/desktopMain/kotlin/com/writingprompts/Main.kt`

**Step 1: Create version catalog**

```toml
# gradle/libs.versions.toml
[versions]
kotlin = "2.1.10"
compose-multiplatform = "1.7.3"
sqldelight = "2.0.2"
ktor = "3.0.3"
kotlinx-coroutines = "1.9.0"
kotlinx-serialization = "1.7.3"
kotlinx-datetime = "0.6.1"
android-compileSdk = "35"
android-minSdk = "26"
android-targetSdk = "35"

[libraries]
ktor-client-core = { module = "io.ktor:ktor-client-core", version.ref = "ktor" }
ktor-client-cio = { module = "io.ktor:ktor-client-cio", version.ref = "ktor" }
ktor-client-content-negotiation = { module = "io.ktor:ktor-client-content-negotiation", version.ref = "ktor" }
ktor-serialization-json = { module = "io.ktor:ktor-serialization-kotlinx-json", version.ref = "ktor" }
sqldelight-runtime = { module = "app.cash.sqldelight:runtime", version.ref = "sqldelight" }
sqldelight-coroutines = { module = "app.cash.sqldelight:coroutines-extensions", version.ref = "sqldelight" }
sqldelight-android-driver = { module = "app.cash.sqldelight:android-driver", version.ref = "sqldelight" }
sqldelight-jvm-driver = { module = "app.cash.sqldelight:sqlite-driver", version.ref = "sqldelight" }
kotlinx-coroutines-core = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-core", version.ref = "kotlinx-coroutines" }
kotlinx-coroutines-swing = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-swing", version.ref = "kotlinx-coroutines" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "kotlinx-serialization" }
kotlinx-datetime = { module = "org.jetbrains.kotlinx:kotlinx-datetime", version.ref = "kotlinx-datetime" }

[plugins]
kotlin-multiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
compose-multiplatform = { id = "org.jetbrains.compose", version.ref = "compose-multiplatform" }
compose-compiler = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
sqldelight = { id = "app.cash.sqldelight", version.ref = "sqldelight" }
android-application = { id = "com.android.application", version = "8.7.3" }
```

**Step 2: Create root build.gradle.kts**

```kotlin
// build.gradle.kts
plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.android.application) apply false
}
```

**Step 3: Create settings.gradle.kts**

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolution {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "writingprompts"
include(":composeApp")
```

**Step 4: Create gradle.properties**

```properties
# gradle.properties
org.gradle.jvmargs=-Xmx2048M -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
```

**Step 5: Create composeApp/build.gradle.kts**

```kotlin
// composeApp/build.gradle.kts
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.android.application)
}

kotlin {
    androidTarget()
    jvm("desktop")

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.json)
                implementation(libs.sqldelight.runtime)
                implementation(libs.sqldelight.coroutines)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.datetime)
            }
        }
        val androidMain by getting {
            dependencies {
                implementation(libs.ktor.client.cio)
                implementation(libs.sqldelight.android.driver)
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.ktor.client.cio)
                implementation(libs.sqldelight.jvm.driver)
                implementation(libs.kotlinx.coroutines.swing)
            }
        }
    }
}

android {
    namespace = "com.writingprompts"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "com.writingprompts"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
}

compose.desktop {
    application {
        mainClass = "com.writingprompts.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Deb)
            packageName = "WritingPrompts"
            packageVersion = "1.0.0"
        }
    }
}

sqldelight {
    databases {
        create("WritingPromptsDb") {
            packageName.set("com.writingprompts.db")
        }
    }
}
```

**Step 6: Create placeholder App.kt**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/App.kt
package com.writingprompts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

@Composable
fun App() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "WritingPrompts",
            color = Color.White,
            fontFamily = FontFamily.Monospace
        )
    }
}
```

**Step 7: Create Android entry point**

```xml
<!-- composeApp/src/androidMain/AndroidManifest.xml -->
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <application
        android:allowBackup="true"
        android:label="WritingPrompts"
        android:theme="@android:style/Theme.Material.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

```kotlin
// composeApp/src/androidMain/kotlin/com/writingprompts/MainActivity.kt
package com.writingprompts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}
```

**Step 8: Create Desktop entry point**

```kotlin
// composeApp/src/desktopMain/kotlin/com/writingprompts/Main.kt
package com.writingprompts

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "WritingPrompts"
    ) {
        App()
    }
}
```

**Step 9: Build and verify**

Run: `./gradlew composeApp:desktopRun` (desktop) or `./gradlew composeApp:assembleDebug` (android)
Expected: App launches with black screen and "WritingPrompts" text.

**Step 10: Commit**

```bash
git add -A
git commit -m "feat: scaffold KMP project with Compose Multiplatform"
```

---

### Task 2: SQLDelight Database Schema

**Files:**
- Create: `composeApp/src/commonMain/sqldelight/com/writingprompts/db/WritingPrompts.sq`
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/db/DriverFactory.kt`
- Create: `composeApp/src/androidMain/kotlin/com/writingprompts/db/DriverFactory.android.kt`
- Create: `composeApp/src/desktopMain/kotlin/com/writingprompts/db/DriverFactory.desktop.kt`

**Step 1: Create SQL schema and queries**

```sql
-- composeApp/src/commonMain/sqldelight/com/writingprompts/db/WritingPrompts.sq

CREATE TABLE prompts (
    id TEXT NOT NULL PRIMARY KEY,
    title TEXT NOT NULL,
    author TEXT NOT NULL,
    reddit_url TEXT NOT NULL,
    score INTEGER NOT NULL DEFAULT 0,
    fetched_at INTEGER NOT NULL,
    is_completed INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE stories (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    prompt_id TEXT NOT NULL REFERENCES prompts(id),
    content TEXT NOT NULL DEFAULT '',
    created_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL
);

CREATE TABLE app_state (
    id INTEGER NOT NULL PRIMARY KEY DEFAULT 1,
    last_prompt_id TEXT,
    last_sync_at INTEGER NOT NULL DEFAULT 0
);

-- Insert default app state row
INSERT OR IGNORE INTO app_state(id, last_prompt_id, last_sync_at) VALUES(1, NULL, 0);

-- Prompt queries
getActivePrompts:
SELECT * FROM prompts WHERE is_completed = 0 ORDER BY score DESC;

getCompletedPrompts:
SELECT * FROM prompts WHERE is_completed = 1 ORDER BY score DESC;

getPromptById:
SELECT * FROM prompts WHERE id = ?;

insertPrompt:
INSERT OR IGNORE INTO prompts(id, title, author, reddit_url, score, fetched_at, is_completed)
VALUES(?, ?, ?, ?, ?, ?, 0);

markCompleted:
UPDATE prompts SET is_completed = 1 WHERE id = ?;

markActive:
UPDATE prompts SET is_completed = 0 WHERE id = ?;

pruneOldPrompts:
DELETE FROM prompts WHERE is_completed = 0 AND fetched_at < ? AND id NOT IN (SELECT prompt_id FROM stories);

-- Story queries
getStoryForPrompt:
SELECT * FROM stories WHERE prompt_id = ?;

upsertStory:
INSERT INTO stories(prompt_id, content, created_at, updated_at)
VALUES(?, ?, ?, ?)
ON CONFLICT(prompt_id) DO UPDATE SET content = excluded.content, updated_at = excluded.updated_at;

-- App state queries
getAppState:
SELECT * FROM app_state WHERE id = 1;

updateLastPrompt:
UPDATE app_state SET last_prompt_id = ? WHERE id = 1;

updateLastSync:
UPDATE app_state SET last_sync_at = ? WHERE id = 1;
```

**Step 2: Create expect/actual DriverFactory**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/db/DriverFactory.kt
package com.writingprompts.db

import app.cash.sqldelight.db.SqlDriver

expect class DriverFactory {
    fun createDriver(): SqlDriver
}
```

```kotlin
// composeApp/src/androidMain/kotlin/com/writingprompts/db/DriverFactory.android.kt
package com.writingprompts.db

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

actual class DriverFactory(private val context: Context) {
    actual fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(WritingPromptsDb.Schema, context, "writingprompts.db")
    }
}
```

```kotlin
// composeApp/src/desktopMain/kotlin/com/writingprompts/db/DriverFactory.desktop.kt
package com.writingprompts.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File

actual class DriverFactory {
    actual fun createDriver(): SqlDriver {
        val dbDir = File(System.getProperty("user.home"), ".writingprompts")
        dbDir.mkdirs()
        val dbPath = File(dbDir, "writingprompts.db").absolutePath
        val driver = JdbcSqliteDriver("jdbc:sqlite:$dbPath")
        WritingPromptsDb.Schema.create(driver)
        return driver
    }
}
```

**Step 3: Build to verify schema compiles**

Run: `./gradlew composeApp:compileKotlinDesktop`
Expected: BUILD SUCCESS — SQLDelight generates type-safe Kotlin from .sq file.

**Step 4: Commit**

```bash
git add -A
git commit -m "feat: add SQLDelight database schema and platform drivers"
```

---

### Task 3: Reddit API Client

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/data/RedditModels.kt`
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/data/RedditClient.kt`

**Step 1: Create Reddit API response models**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/data/RedditModels.kt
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
```

**Step 2: Create Reddit client**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/data/RedditClient.kt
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
```

**Step 3: Build to verify**

Run: `./gradlew composeApp:compileKotlinDesktop`
Expected: BUILD SUCCESS

**Step 4: Commit**

```bash
git add -A
git commit -m "feat: add Reddit API client with Ktor and serialization models"
```

---

### Task 4: Repositories (PromptRepo & StoryRepo)

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/data/PromptRepo.kt`
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/data/StoryRepo.kt`

**Step 1: Create PromptRepo**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/data/PromptRepo.kt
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
```

**Step 2: Create StoryRepo**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/data/StoryRepo.kt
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
```

**Step 3: Build to verify**

Run: `./gradlew composeApp:compileKotlinDesktop`
Expected: BUILD SUCCESS

**Step 4: Commit**

```bash
git add -A
git commit -m "feat: add PromptRepo and StoryRepo for data access"
```

---

### Task 5: Sync Manager

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/data/SyncManager.kt`

**Step 1: Create SyncManager**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/data/SyncManager.kt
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
            // Silent fail — we're offline or Reddit is down. Existing cached prompts still work.
        }
    }

    fun stop() {
        syncJob?.cancel()
    }
}
```

**Step 2: Build to verify**

Run: `./gradlew composeApp:compileKotlinDesktop`
Expected: BUILD SUCCESS

**Step 3: Commit**

```bash
git add -A
git commit -m "feat: add SyncManager for periodic Reddit prompt fetching"
```

---

### Task 6: App ViewModel

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/ui/AppViewModel.kt`

**Step 1: Create ViewModel**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/ui/AppViewModel.kt
package com.writingprompts.ui

import com.writingprompts.data.*
import com.writingprompts.db.Prompts
import com.writingprompts.db.WritingPromptsDb
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

enum class BrowseMode { ACTIVE, COMPLETED }

data class AppUiState(
    val currentPrompt: Prompts? = null,
    val storyText: String = "",
    val promptIndex: Int = 0,
    val promptCount: Int = 0,
    val browseMode: BrowseMode = BrowseMode.ACTIVE,
    val showHelp: Boolean = false
)

class AppViewModel(
    private val db: WritingPromptsDb,
    private val scope: CoroutineScope
) {
    private val promptRepo = PromptRepo(db)
    private val storyRepo = StoryRepo(db)
    private val redditClient = RedditClient()
    private val syncManager = SyncManager(db, redditClient, promptRepo)
    private val queries = db.writingPromptsQueries

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private var activePrompts = listOf<Prompts>()
    private var completedPrompts = listOf<Prompts>()
    private var autoSaveJob: Job? = null

    fun init() {
        // Observe active prompts
        promptRepo.getActivePrompts().onEach { prompts ->
            activePrompts = prompts
            if (_state.value.browseMode == BrowseMode.ACTIVE) {
                updateCurrentPrompt()
            }
        }.launchIn(scope)

        // Observe completed prompts
        promptRepo.getCompletedPrompts().onEach { prompts ->
            completedPrompts = prompts
            if (_state.value.browseMode == BrowseMode.COMPLETED) {
                updateCurrentPrompt()
            }
        }.launchIn(scope)

        // Restore last viewed prompt
        scope.launch {
            val appState = queries.getAppState().executeAsOneOrNull()
            if (appState?.last_prompt_id != null) {
                val prompts = activePrompts.ifEmpty { completedPrompts }
                val idx = prompts.indexOfFirst { it.id == appState.last_prompt_id }
                if (idx >= 0) {
                    _state.update { it.copy(promptIndex = idx) }
                }
            }
            updateCurrentPrompt()
        }

        // Start sync
        syncManager.startPeriodicSync(scope)
        scope.launch { syncManager.syncNow() }
    }

    private fun currentList(): List<Prompts> =
        if (_state.value.browseMode == BrowseMode.ACTIVE) activePrompts else completedPrompts

    private fun updateCurrentPrompt() {
        val list = currentList()
        val idx = _state.value.promptIndex.coerceIn(0, (list.size - 1).coerceAtLeast(0))
        val prompt = list.getOrNull(idx)
        _state.update { it.copy(currentPrompt = prompt, promptIndex = idx, promptCount = list.size) }

        // Load story for this prompt
        if (prompt != null) {
            queries.updateLastPrompt(prompt.id)
            scope.launch {
                storyRepo.getStoryForPrompt(prompt.id).first().let { story ->
                    _state.update { it.copy(storyText = story?.content ?: "") }
                }
            }
        }
    }

    fun navigateLeft() {
        val list = currentList()
        if (list.isEmpty()) return
        val newIdx = (_state.value.promptIndex - 1).coerceAtLeast(0)
        _state.update { it.copy(promptIndex = newIdx) }
        updateCurrentPrompt()
    }

    fun navigateRight() {
        val list = currentList()
        if (list.isEmpty()) return
        val newIdx = (_state.value.promptIndex + 1).coerceAtMost(list.size - 1)
        _state.update { it.copy(promptIndex = newIdx) }
        updateCurrentPrompt()
    }

    fun onTextChanged(text: String) {
        _state.update { it.copy(storyText = text) }
        val prompt = _state.value.currentPrompt ?: return
        autoSaveJob?.cancel()
        autoSaveJob = scope.launch {
            delay(500)
            storyRepo.saveStory(prompt.id, text)
        }
    }

    fun toggleBrowseMode() {
        val newMode = if (_state.value.browseMode == BrowseMode.ACTIVE) BrowseMode.COMPLETED else BrowseMode.ACTIVE
        _state.update { it.copy(browseMode = newMode, promptIndex = 0) }
        updateCurrentPrompt()
    }

    fun markCurrentCompleted() {
        val prompt = _state.value.currentPrompt ?: return
        promptRepo.markCompleted(prompt.id)
    }

    fun toggleHelp() {
        _state.update { it.copy(showHelp = !it.showHelp) }
    }

    fun cleanup() {
        syncManager.stop()
    }
}
```

**Step 2: Build to verify**

Run: `./gradlew composeApp:compileKotlinDesktop`
Expected: BUILD SUCCESS

**Step 3: Commit**

```bash
git add -A
git commit -m "feat: add AppViewModel with navigation, auto-save, and sync"
```

---

### Task 7: Main UI — Writing Screen

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/writingprompts/App.kt`
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/ui/WritingScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/writingprompts/ui/HelpDialog.kt`

**Step 1: Create HelpDialog**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/ui/HelpDialog.kt
package com.writingprompts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Shortcuts", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            HelpRow("Ctrl + \u2190/\u2192", "Switch prompts")
            HelpRow("Ctrl + Shift + \u2190/\u2192", "Browse completed")
            HelpRow("Ctrl + D", "Mark prompt completed")
            HelpRow("Swipe L/R", "Switch prompts (mobile)")
            HelpRow("Esc", "Close this dialog")
        }
    }
}

@Composable
private fun HelpRow(shortcut: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Text(shortcut, color = Color.White.copy(alpha = 0.7f), fontFamily = FontFamily.Monospace, fontSize = 14.sp, modifier = Modifier.width(200.dp))
        Text(description, color = Color.White.copy(alpha = 0.5f), fontFamily = FontFamily.Monospace, fontSize = 14.sp)
    }
}
```

**Step 2: Create WritingScreen**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/ui/WritingScreen.kt
package com.writingprompts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WritingScreen(viewModel: AppViewModel) {
    val state by viewModel.state.collectAsState()
    val focusRequester = remember { FocusRequester() }
    var dragAccumulator by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when {
                        event.isCtrlPressed && event.isShiftPressed && event.key == Key.DirectionLeft -> {
                            if (state.browseMode != BrowseMode.COMPLETED) viewModel.toggleBrowseMode()
                            viewModel.navigateLeft()
                            true
                        }
                        event.isCtrlPressed && event.isShiftPressed && event.key == Key.DirectionRight -> {
                            if (state.browseMode != BrowseMode.COMPLETED) viewModel.toggleBrowseMode()
                            viewModel.navigateRight()
                            true
                        }
                        event.isCtrlPressed && event.key == Key.DirectionLeft -> {
                            viewModel.navigateLeft(); true
                        }
                        event.isCtrlPressed && event.key == Key.DirectionRight -> {
                            viewModel.navigateRight(); true
                        }
                        event.isCtrlPressed && event.key == Key.D -> {
                            viewModel.markCurrentCompleted(); true
                        }
                        event.key == Key.Escape -> {
                            if (state.showHelp) { viewModel.toggleHelp(); true } else false
                        }
                        else -> false
                    }
                } else false
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAccumulator > 100f) viewModel.navigateLeft()
                        else if (dragAccumulator < -100f) viewModel.navigateRight()
                        dragAccumulator = 0f
                    },
                    onDragCancel = { dragAccumulator = 0f }
                ) { _, dragAmount ->
                    dragAccumulator += dragAmount
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Top bar with icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (state.browseMode == BrowseMode.COMPLETED) "\u2713 completed" else "\u2713",
                    color = Color.White.copy(alpha = 0.3f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { viewModel.toggleBrowseMode() }
                )
                Text(
                    text = "?",
                    color = Color.White.copy(alpha = 0.3f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { viewModel.toggleHelp() }
                )
            }

            Spacer(Modifier.height(24.dp))

            // Prompt text
            if (state.currentPrompt != null) {
                Text(
                    text = state.currentPrompt!!.title,
                    color = Color.White.copy(alpha = 0.8f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                )
            } else {
                Text(
                    text = "No prompts yet. Syncing...",
                    color = Color.White.copy(alpha = 0.4f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp
                )
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
            Spacer(Modifier.height(16.dp))

            // Story editor
            BasicTextField(
                value = state.storyText,
                onValueChange = { viewModel.onTextChanged(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .focusRequester(focusRequester),
                textStyle = TextStyle(
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                ),
                cursorBrush = SolidColor(Color.White)
            )
        }

        // Help overlay
        if (state.showHelp) {
            HelpDialog(onDismiss = { viewModel.toggleHelp() })
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}
```

**Step 3: Update App.kt to wire everything together**

```kotlin
// composeApp/src/commonMain/kotlin/com/writingprompts/App.kt
package com.writingprompts

import androidx.compose.runtime.*
import com.writingprompts.db.DriverFactory
import com.writingprompts.db.WritingPromptsDb
import com.writingprompts.ui.AppViewModel
import com.writingprompts.ui.WritingScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Composable
fun App(driverFactory: DriverFactory) {
    val viewModel = remember {
        val driver = driverFactory.createDriver()
        val db = WritingPromptsDb(driver)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        AppViewModel(db, scope).also { it.init() }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.cleanup() }
    }

    WritingScreen(viewModel)
}
```

**Step 4: Update platform entry points to pass DriverFactory**

Update `MainActivity.kt`:
```kotlin
package com.writingprompts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.writingprompts.db.DriverFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App(DriverFactory(this)) }
    }
}
```

Update `Main.kt`:
```kotlin
package com.writingprompts

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.writingprompts.db.DriverFactory

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "WritingPrompts"
    ) {
        App(DriverFactory())
    }
}
```

**Step 5: Build and run**

Run: `./gradlew composeApp:desktopRun`
Expected: Black window with prompt text (after sync) and text editor.

**Step 6: Commit**

```bash
git add -A
git commit -m "feat: add main writing UI with prompt display, editor, navigation, and help dialog"
```

---

### Task 8: Polish and Final Touches

**Step 1: Add .gitignore**

```
# .gitignore
.gradle/
build/
.idea/
*.iml
local.properties
.DS_Store
```

**Step 2: Add Gradle wrapper**

Run: `gradle wrapper --gradle-version 8.11`

**Step 3: Full build test**

Run: `./gradlew composeApp:desktopRun`
Expected: Full app running — black screen, prompts synced from Reddit, text editor working, navigation with Ctrl+arrows, help dialog with ?.

**Step 4: Commit**

```bash
git add -A
git commit -m "feat: add gitignore and gradle wrapper, finalize project"
```
