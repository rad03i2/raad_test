package com.radwan.raadpharmacy.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.radwan.raadpharmacy.cloud.EntryActorStore
import com.radwan.raadpharmacy.customer.CustomerPhotoStore
import com.radwan.raadpharmacy.util.StatementDocumentRenderer
import com.radwan.raadpharmacy.util.StatementSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DemoLedgerTest {
    @Test fun balancedReceiptsAcrossMidnightAndMonthBoundaries() {
        val zone = ZoneId.of("Asia/Baghdad")
        for (hour in listOf(0, 1, 10, 23)) {
            val day = LocalDate.of(2026, 1, 1)
            val now = day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
            val (customers, entries) = DemoLedger.create(now, zone)
            assertEquals(30, customers.size)
            assertEquals(30, customers.map { it.phone }.distinct().size)
            assertTrue(customers.all { it.phone!!.matches(Regex("077[01][0-9]{6}")) })
            assertEquals(300, entries.size)
            assertEquals(300, entries.distinctBy { it.id }.size)
            assertTrue(entries.all { it.createdAt <= now && it.amount > 0 })
            assertEquals(5_250_000L, customers.sumOf { customerBalance(it, entries) })
            val today = entries.filter { it.createdAt >= day.atStartOfDay(zone).toInstant().toEpochMilli() }
            assertEquals(setOf(EntryType.DEBT, EntryType.PAYMENT), today.map { it.type }.toSet())
            customers.forEach { customer ->
                val rows = entries.filter { it.customerId == customer.id }.sortedBy { it.createdAt }
                var running = 0L
                rows.forEach {
                    assertTrue(it.createdAt > customer.createdAt)
                    running += if (it.type == EntryType.DEBT) it.amount else -it.amount
                    assertTrue(running > 0L)
                }
                val receipt = StatementSnapshot(customer, rows, running,
                    rows.filter { it.type == EntryType.DEBT }.sumOf { it.amount },
                    rows.filter { it.type == EntryType.PAYMENT }.sumOf { it.amount })
                assertEquals(rows.size, StatementDocumentRenderer.currentCycleEntries(receipt).size)
                assertTrue(rows.size >= 6)
            }
        }
    }

    @Test fun firstLaunchPersistsPhotosAndDoesNotOverwriteChanges() = runBlocking(Dispatchers.IO) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DemoInstaller.prepare(context)
        val dao = PharmacyLedgerDatabase.get(context).dao()
        val customers = dao.getCustomers()
        val entries = dao.getEntries()
        assertEquals(30, customers.size)
        assertEquals(300, entries.size)
        val photos = CustomerPhotoStore(context)
        assertTrue(customers.all { (photos.file(it.id)?.length() ?: 0L) > 0L })
        val actors = EntryActorStore.get(context)
        assertEquals(setOf("أحمد", "رعد", "فؤاد"), actors.displayNames.value.values.toSet())
        assertTrue(entries.all { it.id in actors.authorIds.value })
        assertTrue(dao.cloudOutbox().isEmpty())
        val changed = customers.first().copy(name = "تعديل محلي")
        dao.updateCustomerRow(changed)
        DemoInstaller.prepare(context)
        assertEquals(changed, dao.getCustomerById(changed.id))
    }
}
