package com.rafeek.app.blocker

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.rafeek.app.core.data.RafeekDatabase
import com.rafeek.app.core.data.TamperEventEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RafeekDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                RafeekDatabase.getInstance(context).dao().insertTamperEvent(
                    TamperEventEntity(
                        timestampMs = System.currentTimeMillis(),
                        kind = "SETTINGS_TAMPER",
                        detail = "محاولة تعطيل حماية الحذف (Device Admin)"
                    )
                )
            }
        }
        return "لحمايتك: تعطيل حماية الحذف مسجّل وسيظهر في جردك المسائي. خُد نفسًا وجرّب بروتوكول الموجة أولًا."
    }
}
