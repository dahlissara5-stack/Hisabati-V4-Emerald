package com.example

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.example.data.local.SandooqiDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class CreditorInvoiceMigrationTest {

    @Test
    fun migration13To14_addsInvoiceTablesWithoutChangingLegacyRows() {
        val context = RuntimeEnvironment.getApplication()
        val file = File.createTempFile("creditor-invoice-v13-", ".db", context.cacheDir)
        file.delete()
        val callback = object : SupportSQLiteOpenHelper.Callback(13) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE creditor_debts (id INTEGER PRIMARY KEY NOT NULL, amountCents INTEGER NOT NULL)")
                db.execSQL("INSERT INTO creditor_debts (id, amountCents) VALUES (7, 12500)")
                db.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY NOT NULL, amountCents INTEGER NOT NULL)")
                db.execSQL("INSERT INTO transactions (id, amountCents) VALUES (9, 4500)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(file.absolutePath)
                .callback(callback)
                .build()
        )

        try {
            val db = helper.writableDatabase
            assertEquals(13, db.version)

            SandooqiDatabase.MIGRATION_13_14.migrate(db)

            db.query("SELECT COUNT(*) FROM creditor_invoices").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM creditor_invoice_items").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
            db.query("SELECT amountCents FROM creditor_debts WHERE id = 7").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(12500, cursor.getInt(0))
            }
            db.query("SELECT amountCents FROM transactions WHERE id = 9").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(4500, cursor.getInt(0))
            }
            db.query("SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_creditor_invoice_items_debtId'").use { cursor ->
                assertTrue(cursor.moveToFirst())
            }
        } finally {
            helper.close()
            file.delete()
            File(file.absolutePath + "-wal").delete()
            File(file.absolutePath + "-shm").delete()
        }
    }
}
