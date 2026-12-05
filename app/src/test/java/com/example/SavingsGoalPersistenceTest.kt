package com.example

import androidx.room.Room
import com.example.data.local.SandooqiDatabase
import com.example.data.local.SavingsGoalEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class SavingsGoalPersistenceTest {

    @Test
    fun savingsGoal_keepsAllContributionSourcesAfterDatabaseReopen() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val databaseFile = File.createTempFile("savings-goal-", ".db", context.cacheDir)
        databaseFile.delete()

        try {
            val firstDatabase = Room.databaseBuilder(
                context,
                SandooqiDatabase::class.java,
                databaseFile.absolutePath
            ).allowMainThreadQueries().build()

            val goalId = firstDatabase.savingsGoalDao().insert(
                SavingsGoalEntity(
                    name = "هدف اختبار الاستمرارية",
                    targetCents = 100_000L,
                    savedCents = 60_000L,
                    fromHomeCents = 20_000L,
                    fromSewingCents = 30_000L,
                    fromExternalCents = 10_000L,
                    deadlineYM = "2027-01"
                )
            )
            firstDatabase.close()

            val reopenedDatabase = Room.databaseBuilder(
                context,
                SandooqiDatabase::class.java,
                databaseFile.absolutePath
            ).allowMainThreadQueries().build()

            try {
                val restored = reopenedDatabase.savingsGoalDao().getById(goalId)
                assertEquals(60_000L, restored?.savedCents)
                assertEquals(20_000L, restored?.fromHomeCents)
                assertEquals(30_000L, restored?.fromSewingCents)
                assertEquals(10_000L, restored?.fromExternalCents)
                assertEquals("2027-01", restored?.deadlineYM)
            } finally {
                reopenedDatabase.close()
            }
        } finally {
            databaseFile.delete()
            File(databaseFile.absolutePath + "-wal").delete()
            File(databaseFile.absolutePath + "-shm").delete()
        }
    }
}
