package com.radwan.raadpharmacy.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Keep Android contact suggestions out of recordings until a deliberate external share. */
internal data class ReceiptPreview(val file: File?, val caption: String, val onShare: () -> Unit)

@Composable
internal fun ReceiptPreviewDialog(receipt: ReceiptPreview, onDismiss: () -> Unit) {
    val bitmap by produceState<ImageBitmap?>(null, receipt.file) {
        value = withContext(Dispatchers.IO) {
            receipt.file?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(12.dp).widthIn(max = 480.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    if (receipt.file != null) {
                        val image = bitmap
                        if (image != null) {
                            Image(image, "صورة كشف الحساب", Modifier.fillMaxWidth().aspectRatio(3f / 4f))
                        } else {
                            Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    Text(receipt.caption, Modifier.fillMaxWidth().padding(10.dp),
                        style = MaterialTheme.typography.bodyMedium)
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                    Button(onClick = receipt.onShare) { Text("مشاركة خارج التطبيق") }
                }
            }
        }
    }
}
