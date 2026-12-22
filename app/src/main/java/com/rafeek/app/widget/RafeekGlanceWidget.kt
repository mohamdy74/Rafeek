package com.rafeek.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.rafeek.app.MainActivity
import com.rafeek.app.core.data.RafeekDatabase
import com.rafeek.app.core.data.UserPreferences
import com.rafeek.app.domain.ProtectionWindowConfig
import com.rafeek.app.domain.ProtectionWindowEngine
import java.time.LocalDate
import java.time.LocalTime

class RafeekGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = RafeekDatabase.getInstance(context).dao()
        val prefs = UserPreferences(context).getOnce()
        val today = LocalDate.now().toString()
        val checkIn = dao.getCheckInOnce(today)
        val wavesToday = dao.getAllWavesOnce().count { it.dateKey == today && it.survived }
        val inWindow = ProtectionWindowEngine.isInsideWindow(
            LocalTime.now().hour,
            LocalTime.now().minute,
            ProtectionWindowConfig(
                enabled = prefs.protectionWindowEnabled,
                startHour = prefs.protectionStartHour,
                startMinute = prefs.protectionStartMinute,
                endHour = prefs.protectionEndHour,
                endMinute = prefs.protectionEndMinute
            )
        )
        val statusText = when {
            inWindow -> "نافذة الحماية نشطة"
            checkIn?.morningRenewed == true -> "تم تجديد نية اليوم"
            else -> "لليوم فقط — ابدأ بهدوء"
        }

        provideContent {
            WidgetContent(statusText = statusText, wavesToday = wavesToday)
        }
    }

    @Composable
    private fun WidgetContent(statusText: String, wavesToday: Int) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(0xFF0A1416)))
                .padding(14.dp)
                .cornerRadius(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.End
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusText,
                    style = TextStyle(color = ColorProvider(Color(0xFF9AB0AC)), fontSize = 12.sp)
                )
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    text = "رفيق",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFE6B86A)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(GlanceModifier.height(10.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(ColorProvider(Color(0xFF5CC2B0)))
                        .cornerRadius(14.dp)
                        .padding(vertical = 10.dp, horizontal = 12.dp)
                        .clickable(
                            actionStartActivity<MainActivity>(
                                actionParametersOf()
                            )
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "موجة دلوقتي (90 ث)",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF06201C)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                Column(
                    modifier = GlanceModifier
                        .background(ColorProvider(Color(0xFF1A3034)))
                        .cornerRadius(14.dp)
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$wavesToday موجة",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFEDF3F2)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

class RafeekGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RafeekGlanceWidget()
}
