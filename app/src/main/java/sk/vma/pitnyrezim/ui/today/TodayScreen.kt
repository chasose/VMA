package sk.vma.pitnyrezim.ui.today

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sk.vma.pitnyrezim.R
import sk.vma.pitnyrezim.domain.Formatters

@Composable
fun TodayScreen(viewModel: TodayViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showCustomDialog by rememberSaveable { mutableStateOf(false) }
    if (showCustomDialog) {
        CustomAmountDialog(
            onAdd = { amount ->
                showCustomDialog = false
                viewModel.add(amount)
            },
            onDismiss = { showCustomDialog = false },
        )
    }
    Column(
        modifier = Modifier.fillMaxSize().testTag("screen_today").verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(Formatters.ml(state.totalMl), style = MaterialTheme.typography.displayLarge)
        Text(Formatters.goalLine(state.totalMl, state.goalMl), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(24.dp))
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier.fillMaxWidth().testTag("progress"),
        )
        Spacer(Modifier.height(8.dp))
        if (state.goalMet) {
            Text(stringResource(R.string.goal_reached), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = { viewModel.add(250) }) { Text(stringResource(R.string.add_250)) }
            Button(onClick = { viewModel.add(500) }) { Text(stringResource(R.string.add_500)) }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { showCustomDialog = true }) { Text(stringResource(R.string.custom_amount)) }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { viewModel.undo() }, enabled = state.canUndo) {
            Text(stringResource(R.string.undo_last))
        }
    }
}
