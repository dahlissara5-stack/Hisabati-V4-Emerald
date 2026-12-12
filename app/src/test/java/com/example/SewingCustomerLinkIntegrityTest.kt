package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CreditorDebtEntity
import com.example.data.local.CustomerMeasurementEntity
import com.example.data.local.SandooqiDatabase
import com.example.data.local.SewServiceEntity
import com.example.data.local.SewingCustomerEntity
import com.example.data.local.TailoringOrderEntity
import com.example.ui.viewmodel.SandooqiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SewingCustomerLinkIntegrityTest {
    private lateinit var app: Application
    private lateinit var db: SandooqiDatabase
    private lateinit var viewModel: SandooqiViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = ApplicationProvider.getApplicationContext()
        app.deleteDatabase("sandooqi_local.db")
        val companion = SandooqiDatabase::class.java.getDeclaredField("Companion").get(null)
        val instance = companion.javaClass.getDeclaredField("INSTANCE")
        instance.isAccessible = true
        instance.set(companion, null)
        db = SandooqiDatabase.getInstance(app)
        viewModel = SandooqiViewModel(app)
    }

    @After
    fun tearDown() {
        viewModel.clearForTest()
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun legacyLinking_requiresExactIdentityAndKeepsAmbiguousHistoryUnlinked() = runBlocking {
        val customerA = db.sewingCustomerDao().insert(
            SewingCustomerEntity(name = "سارة أحمد", phone = "0550 111 222")
        )
        val customerB = db.sewingCustomerDao().insert(
            SewingCustomerEntity(name = "سارة أحمد", phone = "0660 333 444")
        )
        val uniqueCustomer = db.sewingCustomerDao().insert(
            SewingCustomerEntity(name = "ليلى", phone = "0770 555 666")
        )

        val orderA = db.tailoringOrderDao().insert(
            TailoringOrderEntity(client = "سارة أحمد", phone = "0550111222", item = "فستان", totalCents = 10_000, dateISO = "2026-12-01")
        )
        val orderB = db.tailoringOrderDao().insert(
            TailoringOrderEntity(client = "سارة أحمد", phone = "0660333444", item = "عباءة", totalCents = 20_000, dateISO = "2026-12-02")
        )
        val unmatchedOrder = db.tailoringOrderDao().insert(
            TailoringOrderEntity(client = "سارة أحمد", phone = "0999999999", item = "قميص", totalCents = 5_000, dateISO = "2026-12-03")
        )
        val measurementA = db.customerMeasurementDao().insert(
            CustomerMeasurementEntity(name = "سارة أحمد", phone = "0550111222")
        )
        val measurementB = db.customerMeasurementDao().insert(
            CustomerMeasurementEntity(name = "سارة أحمد", phone = "0660333444")
        )
        val ambiguousService = db.sewServiceDao().insert(
            SewServiceEntity(client = "سارة أحمد", item = "تقصير", dateISO = "2026-12-04", ym = "2026-12")
        )
        val uniqueService = db.sewServiceDao().insert(
            SewServiceEntity(client = "ليلى", item = "تعديل", dateISO = "2026-12-05", ym = "2026-12")
        )
        val debtForA = db.creditorDebtDao().insert(
            CreditorDebtEntity(
                creditor = "سارة أحمد", item = "باقي الطلبية", amountCents = 4_000,
                dateISO = "2026-12-01", ym = "2026-12", kind = "sew_debt_in", orderId = orderA
            )
        )
        val debtForUnmatchedOrder = db.creditorDebtDao().insert(
            CreditorDebtEntity(
                creditor = "سارة أحمد", item = "دين غير مؤكد", amountCents = 3_000,
                dateISO = "2026-12-03", ym = "2026-12", kind = "sew_debt_in", orderId = unmatchedOrder
            )
        )
        val debtWithoutOrder = db.creditorDebtDao().insert(
            CreditorDebtEntity(
                creditor = "سارة أحمد", item = "دين بلا طلبية", amountCents = 2_000,
                dateISO = "2026-12-03", ym = "2026-12", kind = "sew_debt_in"
            )
        )

        viewModel.linkUnambiguousLegacySewingHistory(customerA).join()

        assertEquals(customerA, db.tailoringOrderDao().getById(orderA)?.customerId)
        assertNull(db.tailoringOrderDao().getById(orderB)?.customerId)
        assertNull(db.tailoringOrderDao().getById(unmatchedOrder)?.customerId)
        assertEquals(customerA, db.customerMeasurementDao().getById(measurementA)?.customerId)
        assertNull(db.customerMeasurementDao().getById(measurementB)?.customerId)
        assertNull(db.sewServiceDao().getById(ambiguousService)?.customerId)
        assertEquals(customerA, db.creditorDebtDao().getById(debtForA)?.customerId)
        assertNull(db.creditorDebtDao().getById(debtForUnmatchedOrder)?.customerId)
        assertNull(db.creditorDebtDao().getById(debtWithoutOrder)?.customerId)

        viewModel.linkUnambiguousLegacySewingHistory(uniqueCustomer).join()
        assertEquals(uniqueCustomer, db.sewServiceDao().getById(uniqueService)?.customerId)

        // A profile with linked history is protected; a profile with no history is removable.
        viewModel.deleteSewingCustomer(customerA).join()
        assertNotNull(db.sewingCustomerDao().getById(customerA))
        viewModel.deleteSewingCustomer(customerB).join()
        assertNull(db.sewingCustomerDao().getById(customerB))
    }
}
