package com.jeysi.pulse.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.jeysi.pulse.MainActivity
import com.jeysi.pulse.data.local.PulseDatabase
import com.jeysi.pulse.data.local.entity.UserSettingsEntity
import com.jeysi.pulse.domain.CycleCalculator
import com.jeysi.pulse.domain.CycleSummary
import kotlinx.coroutines.flow.firstOrNull

class PulseWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = try {
            val database = PulseDatabase.getDatabase(context)
            val dao = database.pulseDao()

            val periodLogs = dao.getAllPeriodLogs().firstOrNull() ?: emptyList()
            val dailyLogs = dao.getAllDailyLogs().firstOrNull() ?: emptyList()
            val settings = dao.getUserSettingsDirect() ?: UserSettingsEntity()

            CycleCalculator.calculateSummary(
                periodLogs = periodLogs,
                dailyLogs = dailyLogs,
                defaultCycleLength = settings.defaultCycleLength,
                defaultPeriodLength = settings.defaultPeriodLength
            )
        } catch (_: Exception) {
            CycleSummary()
        }

        provideContent {
            GlanceTheme {
                WidgetContent(summary = summary)
            }
        }
    }

    @Composable
    private fun WidgetContent(summary: CycleSummary) {
        val blushBackground = Color(0xFFFFF0F0)
        val pulsePink = Color(0xFFF9335D)
        val inkBlack = Color(0xFF111111)
        val mutedGray = Color(0xFF8E8E93)

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(day = blushBackground, night = blushBackground))
                .padding(16.dp)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PULSE",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorProvider(day = pulsePink, night = pulsePink)
                    )
                )

                Spacer(modifier = GlanceModifier.height(8.dp))

                if (summary.currentCycleDay == null) {
                    Text(
                        text = "Log Period",
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(day = inkBlack, night = inkBlack)
                        )
                    )
                } else {
                    Text(
                        text = "Day ${summary.currentCycleDay}",
                        style = TextStyle(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(day = inkBlack, night = inkBlack)
                        )
                    )

                    summary.currentPhase?.let { phase ->
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = phase.displayName,
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = ColorProvider(day = mutedGray, night = mutedGray)
                            )
                        )
                    }

                    summary.daysUntilNextPeriod?.let { days ->
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        val countdown = when {
                            days > 0 -> "Period in $days days"
                            days == 0 -> "Period Expected Today"
                            else -> "Period Day ${-days + 1}"
                        }
                        Text(
                            text = countdown,
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ColorProvider(day = pulsePink, night = pulsePink)
                            )
                        )
                    }
                }
            }
        }
    }
}

class PulseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PulseWidget()
}
