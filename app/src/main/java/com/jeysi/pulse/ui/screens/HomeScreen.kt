package com.jeysi.pulse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.ui.viewmodel.PulseUiState

@Composable
fun HomeScreen(
    uiState: PulseUiState = PulseUiState(),
    onLogPeriod: (String, String?) -> Unit = { _, _ -> },
    onSaveDailyLog: (DailyLogEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Home",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
