package io.github.chicagoist.wmp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.chicagoist.wmp.ui.backup.BackupRoute
import io.github.chicagoist.wmp.ui.customers.CustomersRoute
import io.github.chicagoist.wmp.ui.vin.VinRoute

/**
 * Single entry point of the pilot.
 *
 * Two screens share one activity, switched by a tab row: the Phase 1 customer
 * list and the vehicle data screen with its VIN field. A navigation library
 * would add a graph with two destinations and no arguments.
 *
 * The activity draws edge to edge, as Android 15 and newer require. Without
 * the inset padding the tab row sits under the status bar and the system takes
 * its taps, so the second tab can never be opened.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as WmpApplication).container
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var screen by remember { mutableStateOf(WmpScreen.CUSTOMERS) }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    ) {
                        PrimaryTabRow(selectedTabIndex = screen.ordinal) {
                            WmpScreen.entries.forEach { tab ->
                                Tab(
                                    selected = screen == tab,
                                    onClick = { screen = tab },
                                    text = { Text(tab.title) },
                                )
                            }
                        }

                        when (screen) {
                            WmpScreen.CUSTOMERS -> CustomersRoute(
                                customerRepository = container.customerRepository,
                                vehicleRepository = container.vehicleRepository,
                                vehicleDataRepository = container.vehicleDataRepository,
                                modifier = Modifier.weight(1f),
                            )

                            WmpScreen.VEHICLE_DATA -> VinRoute(
                                repository = container.vehicleDataRepository,
                                modifier = Modifier.weight(1f),
                            )

                            WmpScreen.DATA -> BackupRoute(
                                repository = container.backupRepository,
                                fileStore = container.backupFileStore,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class WmpScreen(val title: String) {
    CUSTOMERS("Customers"),
    VEHICLE_DATA("Wheels by VIN"),
    DATA("Data"),
}
