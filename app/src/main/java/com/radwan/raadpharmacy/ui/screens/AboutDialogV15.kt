package com.radwan.raadpharmacy.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.radwan.raadpharmacy.BuildConfig
import com.radwan.raadpharmacy.R

@Composable
fun AboutDialogV15(customerCount: Int, movementCount: Int, onDismiss: () -> Unit) {
    val palette = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(20.dp).widthIn(max = 400.dp).fillMaxWidth().heightIn(max = 660.dp),
            shape = RoundedCornerShape(30.dp), color = palette.surface
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(
                    Color(0xFF102858), Color(0xFF114BA8), Color(0xFF007F83)
                )))) {
                    Canvas(Modifier.matchParentSize()) {
                        val origin = Offset(size.width * .92f, size.height * .16f)
                        for (r in listOf(42, 66, 92)) {
                            drawCircle(Color.White.copy(alpha = .10f), r.dp.toPx(), origin, style = Stroke(1.dp.toPx()))
                        }
                        drawCircle(Color.White.copy(alpha = .06f), 86.dp.toPx(), Offset(0f, size.height))
                    }
                    Column(Modifier.fillMaxWidth().padding(20.dp, 26.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Image(painterResource(R.drawable.raad_launcher_artwork), "شعار الصيدلية",
                            Modifier.size(76.dp).clip(RoundedCornerShape(21.dp)))
                        Text("دفتر صيدلية رعد", style = type.headlineSmall, color = Color.White,
                            textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                        Text("إدارة ديون الزبائن وتحصيلاتها", style = type.bodyMedium, color = Color(0xFFD0F7FC),
                            textAlign = TextAlign.Center)
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = .15f)) {
                            Text("الإصدار " + BuildConfig.VERSION_NAME, Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                style = type.labelMedium, color = Color.White)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                        Icon(Icons.Rounded.Close, "إغلاق", tint = Color.White)
                    }
                }
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AboutStat(Icons.Rounded.Groups, customerCount, "زبون", Modifier.weight(1f))
                        AboutStat(Icons.Rounded.ReceiptLong, movementCount, "حركة مالية", Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = CircleShape, color = palette.secondaryContainer) {
                            Icon(Icons.Rounded.Code, null, Modifier.padding(11.dp), tint = palette.onSecondaryContainer)
                        }
                        Column {
                            Text("التصميم والتطوير", color = palette.onSurfaceVariant, style = type.labelMedium)
                            Text("رضوان عبدالهادي", style = type.titleLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider(color = palette.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.VerifiedUser, null, Modifier.size(19.dp), tint = palette.secondary)
                        Text("تُحفظ سجلات هذا الدفتر على الهاتف.", style = type.bodySmall, color = palette.onSurfaceVariant)
                    }
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(15.dp)) { Text("العودة إلى الدفتر", style = type.titleSmall) }
                }
            }
        }
    }
}

@Composable
private fun AboutStat(icon: ImageVector, count: Int, label: String, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
            Text(count.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
