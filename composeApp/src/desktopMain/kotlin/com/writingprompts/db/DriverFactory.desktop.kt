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
