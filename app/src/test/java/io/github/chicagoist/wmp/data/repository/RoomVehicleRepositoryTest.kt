package io.github.chicagoist.wmp.data.repository

import io.github.chicagoist.wmp.data.local.VehicleDao
import io.github.chicagoist.wmp.data.local.VehicleEntity
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.validation.VehicleCreation
import io.github.chicagoist.wmp.domain.validation.VehicleDraft
import io.github.chicagoist.wmp.domain.validation.VehicleField
import io.github.chicagoist.wmp.domain.validation.VehicleValidationError
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomVehicleRepositoryTest {

    private val now = Instant.parse("2026-12-12T12:00:00Z")

    @Test
    fun `an empty description is rejected and never written`() = runBlocking {
        val dao = FakeVehicleDao()
        val repository = RoomVehicleRepository(dao)

        val result = repository.create(VehicleDraft(description = ""), now)

        assertEquals(
            listOf(VehicleValidationError.Required(VehicleField.DESCRIPTION)),
            (result as VehicleCreation.Rejected).errors,
        )
        assertTrue(dao.rows.isEmpty())
    }

    @Test
    fun `a vehicle without a customer is valid`() = runBlocking {
        val repository = RoomVehicleRepository(FakeVehicleDao())

        val result = repository.create(VehicleDraft(description = " VW Golf VII "), now)

        val vehicle = (result as VehicleCreation.Created).vehicle
        assertNull(vehicle.customerId)
        assertEquals("VW Golf VII", vehicle.description)
    }

    @Test
    fun `a vehicle keeps its optional customer association`() = runBlocking {
        val dao = FakeVehicleDao()
        val repository = RoomVehicleRepository(dao)
        val customerId = CustomerId.random()

        val result = repository.create(
            VehicleDraft(
                customerId = customerId,
                description = "VW Golf VII",
                registrationPlate = " B-AB 1234 ",
            ),
            now,
        )

        val vehicle = (result as VehicleCreation.Created).vehicle
        assertEquals(customerId, vehicle.customerId)
        assertEquals("B-AB 1234", vehicle.registrationPlate)
        assertEquals(customerId.value.toString(), dao.rows.single().customerId)
    }

    @Test
    fun `a vin is normalised and stored`() = runBlocking {
        val dao = FakeVehicleDao()
        val repository = RoomVehicleRepository(dao)

        val result = repository.create(
            VehicleDraft(description = "Kombi", vin = " wbadT43452g296706 "),
            now,
        )

        val vehicle = (result as VehicleCreation.Created).vehicle
        assertEquals("WBADT43452G296706", vehicle.vin?.value)
        assertEquals("WBADT43452G296706", dao.rows.single().vin)
    }

    @Test
    fun `an invalid vin is rejected and nothing is written`() = runBlocking {
        val dao = FakeVehicleDao()
        val repository = RoomVehicleRepository(dao)

        val result = repository.create(VehicleDraft(description = "Kombi", vin = "12345"), now)

        val error = (result as VehicleCreation.Rejected).errors.single()
        assertTrue(error is VehicleValidationError.InvalidVin)
        assertTrue(dao.rows.isEmpty())
    }

    @Test
    fun `a vehicle keeps no vin when none is given`() = runBlocking {
        val dao = FakeVehicleDao()
        val repository = RoomVehicleRepository(dao)

        repository.create(VehicleDraft(description = "Kombi", vin = "   "), now)

        assertNull(dao.rows.single().vin)
    }

    @Test
    fun `vehicles are observable per customer`() = runBlocking {
        val repository = RoomVehicleRepository(FakeVehicleDao())
        val customerId = CustomerId.random()
        repository.create(VehicleDraft(customerId = customerId, description = "VW Golf VII"), now)
        repository.create(VehicleDraft(description = "Unassigned"), now)

        val vehicles = repository.observeVehiclesOf(customerId).first()

        assertEquals(listOf("VW Golf VII"), vehicles.map { it.description })
    }

    @Test
    fun `an unknown vehicle identifier returns null`() = runBlocking {
        val repository = RoomVehicleRepository(FakeVehicleDao())

        assertNull(repository.vehicleById(VehicleId.random()))
    }

    private class FakeVehicleDao : VehicleDao {
        val rows = mutableListOf<VehicleEntity>()
        private val state = MutableStateFlow<List<VehicleEntity>>(emptyList())

        override fun observeForCustomer(customerId: String): Flow<List<VehicleEntity>> =
            MutableStateFlow(rows.filter { it.customerId == customerId })

        override suspend fun findById(id: String): VehicleEntity? = rows.firstOrNull { it.id == id }

        override suspend fun insert(entity: VehicleEntity) {
            rows += entity
            state.value = rows.toList()
        }
    }
}
