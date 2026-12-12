package sk.vma.pitnyrezim.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import sk.vma.pitnyrezim.domain.DaySummary
import sk.vma.pitnyrezim.domain.Formatters
import sk.vma.pitnyrezim.domain.HistoryChart

private val PlotHeight = 160.dp
private val GoalLineThickness = 2.dp

/** Stĺpcový graf posledných 7 dní (G1 až G5). `days` je najnovší deň prvý, dnes je `days.first().day`. */
@Composable
fun WeekChart(days: List<DaySummary>, goalMl: Int) {
    val today = days.firstOrNull()?.day ?: return
    val ordered = days.reversed()
    val scaleMax = HistoryChart.scaleMaxMl(days, goalMl)
    val goalFraction = HistoryChart.fraction(goalMl, scaleMax)
    val barColor = MaterialTheme.colorScheme.primary
    val dimmedBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(PlotHeight).testTag("history_chart")) {
            Row(modifier = Modifier.fillMaxSize()) {
                ordered.forEach { summary ->
                    val description = Formatters.chartDescription(summary.day, today, summary.totalMl, summary.goalMet)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(PlotHeight)
                            .testTag("chart_day")
                            .semantics { contentDescription = description },
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(PlotHeight * HistoryChart.fraction(summary.totalMl, scaleMax))
                                .background(if (summary.goalMet) barColor else dimmedBarColor)
                                .testTag("chart_bar"),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(y = -(PlotHeight * goalFraction - GoalLineThickness))
                    .fillMaxWidth()
                    .height(GoalLineThickness)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant)
                    .testTag("chart_goal_line"),
            )
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Start) {
            ordered.forEach { summary ->
                Text(
                    Formatters.shortDayName(summary.day),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
