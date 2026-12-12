package io.github.chicagoist.wmp.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerValidatorTest {

    @Test
    fun `blank display name is rejected`() {
        val errors = CustomerValidator.validate(CustomerDraft(displayName = ""))

        assertEquals(listOf(CustomerValidationError.Required(CustomerField.DISPLAY_NAME)), errors)
    }

    @Test
    fun `whitespace only display name is rejected`() {
        val errors = CustomerValidator.validate(CustomerDraft(displayName = "   \t"))

        assertTrue(errors.any { it is CustomerValidationError.Required })
    }

    @Test
    fun `non blank display name is accepted`() {
        val errors = CustomerValidator.validate(CustomerDraft(displayName = "Autohaus Nord"))

        assertTrue(errors.isEmpty())
    }

    @Test
    fun `normalize trims text and drops blank optional notes`() {
        val normalized = CustomerValidator.normalize(
            CustomerDraft(displayName = "  Autohaus Nord  ", notes = "   "),
        )

        assertEquals("Autohaus Nord", normalized.displayName)
        assertEquals(null, normalized.notes)
    }

    @Test
    fun `normalize keeps meaningful notes`() {
        val normalized = CustomerValidator.normalize(
            CustomerDraft(displayName = "Autohaus Nord", notes = "  Winter storage  "),
        )

        assertEquals("Winter storage", normalized.notes)
    }
}
