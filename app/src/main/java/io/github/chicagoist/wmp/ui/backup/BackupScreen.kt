package io.github.chicagoist.wmp.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.chicagoist.wmp.data.backup.BackupFileStore
import io.github.chicagoist.wmp.domain.backup.MergeReport
import io.github.chicagoist.wmp.domain.repository.BackupRepository
import java.time.Instant

/**
 * Entry point of the data screen.
 *
 * The save dialog asks for the file name; the open dialog shows every file,
 * because a backup may be stored under a name the phone does not map to JSON.
 */
@Composable
fun BackupRoute(
    repository: BackupRepository,
    fileStore: BackupFileStore,
    modifier: Modifier = Modifier,
    now: () -> Instant = Instant::now,
) {
    val viewModel: BackupViewModel = viewModel(
        factory = viewModelFactory {
            initializer { BackupViewModel(repository, fileStore, now) }
        },
    )
    val state by viewModel.state.collectAsState()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(viewModel::export) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::import) }

    BackupScreen(
        state = state,
        onExport = { exportLauncher.launch(viewModel.suggestedFileName()) },
        onImport = { importLauncher.launch(arrayOf("*/*")) },
        modifier = modifier,
    )
}

@Composable
fun BackupScreen(
    state: BackupUiState,
    onExport: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Data",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Move the workshop data between phones. The file holds customers, " +
                "vehicles, VIN answers and wheel values.",
            style = MaterialTheme.typography.bodySmall,
        )

        Button(
            onClick = onExport,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Export to a file")
        }
        OutlinedButton(
            onClick = onImport,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Import a file")
        }

        if (state.busy) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator()
                Text("Working…", style = MaterialTheme.typography.bodyMedium)
            }
        }

        state.error?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        state.message?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        state.report?.let { report -> ReportCard(report) }

        HorizontalDivider()

        Text(
            text = "How the import works",
            style = MaterialTheme.typography.titleSmall,
        )
        mergeRules.forEach { rule ->
            Text(
                text = "• $rule",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Surface(
            tonalElevation = 2.dp,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Keep the file private",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "The file contains customer names, registration plates and VINs. " +
                        "Send it only to people who may see that data.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Counts are shown only when they are not zero, so a short report stays short. */
@Composable
private fun ReportCard(report: MergeReport) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "Report",
            style = MaterialTheme.typography.titleSmall,
        )
        if (report.customersAdded > 0) {
            Text("Customers added: ${report.customersAdded}", style = MaterialTheme.typography.bodySmall)
        }
        if (report.customersUpdated > 0) {
            Text("Customers updated: ${report.customersUpdated}", style = MaterialTheme.typography.bodySmall)
        }
        if (report.vehiclesAdded > 0) {
            Text("Vehicles added: ${report.vehiclesAdded}", style = MaterialTheme.typography.bodySmall)
        }
        if (report.vehiclesUpdated > 0) {
            Text("Vehicles updated: ${report.vehiclesUpdated}", style = MaterialTheme.typography.bodySmall)
        }
        if (report.vinRecordsAdded > 0) {
            Text("VIN records added: ${report.vinRecordsAdded}", style = MaterialTheme.typography.bodySmall)
        }
        if (report.vinRecordsUpdated > 0) {
            Text("VIN records updated: ${report.vinRecordsUpdated}", style = MaterialTheme.typography.bodySmall)
        }
        if (report.wheelValuesAdded > 0) {
            Text("Wheel values added: ${report.wheelValuesAdded}", style = MaterialTheme.typography.bodySmall)
        }
        if (report.skipped > 0) {
            Text(
                "Already present or older, left unchanged: ${report.skipped}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (!report.hasChanges && report.skipped == 0) {
            Text("The file is empty.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

private val mergeRules = listOf(
    "An import adds records. It never deletes a record.",
    "A newer record replaces an older version of the same record.",
    "A car with the same VIN stays one car, even when it came from two phones.",
    "A wheel value is never overwritten: a correction is a new row.",
    "The file is readable JSON, not a database copy.",
)
