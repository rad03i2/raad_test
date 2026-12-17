package com.radwan.raadpharmacy.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal data class ContactPhoneOption(
    val name: String,
    val original: String,
    val phone: String
)

internal val demoContacts = listOf(
    "بكر ناصر حسين" to "0771385207", "ثائر منذر صالح" to "0770694281",
    "داود عمار هادي" to "0771927534", "رشيد رياض كاظم" to "0770856192",
    "عبد الرحمن مثنى" to "0771452378", "مالك يحيى جليل" to "0770249573",
    "نزار عماد خليل" to "0770561382", "وليد عدنان حسن" to "0771714395"
).map { (name, phone) -> ContactPhoneOption(name, phone, phone) }

internal fun normalizePickedPhone(raw: String): String {
    val digits = raw.filter(Char::isDigit)
    return when {
        digits.startsWith("00964") -> ("0" + digits.removePrefix("00964")).take(11)
        digits.startsWith("964") -> ("0" + digits.removePrefix("964")).take(11)
        digits.length == 10 && digits.startsWith("7") -> ("0" + digits).take(11)
        else -> digits.take(11)
    }
}

/**
 * In-app picker. Never launches an external contact activity, so the customer
 * editing form remains mounted and keeps its unsaved fields.
 */
@Composable
internal fun ContactPhonePickerV3211(
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val options = demoContacts
    val visible = remember(options, search) {
        val query = search.trim().lowercase()
        if (query.isBlank()) options else options.filter {
            it.name.lowercase().contains(query) || it.original.contains(query) || it.phone.contains(query)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("جلب رقم الهاتف من جهات الاتصال") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("بحث بالاسم أو الرقم") },
                    singleLine = true
                )
                when {
                    visible.isEmpty() -> Text("لا توجد أرقام هاتف مطابقة.")
                    else -> LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                        items(visible, key = { it.name + "|" + it.phone }) { option ->
                            Column(
                                modifier = Modifier.fillMaxWidth()
                                    .clickable { onSelected(option.phone) }
                                    .padding(vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(option.name.ifBlank { "جهة اتصال" },
                                    style = MaterialTheme.typography.bodyLarge)
                                Text(option.original, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
