package com.radwan.raadpharmacy.ui.screens

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.radwan.raadpharmacy.data.*
import com.radwan.raadpharmacy.followup.*
import kotlinx.coroutines.*

internal data class FollowupSmsActions(val attempts: Map<String,SmsAttempt>,val busy: String?,val now: Long,val send: (String)->Unit)

@Composable internal fun rememberFollowupSmsActions(accounts: List<DebtFollowupEngine.Account>,entries: List<LedgerEntry>,owner: FollowupIdentity?): FollowupSmsActions {
    val context=LocalContext.current
    var preview by remember { mutableStateOf<String?>(null) }
    preview?.let { text ->
        AlertDialog(onDismissRequest = { preview = null },
            title = { Text("معاينة الرسالة") }, text = { Text(text) },
            confirmButton = { TextButton(onClick = { preview = null }) { Text("إغلاق") } })
    }
    return FollowupSmsActions(emptyMap(), null, System.currentTimeMillis()) { id ->
        accounts.firstOrNull { it.customer.id == id }?.let { preview = ReadyMessages.textOnlyFor(context, it) }
    }
}
