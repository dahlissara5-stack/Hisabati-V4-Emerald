package com.example.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DatabaseMigration27To28Test {

    @Test
    fun migration_preservesLegacyRowsAndAddsNullableCustomerLinksAndIndexes() {
        val context = RuntimeEnvironment.getApplication()
        val databaseFile = File.createTempFile("migration-27-28-", ".db", context.cacheDir)
        databaseFile.delete()

        val tables = listOf(
            "tailoring_orders",
            "sew_services",
            "customer_measurements",
            "creditor_debts"
        )
        val expectedIndexes = setOf(
            "index_tailoring_orders_customerId",
            "index_sew_services_customerId",
            "index_customer_measurements_customerId",
            "index_creditor_debts_customerId"
        )

        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(databaseFile.absolutePath)
            .callback(object : SupportSQLiteOpenHelper.Callback(27) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    tables.forEach { table ->
                        db.execSQL(
                            "CREATE TABLE $table (id INTEGER PRIMARY KEY NOT NULL, legacyNote TEXT NOT NULL)"
                        )
                        db.execSQL(
                            "INSERT INTO $table (id, legacyNote) VALUES (1, 'legacy-$table')"
                        )
                    }
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int
                ) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
        try {
            val db = helper.writableDatabase

            // Exercise the exact production migration object, not a copy of its SQL.
            SandooqiDatabase.MIGRATION_27_28.migrate(db)

            tables.forEach { table ->
                db.query(
                    "SELECT id, legacyNote, customerId FROM $table WHERE id = 1"
                ).use { cursor ->
                    assertTrue("Expected legacy row in $table", cursor.moveToFirst())
                    assertEquals(1, cursor.getInt(cursor.getColumnIndexOrThrow("id")))
                    assertEquals(
                        "legacy-$table",
                        cursor.getString(cursor.getColumnIndexOrThrow("legacyNote"))
                    )
                    assertTrue(
                        "New customerId must remain NULL for legacy rows in $table",
                        cursor.isNull(cursor.getColumnIndexOrThrow("customerId"))
                    )
                    assertFalse(cursor.moveToNext())
                }
            }

            val actualIndexes = mutableSetOf<String>()
            db.query("SELECT name FROM sqlite_master WHERE type = 'index'").use { cursor ->
                while (cursor.moveToNext()) {
                    actualIndexes += cursor.getString(0)
                }
            }
            assertTrue(
                "Expected all customerId indexes to be created",
                actualIndexes.containsAll(expectedIndexes)
            )
        } finally {
            helper.close()
            databaseFile.delete()
            File(databaseFile.absolutePath + "-wal").delete()
            File(databaseFile.absolutePath + "-shm").delete()
        }
    }
}
