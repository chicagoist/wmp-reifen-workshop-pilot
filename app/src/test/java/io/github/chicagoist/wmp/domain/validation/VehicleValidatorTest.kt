package io.github.chicagoist.wmp.domain.validation

import io.github.chicagoist.wmp.domain.model.CustomerId
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleValidatorTest {

    @Test
    fun `blank description is rejected`() {
        val errors = VehicleValidator.validate(
            VehicleDraft(description = " ", registrationPlate = "B-AB 1234"),
        )

        assertEquals(listOf(VehicleValidationError.Required(VehicleField.DESCRIPTION)), errors)
    }

    @Test
    fun `a vehicle without a vin and without a plate is rejected`() {
        val errors = VehicleValidator.validate(VehicleDraft(description = "VW Golf VII"))

        assertEquals(listOf(VehicleValidationError.IdentifierRequired()), errors)
    }

    @Test
    fun `a vehicle with only a plate is valid`() {
        val errors = VehicleValidator.validate(
            VehicleDraft(description = "VW Golf VII", registrationPlate = " B-AB 1234 "),
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun `a vehicle with only a vin is valid`() {
        val errors = VehicleValidator.validate(
            VehicleDraft(description = "VW Golf VII", vin = "wbadT43452g296706"),
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun `vehicle without customer is valid`() {
        val errors = VehicleValidator.validate(
            VehicleDraft(description = "VW Golf VII", registrationPlate = "B-AB 1234"),
        )

        assertTrue(errors.isEmpty())
    }

    @Test
    fun `vehicle with customer is valid`() {
        val draft = VehicleDraft(
            customerId = CustomerId(UUID.randomUUID()),
            description = "VW Golf VII",
            registrationPlate = "  B-AB 1234  ",
        )

        assertTrue(VehicleValidator.validate(draft).isEmpty())
    }

    @Test
    fun `normalize trims description and plate and drops blank plate`() {
        val normalized = VehicleValidator.normalize(
            VehicleDraft(description = "  VW Golf VII ", registrationPlate = "   "),
        )

        assertEquals("VW Golf VII", normalized.description)
        assertNull(normalized.registrationPlate)
        assertNull(normalized.customerId)
    }
}
