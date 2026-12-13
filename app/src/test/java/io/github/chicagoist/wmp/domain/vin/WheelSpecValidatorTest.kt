package io.github.chicagoist.wmp.domain.vin

import org.junit.Assert.assertEquals
import org.junit.Test

class WheelSpecValidatorTest {

    @Test
    fun `a full record passes`() {
        val draft = WheelSpecDraft(
            make = "BMW",
            model = "525i",
            modelYear = 2002,
            bodyType = BodyType.SALOON,
            fuelType = FuelType.PETROL,
            tyreSize = "225/55 R16 95W",
            boltCount = 5,
            boltTorqueNm = 130,
            pressureFrontKpa = 220,
            pressureRearKpa = 240,
            sourceNote = "BMW owner's manual, page 210",
        )

        assertEquals(emptyList<WheelSpecValidationError>(), WheelSpecValidator.validate(draft))
    }

    @Test
    fun `a tyre size alone is enough and nothing is required to be a number`() {
        val draft = WheelSpecDraft(make = "BMW", model = "525i", tyreSize = "225/55 R16", sourceNote = "tyre")

        assertEquals(emptyList<WheelSpecValidationError>(), WheelSpecValidator.validate(draft))
    }

    @Test
    fun `an empty record is refused`() {
        val draft = WheelSpecDraft(make = "BMW", model = "525i", sourceNote = "manual")

        assertEquals(
            listOf(WheelSpecValidationError.NoValues),
            WheelSpecValidator.validate(draft),
        )
    }

    @Test
    fun `a blank make or model is refused`() {
        val noMake = WheelSpecDraft(make = "  ", model = "525i", boltCount = 5, sourceNote = "manual")
        val noModel = WheelSpecDraft(make = "BMW", model = "", boltCount = 5, sourceNote = "manual")

        assertEquals(
            listOf(WheelSpecValidationError.MakeOrModelRequired),
            WheelSpecValidator.validate(noMake),
        )
        assertEquals(
            listOf(WheelSpecValidationError.MakeOrModelRequired),
            WheelSpecValidator.validate(noModel),
        )
    }

    @Test
    fun `a missing source is refused`() {
        val draft = WheelSpecDraft(make = "BMW", model = "525i", boltCount = 5, sourceNote = " ")

        assertEquals(
            listOf(WheelSpecValidationError.SourceNoteRequired),
            WheelSpecValidator.validate(draft),
        )
    }

    @Test
    fun `a zero bolt count or torque is refused as no measurement`() {
        val draft = WheelSpecDraft(
            make = "BMW",
            model = "525i",
            boltCount = 0,
            boltTorqueNm = 0,
            sourceNote = "manual",
        )

        assertEquals(
            listOf(
                WheelSpecValidationError.NotPositive(WheelSpecField.BOLT_COUNT),
                WheelSpecValidationError.NotPositive(WheelSpecField.TORQUE),
            ),
            WheelSpecValidator.validate(draft),
        )
    }

    @Test
    fun `normalize trims the texts and turns a blank tyre size into null`() {
        val normalized = WheelSpecValidator.normalize(
            WheelSpecDraft(
                make = "  BMW ",
                model = " 525i  ",
                tyreSize = "   ",
                sourceNote = " manual ",
                sourceUrl = "  ",
            ),
        )

        assertEquals("BMW", normalized.make)
        assertEquals("525i", normalized.model)
        assertEquals(null, normalized.tyreSize)
        assertEquals("manual", normalized.sourceNote)
        assertEquals(null, normalized.sourceUrl)
    }
}
