package io.github.chicagoist.wmp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import io.github.chicagoist.wmp.ui.customers.CustomersRoute

/**
 * Single entry point of the pilot.
 *
 * The Phase 0 placeholder screen is gone: the application shows the one screen
 * Phase 1 authorized — the customer list with its create field, and the
 * optional vehicles of the selected customer.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as WmpApplication).container
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CustomersRoute(
                        customerRepository = container.customerRepository,
                        vehicleRepository = container.vehicleRepository,
                    )
                }
            }
        }
    }
}
