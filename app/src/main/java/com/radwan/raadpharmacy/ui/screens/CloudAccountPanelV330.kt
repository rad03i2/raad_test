package com.radwan.raadpharmacy.ui.screens

import android.graphics.Bitmap
import com.radwan.raadpharmacy.cloud.FinancialUploadState
import com.radwan.raadpharmacy.cloud.TeamLoadingState
import com.radwan.raadpharmacy.util.formatDate
import com.radwan.raadpharmacy.util.formatTime
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.radwan.raadpharmacy.cloud.CloudTeamMember

@Composable
internal fun CloudAccountPanelV330() {
    val team = com.radwan.raadpharmacy.data.DemoLedger.team
    val snapshot = remember {
        val members = team.mapIndexed { index, member ->
            CloudTeamMember(member.id, member.displayName, index == 0, null, index < 2,
                System.currentTimeMillis() - 720000L, index.toLong())
        }
        com.radwan.raadpharmacy.cloud.CloudTeamSnapshot(members.first(), members.drop(1))
    }
    val uploading = false
    var alertMessage by remember { mutableStateOf<String?>(null) }
    var composeTo by remember { mutableStateOf<CloudTeamMember?>(null) }
    var message by remember { mutableStateOf("") }
    composeTo?.let { member ->
        ComposeTeamMessageDialog(member.displayName, message, false, null,
            onText = { message = it }, onDismiss = { composeTo = null },
            onSend = {
                alertMessage = "معاينة رسالة إلى " + member.displayName + " • لم تُرسل خارج الهاتف"
                composeTo = null
            })
    }
    fun showAvatarInfo() { alertMessage = "صور الصيادلة ثابتة في نسخة العرض." }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("العمليات المالية محفوظة على الهاتف", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            snapshot.current?.let { current ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.clickable(enabled = !uploading) {
                            showAvatarInfo()
                        }
                    ) {
                        TeamAvatar(current.avatarRevision, 72.dp)
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .size(26.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (uploading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.AddAPhoto,
                                        contentDescription = "تغيير الصورة",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            current.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "الحساب الحالي",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            if (current.isOnline) "نشط الآن" else lastSeenLabel(current.lastSeenAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (current.isOnline) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            if (snapshot.others.isNotEmpty()) {
                Text(
                    "المستخدمون الآخرون",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                snapshot.others.forEach { member ->
                    TeamMemberRow(member, false, false, false,
                        onChangeAvatar = ::showAvatarInfo,
                        onCompose = { composeTo = member; message = "" },
                        onRead = {},
                        onAlert = { alertMessage = "تنبيه تجريبي إلى " + member.displayName })
                }
            }
            alertMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
internal fun TeamAutomaticLoading(state: TeamLoadingState) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state == TeamLoadingState.LOADING) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        }
        Text(when (state) {
            TeamLoadingState.WAITING_FOR_SESSION -> "تجري استعادة جلسة الحساب تلقائيا…"
            TeamLoadingState.RETRYING -> "تجري إعادة الاتصال بالحسابات تلقائيا…"
            else -> "جاري تحميل الحسابات تلقائيا…"
        }, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TeamMemberRow(member: CloudTeamMember, sending: Boolean, uploading: Boolean, hasUnread: Boolean,
    onChangeAvatar: () -> Unit, onCompose: () -> Unit, onRead: () -> Unit, onAlert: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box {
            TeamAvatar(member.avatarRevision, 48.dp)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(13.dp),
                shape = CircleShape,
                color = if (member.isOnline) Color(0xFF20B15A) else MaterialTheme.colorScheme.outline,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface)
            ) {}
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                member.displayName,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                if (member.isOnline) "نشط الآن" else lastSeenLabel(member.lastSeenAt),
                style = MaterialTheme.typography.bodySmall,
                color = if (member.isOnline) {
                    Color(0xFF15803D)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        IconButton(onClick = onChangeAvatar, enabled = !uploading) {
            Icon(Icons.Rounded.AddAPhoto, contentDescription = "تغيير صورة " + member.displayName,
                tint = MaterialTheme.colorScheme.primary)
        }
        TeamMessageActions(member.displayName, sending, hasUnread, onAlert, onCompose, onRead)
    }
}

@Composable
private fun TeamAvatar(revision: Long, size: Dp) {
    val resources = LocalContext.current.resources
    val avatar = remember(resources, revision) {
        val sheet = android.graphics.BitmapFactory.decodeResource(resources,
            com.radwan.raadpharmacy.R.drawable.demo_team)
        val width = sheet.width / 3
        try {
            Bitmap.createBitmap(sheet, revision.toInt() * width, 0, width, sheet.height).asImageBitmap()
        } finally { sheet.recycle() }
    }
    Image(avatar, contentDescription = "صورة الصيدلي",
        modifier = Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
}

private fun lastSeenLabel(lastSeenAt: Long?): String {
    if (lastSeenAt == null) return "لم يظهر بعد"
    val diff = (System.currentTimeMillis() - lastSeenAt).coerceAtLeast(0L)
    val minute = 60_000L
    return when {
        diff < minute -> "آخر ظهور الآن"
        diff < 60L * minute -> "آخر ظهور قبل " + (diff / minute) + " دقيقة"
        diff < 24L * 60L * minute -> "آخر ظهور قبل " + (diff / (60L * minute)) + " ساعة"
        else -> {
            "آخر ظهور " + formatDate(lastSeenAt) + " • " + formatTime(lastSeenAt)
        }
    }
}

@Composable
internal fun FinancialSyncStatus(pending: Int, state: FinancialUploadState) {
    if (pending < 0) return
    val text = if (pending == 0) "لا توجد عمليات مالية بانتظار الرفع"
        else when (state) {
            FinancialUploadState.WAITING_FOR_CREDIT_REVIEW -> "محفوظ على الهاتف: $pending عملية؛ توجد حركة لزبون محجوب تنتظر مراجعة رعد، ولم تُحذف."
            FinancialUploadState.WAITING_FOR_SESSION -> "محفوظ على الهاتف: $pending عملية تنتظر استعادة الاتصال بالحساب"
            FinancialUploadState.RETRYING -> "محفوظ على الهاتف: تعذر رفع $pending عملية الآن، تجري إعادة المحاولة تلقائيًا"
            FinancialUploadState.UPLOADING -> "محفوظ على الهاتف: جارٍ رفع $pending عملية إلى السحابة…"
            FinancialUploadState.IDLE -> "محفوظ على الهاتف: $pending عملية بانتظار المزامنة التلقائية"
        }
    Text(text, style = MaterialTheme.typography.bodySmall,
        color = if (pending > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
}
