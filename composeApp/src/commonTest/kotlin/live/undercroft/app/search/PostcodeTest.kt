package live.undercroft.app.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PostcodeTest {
    @Test
    fun itNormalisesCaseAndSpaces() {
        assertEquals("ZZ1 1ZZ", Postcode.normalise("zz11zz"))
        assertEquals("ZZ1 1ZZ", Postcode.normalise("  zZ1   1zz "))
        assertEquals("ZZ12 3ZZ", Postcode.normalise("ZZ 12 3ZZ"))
        assertEquals("Z1A 1ZZ", Postcode.normalise("z1a1zz"))
    }

    @Test
    fun shortInputIsLeftAlone() {
        assertEquals("", Postcode.normalise("   "))
        assertEquals("ZZ1", Postcode.normalise("zz1"))
    }

    @Test
    fun itRecognisesAPostcodesShapeOnly() {
        assertTrue(Postcode.looksComplete("zz11zz"))
        assertTrue(Postcode.looksComplete("ZZ12 3ZZ"))
        assertTrue(Postcode.looksComplete("Z1A 1ZZ"))
        assertFalse(Postcode.looksComplete("ZZ1"))
        assertFalse(Postcode.looksComplete("12345"))
    }

    @Test
    fun theShapeHintWaitsForAFullLengthEntry() {
        assertFalse(Postcode.shouldHintShape(""))
        assertFalse(Postcode.shouldHintShape("ZZ1 1"))
        assertFalse(Postcode.shouldHintShape("ZZ1 1ZZ"))
        assertTrue(Postcode.shouldHintShape("12345"))
        assertTrue(Postcode.shouldHintShape("ZZ1 ZZZ"))
    }
}
