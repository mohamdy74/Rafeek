package com.rafeek.app.blocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rafeek.app.core.data.RafeekDatabase
import com.rafeek.app.core.data.TamperEventEntity
import com.rafeek.app.guardian.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PackageChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_PACKAGE_ADDED && action != Intent.ACTION_PACKAGE_REPLACED) return
        val pkg = intent.data?.schemeSpecificPart ?: return
        if (pkg == context.packageName) return

        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val isVpnHint = pkg.contains("vpn", ignoreCase = true) ||
                    pkg.contains("proxy", ignoreCase = true) ||
                    pkg.contains("tor", ignoreCase = true)
                val kind = if (isVpnHint) "VPN_SIGNAL" else "NEW_APP"
                val detail = if (isVpnHint) {
                    "تثبيت تطبيق قد يُستخدم كمسار بديل (VPN/Proxy): $pkg"
                } else {
                    "تثبيت أو تحديث تطبيق جديد: $pkg"
                }
                RafeekDatabase.getInstance(context).dao().insertTamperEvent(
                    TamperEventEntity(
                        timestampMs = System.currentTimeMillis(),
                        kind = kind,
                        detail = detail
                    )
                )
                NotificationHelper.showDiscreetNotification(
                    context = context,
                    id = 4002,
                    channelId = NotificationHelper.CH_TAMPER,
                    title = "مراجعة الحماية",
                    body = if (isVpnHint) "تم رصد تثبيت أداة شبكة جديدة." else "تم تثبيت تطبيق جديد — راجع قائمتك."
                )
            }
        }
    }
}
