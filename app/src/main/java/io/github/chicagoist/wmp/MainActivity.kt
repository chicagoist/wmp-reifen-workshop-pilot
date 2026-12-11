package io.github.chicagoist.wmp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Phase 0 entry point. It intentionally contains no domain logic; it only proves
 * that the Compose application shell builds and starts.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PhaseZeroBaselineScreen()
                }
            }
        }
    }
}

@Composable
private fun PhaseZeroBaselineScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "WMP Reifen Workshop Pilot",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Phase 0 baseline. The application shell builds and runs. " +
                "No customer, vehicle, inspection, or inventory features are implemented yet.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
