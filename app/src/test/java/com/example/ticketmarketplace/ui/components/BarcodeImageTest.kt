package com.example.ticketmarketplace.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

// Only the encoding step is tested here — turning a BitMatrix into an
// android.graphics.Bitmap needs a real Android runtime (Robolectric or an
// instrumented test), which is more than this one conversion step is worth.
// encodeEan13 itself is plain ZXing, no Android dependency, so it runs on
// a normal JVM unit test.
class BarcodeImageTest {

    // A genuinely valid EAN-13 (correct GS1 mod-10 check digit), matching
    // the shape the backend actually generates — see OwnedTicket.barcode's
    // schema doc.
    private val validEan13 = "5901234123457"

    @Test
    fun `encodeEan13 succeeds for a valid EAN-13 value`() {
        val matrix = encodeEan13(validEan13, widthPx = 200, heightPx = 50)

        assertNotNull(matrix)
        assertEquals(200, matrix!!.width)
    }

    @Test
    fun `encodeEan13 returns null for a value with an invalid check digit`() {
        val matrix = encodeEan13("5901234123450", widthPx = 200, heightPx = 50)

        assertNull(matrix)
    }

    @Test
    fun `encodeEan13 returns null for a value that isn't 12 or 13 digits`() {
        val matrix = encodeEan13("12345", widthPx = 200, heightPx = 50)

        assertNull(matrix)
    }

    @Test
    fun `encodeEan13 returns null for non-numeric content`() {
        val matrix = encodeEan13("not-a-barcode", widthPx = 200, heightPx = 50)

        assertNull(matrix)
    }
}
