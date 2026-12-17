package com.radwan.raadpharmacy

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.radwan.raadpharmacy.data.*
import com.radwan.raadpharmacy.ui.components.FloatingLedgerNavigation
import com.radwan.raadpharmacy.ui.components.LedgerNavigationItem
import com.radwan.raadpharmacy.ui.screens.*
import com.radwan.raadpharmacy.ui.theme.PharmacyLedgerTheme
import com.radwan.raadpharmacy.util.StatementDocumentRenderer
import com.radwan.raadpharmacy.util.StatementSnapshot
import java.io.File
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w420dp-h904dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShowcaseScreensTest {
    @get:Rule val compose = createComposeRule()
    private val folder = File("build/reports/showcase").apply { mkdirs() }

    @Test fun capture() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Baghdad"))
        val app = ApplicationProvider.getApplicationContext<Application>()
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(app)
        runBlocking(Dispatchers.IO) { DemoInstaller.prepare(app) }
        runBlocking(Dispatchers.IO) {
            val dao = PharmacyLedgerDatabase.get(app).dao()
            val c = dao.getCustomerById(DemoLedger.id("customer/0"))!!.toModel()
            val movements = dao.getEntries().map { it.toModel() }.filter { it.customerId == c.id }
            val statement = StatementSnapshot(c, movements, customerBalance(c, movements),
                movements.filter { it.type == EntryType.DEBT }.sumOf { it.amount },
                movements.filter { it.type == EntryType.PAYMENT }.sumOf { it.amount })
            StatementDocumentRenderer.createPng(app, statement).copyTo(File(folder,"receipt.png"),true)
        }
        val main = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        lateinit var model: PharmacyLedgerViewModel
        compose.runOnIdle { model = PharmacyLedgerViewModel(app) }
        val vm = model
        repeat(120) {
            if (vm.entries.value.size != 300 || vm.customers.value.size != 30) {
                Thread.sleep(65)
                main.idle()
                compose.waitForIdle()
            }
        }
        check(vm.entries.value.size == 300 && vm.customers.value.size == 30)

        val tabs = listOf(
            LedgerNavigationItem(Routes.HOME, "الرئيسية", Icons.Rounded.Home),
            LedgerNavigationItem(Routes.CUSTOMERS, "الزبائن", Icons.Rounded.Groups),
            LedgerNavigationItem(Routes.COLLECTIONS, "التحصيلات", Icons.Rounded.AccountBalanceWallet),
            LedgerNavigationItem(Routes.REPORTS, "التقارير", Icons.Rounded.BarChart),
            LedgerNavigationItem(Routes.SHOPPING, "الشراء", Icons.Rounded.ShoppingBag),
            LedgerNavigationItem(Routes.SETTINGS, "الضبط", Icons.Rounded.Settings))
        val id = DemoLedger.id("customer/0")
        var screen by mutableStateOf(Routes.HOME)
        var dark by mutableStateOf(false)
        compose.setContent {
            PharmacyLedgerTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    key(screen, dark) {
                        Scaffold(Modifier.fillMaxSize().testTag("screen"), bottomBar = {
                            if(tabs.any { it.route == screen }) FloatingLedgerNavigation(tabs, screen, {})
                        }) { padding ->
                            Box(Modifier.fillMaxSize().padding(padding)) {
                                when (screen) {
                                    Routes.HOME -> HomeScreenV3(vm, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
                                    Routes.CUSTOMERS -> CustomersScreenV3(vm, {}, {})
                                    "profile" -> CustomerProfileScreenV6(vm, id, {}, {}, {}, {}, {}, {})
                                    "account" -> StatementScreenV7(vm, id, {})
                                    "ledger" -> CustomerTransactionsScreenV6(vm, id, {})
                                    Routes.COLLECTIONS -> DailyCollectionsScreenV4(vm, {})
                                    Routes.REPORTS -> ReportsScreenV11(vm, {}, {})
                                    Routes.SHOPPING -> MedicineShoppingScreen({})
                                    Routes.SETTINGS -> SettingsScreenV10(vm)
                                    "areas" -> AreasScreenV4(vm, {}, {})
                                    "activity" -> AllActivityScreen(vm, {}, {})
                                    "monthly" -> MonthlyReportsScreen(vm, {})
                                    "today" -> DailyDebtsScreenV4(vm, {}, {})
                                    "debtors" -> TopDebtorsScreenV4(vm, {}, {})
                                    "followup" -> SmartDebtFollowupV316(vm, {}, {})
                                    "new-client" -> AddCustomerScreenV12(vm, {}, {})
                                    "debt" -> AddDebtScreenV12(vm, id, {})
                                    "payment" -> AddPaymentScreenV12(vm, id, {})
                                    "about" -> AboutDialogV15(vm.customers.value.size, vm.entries.value.size) {}
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitUntil(timeoutMillis = 30000) { vm.entries.value.size == 300 && vm.customers.value.size == 30 }
        fun settle() {
            repeat(5) { compose.waitForIdle(); Thread.sleep(140); main.idle(); compose.mainClock.advanceTimeBy(180L) }
            compose.waitForIdle()
        }
        fun save(name: String, node: SemanticsNodeInteraction = compose.onNodeWithTag("screen")) {
            settle()
            val bmp = node.captureToImage().asAndroidBitmap()
            File(folder, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        fun attempt(name: String, block: ()->Unit) {
            runCatching(block).onFailure { File(folder, "problems.txt").appendText(name + " " + it.stackTraceToString() + "\n") }
        }
        val customer = vm.customer(id)!!
        val rows = vm.entriesFor(id)
        val snapshot = StatementSnapshot(customer, rows, vm.balance(customer),
            rows.filter { it.type == EntryType.DEBT }.sumOf { it.amount },
            rows.filter { it.type == EntryType.PAYMENT }.sumOf { it.amount })
        attempt("receipt") { StatementDocumentRenderer.createPng(app, snapshot).copyTo(File(folder,"receipt.png"), true) }
        fun page(route: String, name: String = route) {
            compose.runOnIdle { screen = route }
            save((if (dark) "night-" else "") + name)
        }
        fun scroll(name: String, index: Int) {
            attempt(name) {
                compose.onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(index)
                save(name)
            }
        }
        page(Routes.HOME)
        scroll("home-detail", 6)
        page(Routes.CUSTOMERS)
        scroll("directory", 4)
        page("profile")
        page("ledger")
        page("account")
        page("activity")
        page(Routes.COLLECTIONS)
        page("followup")
        page(Routes.REPORTS)
        scroll("trends", 6)
        scroll("analysis", 8)
        page(Routes.SHOPPING)
        page(Routes.SETTINGS)
        page("areas")
        page("today")
        page("debtors")
        page("monthly")
        page("debt")
        page("payment")
        page("new-client")
        compose.runOnIdle { dark = true }
        page(Routes.HOME)
        page("profile")
        page(Routes.CUSTOMERS)
        page(Routes.REPORTS)
        page("ledger")
        compose.runOnIdle { dark = false; screen = "about" }
        attempt("about") { save("about", compose.onNode(isDialog())) }
    }
}
