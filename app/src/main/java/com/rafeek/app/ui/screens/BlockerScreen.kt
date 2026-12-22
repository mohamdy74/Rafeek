package com.rafeek.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rafeek.app.blocker.PermissionStatusHelper
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.domain.ProtectionWindowEngine
import com.rafeek.app.domain.RequestStatus
import com.rafeek.app.domain.WeakenActionType
import com.rafeek.app.domain.WeakenDelayEngine
import com.rafeek.app.domain.WeakenRequest
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.SectionCard
import kotlinx.coroutines.launch

@Composable
fun BlockerScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    val context = LocalContext.current
    val health = remember(state.tamperEvents.size, state.prefs.blockerEnabled) {
        PermissionStatusHelper.check(context)
    }
    val installedApps = remember { PermissionStatusHelper.getLaunchableApps(context) }

    var ruleType by remember { mutableStateOf("SITE") }
    var ruleInput by remember { mutableStateOf("") }
    var showAppPicker by remember { mutableStateOf(false) }

    val pendingRequests = state.weakenRequests.filter { it.status == "PENDING" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("الحماية والبلوكر", style = MaterialTheme.typography.displaySmall)
            Text(
                "التقوية فورية. أي تضعيف أو إيقاف أو حذف ينتظر 24 ساعة ويُسجّل في الجرد.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Transparent Permissions
        item {
            SectionCard {
                Text("صلاحيات الحماية (شفافية كاملة)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    title = "خدمة إمكانية الوصول (Accessibility)",
                    reason = "كشف التطبيقات والروابط المحظورة محليًا فقط بدون إنترنت.",
                    enabled = health.accessibilityEnabled,
                    onClick = { PermissionStatusHelper.openAccessibilitySettings(context) }
                )
                PermissionRow(
                    title = "العرض فوق التطبيقات (Overlay)",
                    reason = "إظهار شاشة التوقف الهادئة فورًا عند المحاولة.",
                    enabled = health.overlayEnabled,
                    onClick = { PermissionStatusHelper.openOverlaySettings(context) }
                )
                PermissionRow(
                    title = "حماية الحذف (Device Admin)",
                    reason = "احتكاك إضافي يمنع حذف التطبيق لحظة الضعف.",
                    enabled = health.deviceAdminEnabled,
                    onClick = { PermissionStatusHelper.openDeviceAdminActivation(context) }
                )
            }
        }

        // Protection Window 20:00-03:00
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("وضع الحماية الليلي", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${ProtectionWindowEngine.formatTime(state.prefs.protectionStartHour, state.prefs.protectionStartMinute)} – ${ProtectionWindowEngine.formatTime(state.prefs.protectionEndHour, state.prefs.protectionEndMinute)} (يسمح فقط بقائمة التطبيقات المختارة)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.prefs.protectionWindowEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                // Immediate strengthen handled via request if disabled
                                kotlinx.coroutines.MainScope().launch { vm.prefs.setProtectionWindowEnabled(true) }
                            } else {
                                vm.requestWeakenAction(
                                    WeakenActionType.SHORTEN_PROTECTION_WINDOW,
                                    "window",
                                    "إيقاف نافذة الحماية الليلية"
                                )
                            }
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "الافتراضي المسموح (إن وُجد): واتساب، جيميناي، ميوز، الهاتف، المنبه.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showAppPicker = !showAppPicker }, shape = RoundedCornerShape(12.dp)) {
                        Text(if (showAppPicker) "إخفاء التطبيقات" else "اختر تطبيقات مسموحة/محظورة")
                    }
                    OutlinedButton(
                        onClick = { PermissionStatusHelper.openDisplaySettingsForGrayscale(context) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("رمادي ليلي")
                    }
                }
                if (showAppPicker) {
                    Spacer(Modifier.height(8.dp))
                    installedApps.take(15).forEach { app ->
                        val isAllowed = app.packageName in state.prefs.allowedPackages
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium)
                                Text(app.packageName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { vm.addBlockerRuleImmediately("APP", app.packageName, app.label) },
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("حظر") }
                                if (isAllowed) {
                                    OutlinedButton(
                                        onClick = { vm.toggleAllowedPackageImmediateRemove(app.packageName) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("إزالة سماح") }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            vm.requestWeakenAction(
                                                WeakenActionType.ADD_ALLOWED_APP,
                                                app.packageName,
                                                "السماح الليلي بـ ${app.label}"
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("سماح (24س)") }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add Site / Keyword / App Rule (Immediate strengthen)
        item {
            SectionCard {
                Text("إضافة قاعدة حظر (تفعيل فوري)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SITE" to "موقع", "KEYWORD" to "كلمة", "APP" to "حزمة تطبيق").forEach { (k, label) ->
                        FilterChip(selected = ruleType == k, onClick = { ruleType = k }, label = { Text(label) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ruleInput,
                        onValueChange = { ruleInput = it },
                        placeholder = { Text(if (ruleType == "SITE") "example.com" else if (ruleType == "KEYWORD") "كلمة للرصد" else "com.example.app") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = {
                            vm.addBlockerRuleImmediately(ruleType, ruleInput, ruleInput)
                            ruleInput = ""
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                    }
                }

                Spacer(Modifier.height(10.dp))
                state.blockerRules.take(12).forEach { rule ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("[${rule.ruleType}] ${rule.label}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = {
                            val type = when (rule.ruleType) {
                                "APP" -> WeakenActionType.REMOVE_BLOCKED_APP
                                "SITE" -> WeakenActionType.REMOVE_BLOCKED_SITE
                                else -> WeakenActionType.REMOVE_BLOCKED_KEYWORD
                            }
                            vm.requestWeakenAction(type, rule.value, "حذف ${rule.label}")
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "طلب حذف (24 ساعة)", tint = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }

        // Pending 24-hour weaken requests
        if (pendingRequests.isNotEmpty()) {
            item {
                SectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LockClock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.size(8.dp))
                        Text("طلبات إضعاف في مهلة 24 ساعة", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                    val now = System.currentTimeMillis()
                    pendingRequests.forEach { req ->
                        val domainReq = WeakenRequest(
                            id = req.id,
                            actionType = WeakenActionType.valueOf(req.actionType),
                            targetValue = req.targetValue,
                            label = req.label,
                            requestedAtMs = req.requestedAtMs,
                            executeAtMs = req.executeAtMs,
                            status = RequestStatus.valueOf(req.status)
                        )
                        val rem = WeakenDelayEngine.remainingMillis(domainReq, now)
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(req.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                WeakenDelayEngine.formatRemainingArabic(rem),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { vm.cancelWeakenRequest(req) }, shape = RoundedCornerShape(10.dp)) {
                                    Text("إلغاء الطلب")
                                }
                                if (WeakenDelayEngine.canExecute(domainReq, now)) {
                                    OutlinedButton(onClick = { vm.executeWeakenRequestIfReady(req) }, shape = RoundedCornerShape(10.dp)) {
                                        Text("تنفيذ الآن")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // YouTube SafeSearch & DNS Guide
        item {
            SectionCard {
                Text("بحث آمن يوتيوب وحظر صور/فيديو", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                StaticArabicContent.YOUTUBE_SAFE_GUIDE.forEachIndexed { idx, step ->
                    Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { PermissionStatusHelper.openPrivateDnsSettings(context) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("افتح إعدادات الشبكة / DNS الخاص")
                }
            }
        }

        // Tamper Audit Log
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("سجل محاولات الحظر والعبث", style = MaterialTheme.typography.titleLarge)
                    if (state.tamperEvents.any { !it.acknowledged }) {
                        OutlinedButton(onClick = { vm.acknowledgeTampers() }) { Text("تمت المراجعة") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (state.tamperEvents.isEmpty()) {
                    Text("لا توجد أحداث مسجّلة حتى الآن.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.tamperEvents.take(10).forEach { ev ->
                        Text(
                            "• [${ev.kind}] ${ev.detail}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (!ev.acknowledged) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    reason: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (enabled) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Text(reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.size(8.dp))
        OutlinedButton(onClick = onClick, shape = RoundedCornerShape(12.dp)) {
            Text(if (enabled) "مفعّلة" else "تفعيل")
        }
    }
}
