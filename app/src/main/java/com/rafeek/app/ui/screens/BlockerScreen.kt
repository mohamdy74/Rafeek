package com.rafeek.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafeek.app.blocker.InstalledAppInfo
import com.rafeek.app.blocker.PermissionStatusHelper
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.domain.BlockerPresets
import com.rafeek.app.domain.ProtectionWindowEngine
import com.rafeek.app.domain.ProtectionWindowMode
import com.rafeek.app.domain.RequestStatus
import com.rafeek.app.domain.WeakenActionType
import com.rafeek.app.domain.WeakenDelayEngine
import com.rafeek.app.domain.WeakenRequest
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.SectionCard
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockerScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    val context = LocalContext.current
    val health by vm.permissionHealth.collectAsStateWithLifecycle()
    val installedApps by vm.installedApps.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.refreshBlockerEnvironment(forceReloadApps = true) }

    // Live countdown ticker so pending delay timers update on screen
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    var ruleType by remember { mutableStateOf("SITE") }
    var ruleInput by remember { mutableStateOf("") }
    var showAppPickerDialog by remember { mutableStateOf(false) }

    var startHourDraft by remember(state.prefs.protectionStartHour) { mutableIntStateOf(state.prefs.protectionStartHour) }
    var endHourDraft by remember(state.prefs.protectionEndHour) { mutableIntStateOf(state.prefs.protectionEndHour) }

    val pendingRequests = remember(state.weakenRequests) {
        state.weakenRequests.filter { it.status == "PENDING" }
    }
    val blockedPackageSet = remember(state.blockerRules) {
        state.blockerRules.filter { it.ruleType == "APP" && it.enabled }.map { it.value.lowercase() }.toSet()
    }
    val windowBlockedSet = remember(state.prefs.windowBlockedPackages) {
        state.prefs.windowBlockedPackages.map { it.lowercase() }.toSet()
    }
    val pendingWindowDisable = remember(pendingRequests) {
        pendingRequests.firstOrNull {
            it.actionType == WeakenActionType.SHORTEN_PROTECTION_WINDOW.name && it.targetValue == "window"
        }
    }
    val pendingBlockerDisable = remember(pendingRequests) {
        pendingRequests.firstOrNull {
            it.actionType == WeakenActionType.DISABLE_BLOCKER.name && it.targetValue == "blocker"
        }
    }
    val delayLabel = WeakenDelayEngine.formatDelayArabic(state.prefs.weakenDelayHours)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Text("الحماية والبلوكر", style = MaterialTheme.typography.displaySmall)
            Text(
                "إنت المتحكم بالكامل: اختار التطبيقات اللي تقف وقت الخطر، حدّد الوقت، واختار مهلة الإيقاف ($delayLabel).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Master Controls Card
        item(key = "master_controls") {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تفعيل البلوكر بالكامل", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (state.prefs.blockerEnabled) "شغّال على القواعد اللي إنت اخترتها فقط"
                            else "متوقف حاليًا — مفيش أي تطبيق بيتقفل",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.prefs.blockerEnabled && pendingBlockerDisable == null,
                        onCheckedChange = { enable ->
                            if (enable) {
                                vm.cancelPendingWeakenFor(WeakenActionType.DISABLE_BLOCKER, "blocker")
                                vm.setBlockerEnabled(true)
                            } else {
                                vm.requestWeakenAction(
                                    WeakenActionType.DISABLE_BLOCKER,
                                    "blocker",
                                    "إيقاف البلوكر بالكامل"
                                )
                            }
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("مهلة الإيقاف والتعديل (إنت اللي بتحددها)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WeakenDelayEngine.PRESET_DELAY_HOURS.forEach { hours ->
                        FilterChip(
                            selected = state.prefs.weakenDelayHours == hours,
                            onClick = { vm.setWeakenDelayHours(hours) },
                            label = {
                                Text(
                                    when (hours) {
                                        0 -> "فوري"
                                        else -> "${hours} س"
                                    }
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("حارس منع الحذف وإعدادات مسؤول الجهاز", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (state.prefs.antiTamperEnabled) "مفعّل — بيحمي صفحة مسؤول الجهاز وحذف رفيق"
                            else "مغلق — تقدر تتحكم في الإعدادات بحرية تامة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.prefs.antiTamperEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                vm.cancelPendingWeakenFor(WeakenActionType.DISABLE_ANTI_TAMPER, "anti_tamper")
                                vm.setAntiTamperEnabled(true)
                            } else {
                                vm.requestWeakenAction(
                                    WeakenActionType.DISABLE_ANTI_TAMPER,
                                    "anti_tamper",
                                    "إيقاف حارس منع الحذف"
                                )
                            }
                        }
                    )
                }
            }
        }

        if (pendingRequests.isNotEmpty()) {
            item(key = "pending_weaken") {
                SectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LockClock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.size(8.dp))
                        Text("طلبات إيقاف في فترة الانتظار (${pendingRequests.size})", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "تقدر تلغي أي طلب وترجع التفعيل فورًا قبل انتهاء المهلة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    pendingRequests.forEach { req ->
                        val domainReq = WeakenRequest(
                            id = req.id,
                            actionType = WeakenActionType.valueOf(req.actionType),
                            targetValue = req.targetValue,
                            label = req.label,
                            requestedAtMs = req.requestedAtMs,
                            executeAtMs = req.executeAtMs,
                            requestedElapsedMs = req.requestedElapsedMs,
                            executeElapsedMs = req.executeElapsedMs,
                            status = RequestStatus.valueOf(req.status)
                        )
                        val rem = WeakenDelayEngine.remainingMillis(domainReq, nowMs, android.os.SystemClock.elapsedRealtime())
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(req.label, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "يتنفّذ بعد: ${WeakenDelayEngine.formatRemainingArabic(rem)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { vm.cancelWeakenRequest(req) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("إلغاء الإيقاف والتفعيل")
                                    }
                                    if (WeakenDelayEngine.canExecute(domainReq, nowMs, android.os.SystemClock.elapsedRealtime())) {
                                        OutlinedButton(
                                            onClick = { vm.executeWeakenRequestIfReady(req) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) { Text("تنفيذ الآن") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Protection Window + Mode + Time Picker + Full App Picker CTA
        item(key = "window") {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("نافذة «وقت الخطر» والتطبيقات", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${ProtectionWindowEngine.formatTime(state.prefs.protectionStartHour, state.prefs.protectionStartMinute)} – ${ProtectionWindowEngine.formatTime(state.prefs.protectionEndHour, state.prefs.protectionEndMinute)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.prefs.protectionWindowEnabled && pendingWindowDisable == null,
                        onCheckedChange = { enable ->
                            if (enable) {
                                vm.cancelPendingWeakenFor(WeakenActionType.SHORTEN_PROTECTION_WINDOW, "window")
                                vm.setProtectionWindowEnabled(true)
                            } else {
                                vm.requestWeakenAction(
                                    WeakenActionType.SHORTEN_PROTECTION_WINDOW,
                                    "window",
                                    "إيقاف نافذة وقت الخطر"
                                )
                            }
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("طريقة عمل النافذة:", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProtectionWindowMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.prefs.protectionWindowMode == mode.name,
                            onClick = { vm.setProtectionWindowMode(mode.name) },
                            label = {
                                Text(
                                    if (mode == ProtectionWindowMode.BLOCKLIST) "اقفل اللي اخترته بس"
                                    else "اقفل الكل ماعدا المسموح"
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeHourStepper(
                        label = "من الساعة",
                        hour = startHourDraft,
                        onHourChange = { startHourDraft = it },
                        modifier = Modifier.weight(1f)
                    )
                    TimeHourStepper(
                        label = "للساعة",
                        hour = endHourDraft,
                        onHourChange = { endHourDraft = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (startHourDraft != state.prefs.protectionStartHour || endHourDraft != state.prefs.protectionEndHour) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { vm.setProtectionWindowTimes(startHourDraft, 0, endHourDraft, 0) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("حفظ الوقت (${ProtectionWindowEngine.formatTime(startHourDraft, 0)} – ${ProtectionWindowEngine.formatTime(endHourDraft, 0)})")
                    }
                }

                if (pendingWindowDisable != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "قيد الإيقاف بعد انتهاء المهلة",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { vm.cancelWeakenRequest(pendingWindowDisable) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) { Text("تفعيل الآن") }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "محظور دائم: ${blockedPackageSet.size} • وقت الخطر: ${windowBlockedSet.size} • مسموح: ${state.prefs.allowedPackages.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { showAppPickerDialog = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (installedApps.isEmpty()) "فتح قائمة التطبيقات..."
                        else "اختيار تطبيقاتك (${installedApps.size})"
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { PermissionStatusHelper.openDisplaySettingsForGrayscale(context) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("إرشاد: فتح إعدادات العرض لتفعيل الرمادي يدويًا")
                }
            }
        }

        // 1-Tap Blocker Preset Templates
        item(key = "presets") {
            SectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                Text("قوالب حظر جاهزة (اختيارية)", style = MaterialTheme.typography.titleLarge)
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
                    reason = "كشف التطبيقات المحظورة اللي إنت اخترتها محليًا.",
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
                    reason = "احتكاك إضافي اختياري لمنع حذف التطبيق لحظة الضعف.",
                    enabled = health.deviceAdminEnabled,
                    onClick = { PermissionStatusHelper.openDeviceAdminActivation(context) }
                )
            }
        }

        item(key = "add_rule") {
            SectionCard {
                Text("إضافة قاعدة حظر دائمة (تفعيل فوري)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SITE" to "موقع", "KEYWORD" to "كلمة (في المتصفح)", "APP" to "حزمة تطبيق").forEach { (k, label) ->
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
                    val pendingDelete = pendingRequests.firstOrNull {
                        it.targetValue.equals(rule.value, ignoreCase = true) &&
                            (it.actionType == WeakenActionType.REMOVE_BLOCKED_APP.name ||
                                it.actionType == WeakenActionType.REMOVE_BLOCKED_SITE.name ||
                                it.actionType == WeakenActionType.REMOVE_BLOCKED_KEYWORD.name)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("[${rule.ruleType}] ${rule.label}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (pendingDelete != null) {
                                Text("قيد الإزالة بعد المهلة ($delayLabel)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        if (pendingDelete != null) {
                            OutlinedButton(
                                onClick = { vm.cancelWeakenRequest(pendingDelete) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("تفعيل") }
                        } else {
                            IconButton(onClick = {
                                val type = when (rule.ruleType) {
                                    "APP" -> WeakenActionType.REMOVE_BLOCKED_APP
                                    "SITE" -> WeakenActionType.REMOVE_BLOCKED_SITE
                                    else -> WeakenActionType.REMOVE_BLOCKED_KEYWORD
                                }
                                vm.requestWeakenAction(type, rule.value, "حذف ${rule.label}")
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "طلب حذف", tint = MaterialTheme.colorScheme.tertiary)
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

    if (showAppPickerDialog) {
        FullAppPickerDialog(
            apps = installedApps,
            blockedPackages = blockedPackageSet,
            windowBlockedPackages = windowBlockedSet,
            allowedPackages = state.prefs.allowedPackages.map { it.lowercase() }.toSet(),
            pendingDeletePkgs = pendingRequests
                .filter { it.actionType == WeakenActionType.REMOVE_BLOCKED_APP.name }
                .map { it.targetValue.lowercase() }
                .toSet(),
            delayLabel = delayLabel,
            onDismiss = { showAppPickerDialog = false },
            onBlockInstant = { app ->
                vm.cancelPendingWeakenFor(WeakenActionType.REMOVE_BLOCKED_APP, app.packageName)
                vm.addBlockerRuleImmediately("APP", app.packageName, app.label)
            },
            onRequestUnblock = { app ->
                vm.requestWeakenAction(WeakenActionType.REMOVE_BLOCKED_APP, app.packageName, "إلغاء حظر ${app.label}")
            },
            onToggleWindowBlocked = { app ->
                vm.toggleWindowBlockedPackage(app.packageName, app.label)
            },
            onToggleAllowed = { app, isAllowed ->
                if (isAllowed) {
                    vm.toggleAllowedPackageImmediateRemove(app.packageName)
                } else {
                    vm.requestWeakenAction(WeakenActionType.ADD_ALLOWED_APP, app.packageName, "السماح الليلي بـ ${app.label}")
                }
            }
        )
    }
}

@Composable
private fun TimeHourStepper(
    label: String,
    hour: Int,
    onHourChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onHourChange((hour + 23) % 24) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("-") }
                Text(
                    ProtectionWindowEngine.formatTime(hour, 0),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { onHourChange((hour + 1) % 24) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("+") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullAppPickerDialog(
    apps: List<InstalledAppInfo>,
    blockedPackages: Set<String>,
    windowBlockedPackages: Set<String>,
    allowedPackages: Set<String>,
    pendingDeletePkgs: Set<String>,
    delayLabel: String,
    onDismiss: () -> Unit,
    onBlockInstant: (InstalledAppInfo) -> Unit,
    onRequestUnblock: (InstalledAppInfo) -> Unit,
    onToggleWindowBlocked: (InstalledAppInfo) -> Unit,
    onToggleAllowed: (InstalledAppInfo, Boolean) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") } // ALL, DANGER, BLOCKED, ALLOWED

    val filtered = remember(apps, query, filter, blockedPackages, windowBlockedPackages, allowedPackages) {
        val q = query.trim().lowercase()
        apps.filter { app ->
            val pkg = app.packageName.lowercase()
            val matchesQuery = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                pkg.contains(q)
            val matchesFilter = when (filter) {
                "DANGER" -> pkg in windowBlockedPackages
                "BLOCKED" -> pkg in blockedPackages
                "ALLOWED" -> pkg in allowedPackages
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("اختيار تطبيقاتك", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${apps.size} تطبيق على جهازك • إنت اللي بتحدد كل تطبيق",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث باسم التطبيق أو الحزمة...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = filter == "ALL", onClick = { filter = "ALL" }, label = { Text("الكل (${apps.size})") })
                    FilterChip(selected = filter == "DANGER", onClick = { filter = "DANGER" }, label = { Text("وقت الخطر (${windowBlockedPackages.size})") })
                    FilterChip(selected = filter == "BLOCKED", onClick = { filter = "BLOCKED" }, label = { Text("دائم (${blockedPackages.size})") })
                    FilterChip(selected = filter == "ALLOWED", onClick = { filter = "ALLOWED" }, label = { Text("مسموح (${allowedPackages.size})") })
                }
                Spacer(Modifier.height(10.dp))
                if (apps.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("جارٍ تحميل كل التطبيقات...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            val pkgLower = app.packageName.lowercase()
                            val isBlocked = pkgLower in blockedPackages
                            val isWindowBlocked = pkgLower in windowBlockedPackages
                            val isAllowed = pkgLower in allowedPackages
                            val isPendingUnblock = pkgLower in pendingDeletePkgs

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isBlocked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    isWindowBlocked -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (app.icon != null) {
                                            Image(
                                                bitmap = app.icon,
                                                contentDescription = app.label,
                                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = when {
                                                    isPendingUnblock -> "قيد فك الحظر ($delayLabel)"
                                                    isBlocked -> "محظور دائم"
                                                    isWindowBlocked -> "يقف وقت الخطر فقط"
                                                    isAllowed -> "مسموح دائمًا"
                                                    else -> app.packageName.substringAfterLast('.')
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when {
                                                    isPendingUnblock -> MaterialTheme.colorScheme.secondary
                                                    isBlocked -> MaterialTheme.colorScheme.primary
                                                    isWindowBlocked -> MaterialTheme.colorScheme.secondary
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        FilterChip(
                                            selected = isWindowBlocked,
                                            onClick = { onToggleWindowBlocked(app) },
                                            label = { Text(if (isWindowBlocked) "في وقت الخطر ✓" else "وقت الخطر", maxLines = 1) }
                                        )
                                        if (isBlocked) {
                                            OutlinedButton(
                                                onClick = { if (isPendingUnblock) onBlockInstant(app) else onRequestUnblock(app) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(if (isPendingUnblock) "تفعيل" else "فك ($delayLabel)", maxLines = 1)
                                            }
                                        } else {
                                            Button(
                                                onClick = { onBlockInstant(app) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                            ) {
                                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("حظر دائم", maxLines = 1)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleAllowed(app, isAllowed) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(if (isAllowed) "إزالة سماح" else "سماح", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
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
