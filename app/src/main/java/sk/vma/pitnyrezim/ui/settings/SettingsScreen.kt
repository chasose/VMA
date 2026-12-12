package sk.vma.pitnyrezim.ui.settings

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.selection.toggleable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import sk.vma.pitnyrezim.BuildConfig
import sk.vma.pitnyrezim.R
import sk.vma.pitnyrezim.domain.Formatters

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshNotificationsWarning() }
    Column(
        modifier = Modifier.fillMaxSize().testTag("screen_settings").verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_daily_goal), style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { viewModel.decreaseGoal() }, enabled = state.canDecrease) {
                    Icon(painterResource(R.drawable.ic_remove), contentDescription = stringResource(R.string.settings_decrease_goal))
                }
                Text(Formatters.ml(state.goalMl), style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = { viewModel.increaseGoal() }, enabled = state.canIncrease) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.settings_increase_goal))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = state.remindersEnabled,
                    role = Role.Switch,
                    onValueChange = { viewModel.setRemindersEnabled(it) },
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_reminders), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.settings_reminders_description),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Switch(checked = state.remindersEnabled, onCheckedChange = null)
        }
        if (state.showNotificationsWarning) {
            Text(
                stringResource(R.string.settings_notifications_warning),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (BuildConfig.DEBUG) {
            OutlinedButton(onClick = { viewModel.sendTestReminder() }) {
                Text(stringResource(R.string.settings_send_test_reminder))
            }
        }
    }
}
