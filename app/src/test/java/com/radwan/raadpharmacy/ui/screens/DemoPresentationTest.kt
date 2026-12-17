package com.radwan.raadpharmacy.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.radwan.raadpharmacy.ui.theme.PharmacyLedgerTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DemoPresentationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun settingsShowAllThreePharmacistsOffline() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PharmacyLedgerTheme { Column { CloudAccountPanelV330() } }
            }
        }
        listOf("أحمد", "رعد", "فؤاد").forEach { name -> compose.onNodeWithText(name).assertExists() }
    }

    @Test fun aboutShowsCreditAndLiveCounts() {
        compose.setContent { PharmacyLedgerTheme { AboutDialogV15(30, 300) {} } }
        listOf("دفتر صيدلية رعد", "رضوان عبدالهادي", "30", "300").forEach {
            compose.onNodeWithText(it).assertExists()
        }
    }

    @Test fun closingThePreviewDoesNotLaunchExternalSharing() {
        var shared = false
        var closed = false
        val receipt = ReceiptPreview(null, "كشف حساب") { shared = true }
        compose.setContent { PharmacyLedgerTheme { ReceiptPreviewDialog(receipt) { closed = true } } }
        compose.onNodeWithText("إغلاق").performClick()
        compose.runOnIdle {
            assertTrue(closed)
            assertFalse(shared)
        }
    }
}
