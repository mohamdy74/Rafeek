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
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafeek.app.blocker.PermissionStatusHelper
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.domain.BlockerPresets
import com.rafeek.app.domain.ProtectionWindowEngine
import com.rafeek.app.domain.RequestStatus
import com.rafeek.app.domain.WeakenActionType
import com.rafeek.app.domain.WeakenDelayEngine
import com.rafeek.app.domain.WeakenRequest
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.SectionCard

@Composable
fun BlockerScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    val context = LocalContext.current
    val health by vm.permissionHealth.collectAsStateWithLifecycle()
    val installedApps by vm.installedApps.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.refreshBlockerEnvironment() }

    var ruleType by remember { mutableStateOf("SITE") }
    var ruleInput by remember { mutableStateOf("") }
    var showAppPicker by remember { mutableStateOf(false) }
    var appSearch by remember { mutableStateOf("") }

    val pendingRequests = remember(state.weakenRequests) {
        state.weakenRequests.filter { it.status == "PENDING" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Text("الحماية والبلوكر", style = MaterialTheme.typography.displaySmall)
            Text(
                "التقوية فورية. أي تضعيف أو إيقاف أو حذف ينتظر 24 ساعة ويُسجّل في الجرد.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Feature #2: 1-Tap Blocker Preset Templates
        item(key = "presets") {
            SectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                Text("قوالب حظر جاهزة بضغطة واحدة", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                BlockerPresets.ALL.forEach { preset ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.titleAr, style = MaterialTheme.typography.titleMedium)
                            Text(preset.subtitleAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.size(8.dp))
                        Button(
                            onClick = { vm.applyBlockerPreset(preset) },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("تفعيل") }
                    }
                }
            }
        }

        item(key = "permissions") {
            SectionCard {
                Text("صلاحيات الحماية (شفافية كاملة)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                PermissionRow(
                    title = "إمكانية الوصول (Accessibility)",
                    reason = "كشف التطبيقات والروابط المحظورة محليًا فقط.",
                    enabled = health.accessibilityEnabled,
                    onClick = { PermissionStatusHelper.openAccessibilitySettings(context) }
                )
                Spacer(Modifier.height(6.dp))
                PermissionRow(
                    title = "العرض فوق التطبيقات (Overlay)",
                    reason = "إظهار شاشة التوقف الهادئة فورًا عند المحاولة.",
                    enabled = health.overlayEnabled,
                    onClick = { PermissionStatusHelper.openOverlaySettings(context) }
                )
                Spacer(Modifier.height(6.dp))
                PermissionRow(
                    title = "حماية الحذف (Device Admin)",
                    reason = "احتكاك إضافي يمنع حذف التطبيق لحظة الضعف.",
                    enabled = health.deviceAdminEnabled,
                    onClick = { PermissionStatusHelper.openDeviceAdminActivation(context) }
                )
            }
        }

        item(key = "window") {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("وضع الحماية الليلي", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${ProtectionWindowEngine.formatTime(state.prefs.protectionStartHour, state.prefs.protectionStartMinute)} – ${ProtectionWindowEngine.formatTime(state.prefs.protectionEndHour, state.prefs.protectionEndMinute)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.prefs.protectionWindowEnabled,
                        onCheckedChange = { enable ->
                            if (enable) vm.setProtectionWindowEnabled(true)
                            else vm.requestWeakenAction(WeakenActionType.SHORTEN_PROTECTION_WINDOW, "window", "إيقاف نافذة الحماية الليلية")
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "الافتراضي المسموح (إن وُجد): واتساب، جيميناي، ميوز، الهاتف، المنبه.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showAppPicker = !showAppPicker }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text(if (showAppPicker) "إخفاء قائمة التطبيقات" else "اختر تطبيقات مسموحة أو محظورة")
                    }
                    OutlinedButton(onClick = { PermissionStatusHelper.openDisplaySettingsForGrayscale(context) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text("إرشاد: فتح إعدادات العرض لتفعيل الرمادي يدويًا")
                    }
                }
                if (showAppPicker) {
                    Spacer(Modifier.height(10.dp))
                    if (installedApps.isEmpty()) {
                        Text("جارٍ تحميل التطبيقات في الخلفية...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        OutlinedTextField(
                            value = appSearch,
                            onValueChange = { appSearch = it },
                            label = { Text("ابحث عن تطبيق بالاسم أو الحزمة") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        installedApps.filter {
                            appSearch.isBlank() || it.label.contains(appSearch, true) || it.packageName.contains(appSearch, true)
                        }.forEach { app ->
                            val isAllowed = app.packageName in state.prefs.allowedPackages
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { vm.addBlockerRuleImmediately("APP", app.packageName, app.label) }, shape = RoundedCornerShape(10.dp)) { Text("حظر") }
                                    if (isAllowed) {
                                        OutlinedButton(onClick = { vm.toggleAllowedPackageImmediateRemove(app.packageName) }, shape = RoundedCornerShape(10.dp)) { Text("إزالة") }
                                    } else {
                                        OutlinedButton(onClick = { vm.requestWeakenAction(WeakenActionType.ADD_ALLOWED_APP, app.packageName, "السماح الليلي بـ ${app.label}") }, shape = RoundedCornerShape(10.dp)) { Text("سماح") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "add_rule") {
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
                    Button(onClick = { vm.addBlockerRuleImmediately(ruleType, ruleInput, ruleInput); ruleInput = "" }, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                    }
                }
                Spacer(Modifier.height(10.dp))
                state.blockerRules.forEach { rule ->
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

        if (pendingRequests.isNotEmpty()) {
            item(key = "pending_weaken") {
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
                            Text(WeakenDelayEngine.formatRemainingArabic(rem), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { vm.cancelWeakenRequest(req) }, shape = RoundedCornerShape(10.dp)) { Text("إلغاء الطلب") }
                                if (WeakenDelayEngine.canExecute(domainReq, now)) {
                                    OutlinedButton(onClick = { vm.executeWeakenRequestIfReady(req) }, shape = RoundedCornerShape(10.dp)) { Text("تنفيذ الآن") }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "safe_search") {
            SectionCard {
                Text("بحث آمن يوتيوب وحظر صور/فيديو", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                StaticArabicContent.YOUTUBE_SAFE_GUIDE.forEachIndexed { idx, step ->
                    Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { PermissionStatusHelper.openPrivateDnsSettings(context) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("افتح إعدادات الشبكة / DNS الخاص")
                }
            }
        }

        item(key = "tamper_log") {
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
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

        item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PermissionRow(title: String, reason: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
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
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(2.dp))
                Text(reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.size(8.dp))
            OutlinedButton(onClick = onClick, shape = RoundedCornerShape(12.dp)) {
                Text(if (enabled) "مفعّلة" else "تفعيل")
            }
        }
    }
}
