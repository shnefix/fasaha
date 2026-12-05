package app.fasaha.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import app.fasaha.db.FasahaDatabase

actual class DriverFactory(
    private val context: Context,
) {
    actual fun create(path: String?): SqlDriver =
        AndroidSqliteDriver(
            schema = FasahaDatabase.Schema,
            context = context,
            name = path?.substringAfterLast('/') ?: "fasaha-memory.db",
            callback =
                object : AndroidSqliteDriver.Callback(FasahaDatabase.Schema) {
                    // Write-ahead logging lets the screens read while a background sync or seed
                    // writes; with the default journal every read waited for the writer.
                    override fun onConfigure(db: SupportSQLiteDatabase) {
                        super.onConfigure(db)
                        if (path != null) db.enableWriteAheadLogging()
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        db.setForeignKeyConstraintsEnabled(true)
                    }
                },
        )
}
