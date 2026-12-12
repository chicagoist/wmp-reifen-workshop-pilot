package io.github.chicagoist.wmp

import android.app.Application
import android.content.Context
import io.github.chicagoist.wmp.data.local.WmpDatabase
import io.github.chicagoist.wmp.data.repository.RoomCustomerRepository
import io.github.chicagoist.wmp.data.repository.RoomVehicleRepository
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.repository.VehicleRepository

/**
 * Composition root.
 *
 * The pilot wires its objects by hand instead of pulling in a DI framework:
 * there is exactly one screen and one repository, and Hilt would be a
 * dependency with no problem to solve yet. The container is created lazily, so
 * the database is opened when something actually reads a customer.
 */
class WmpApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

class AppContainer(context: Context) {

    private val database by lazy { WmpDatabase.build(context) }

    val customerRepository: CustomerRepository by lazy {
        RoomCustomerRepository(database.customerDao())
    }

    val vehicleRepository: VehicleRepository by lazy {
        RoomVehicleRepository(database.vehicleDao())
    }
}
