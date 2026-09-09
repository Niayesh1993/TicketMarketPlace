package com.example.ticketmarketplace.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import com.google.zxing.oned.EAN13Writer

// The wallet's barcode is documented as EAN-13 (13-digit numeric, valid
// check digit) — see OwnedTicket.barcode's schema doc. EAN13Writer validates
// and encodes that exact format, rather than a generic symbology that
// wouldn't actually match what the data is.
internal fun encodeEan13(content: String, widthPx: Int, heightPx: Int): BitMatrix? =
    try {
        EAN13Writer().encode(content, BarcodeFormat.EAN_13, widthPx, heightPx)
    } catch (e: WriterException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

private fun BitMatrix.toBitmap(): Bitmap {
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        val rowOffset = y * width
        for (x in 0 until width) {
            pixels[rowOffset + x] = if (get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.RGB_565)
}

/**
 * Renders [content] as a scannable EAN-13 barcode. Falls back to the raw
 * digits as plain text if the value can't be encoded — a single malformed
 * barcode shouldn't take down the whole wallet card.
 */
@Composable
fun BarcodeImage(
    content: String,
    modifier: Modifier = Modifier,
    width: Dp = 200.dp,
    height: Dp = 50.dp
) {
    val density = LocalDensity.current
    val widthPx = with(density) { width.roundToPx() }
    val heightPx = with(density) { height.roundToPx() }

    val bitmap = remember(content, widthPx, heightPx) {
        encodeEan13(content, widthPx, heightPx)?.toBitmap()
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.FillBounds
        )
    } else {
        Text(content, style = MaterialTheme.typography.bodySmall, modifier = modifier)
    }
}
