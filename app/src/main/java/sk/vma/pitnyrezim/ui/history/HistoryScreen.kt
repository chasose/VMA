package sk.vma.pitnyrezim.ui.history

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sk.vma.pitnyrezim.R
import sk.vma.pitnyrezim.domain.Formatters

@Composable
fun HistoryScreen(viewModel: HistoryViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val days = state.days
    // Najnovší deň je prvý a je to dnešok (H1).
    val today = days.firstOrNull()?.day
    Column(
        modifier = Modifier.fillMaxSize().testTag("screen_history").verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        WeekChart(days, state.goalMl)
        days.forEach { summary ->
            Row(
                modifier = Modifier.fillMaxWidth().testTag("history_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(Formatters.dayLabel(summary.day, today ?: summary.day), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (summary.goalMet) {
                        Text(stringResource(R.string.history_goal_met), style = MaterialTheme.typography.labelLarge)
                    }
                    Text(Formatters.ml(summary.totalMl), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
