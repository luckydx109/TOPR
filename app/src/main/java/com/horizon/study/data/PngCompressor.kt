package com.horizon.study.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Pure-Kotlin lossless/PNG-8 adaptive image compressor.
 * Shrinks multi-megabyte photos & note screenshots down into KB while ALWAYS outputting
 * a genuine standard `.png` file (IHDR / PLTE / optional tRNS / IDAT / IEND) — NEVER JPEG.
 */
object PngCompressor {
    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    private const val LOSSLESS_FAST_KEEP_BYTES = 300 * 1024
    private const val TARGET_MAX_BYTES = 650 * 1024
    private const val TARGET_SOFT_BYTES = 520 * 1024

    fun compressToPngFile(srcFile: File, outFile: File): Boolean = runCatching {
        if (!srcFile.exists() || srcFile.length() <= 0L) return@runCatching false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(srcFile.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            srcFile.copyTo(outFile, overwrite = true)
            return@runCatching true
        }

        // Safely downsample huge camera originals during decode to prevent OOM
        var sampleSize = 1
        val decodeCap = 2048
        while (bounds.outWidth / sampleSize > decodeCap || bounds.outHeight / sampleSize > decodeCap) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(srcFile.absolutePath, opts) ?: return@runCatching false

        try {
            var bestBytes: ByteArray? = null
            val attempts = listOf(1280 to 256, 1280 to 128, 1024 to 192, 860 to 128)
            var currentBitmap: Bitmap? = null

            try {
                for ((maxDim, paletteColors) in attempts) {
                    val scaled = if (currentBitmap != null &&
                        max(currentBitmap.width, currentBitmap.height) <= maxDim
                    ) {
                        currentBitmap
                    } else {
                        val next = scaleDownIfNeeded(decoded, maxDim)
                        if (currentBitmap != null && currentBitmap !== decoded && currentBitmap !== next) {
                            currentBitmap.recycle()
                        }
                        currentBitmap = next
                        next
                    }

                    // On first crisp pass, keep true lossless PNG if already small (e.g., diagrams/text)
                    if (bestBytes == null) {
                        val lossless = encodeLosslessPng(scaled)
                        bestBytes = lossless
                        if (lossless.size <= LOSSLESS_FAST_KEEP_BYTES) {
                            break
                        }
                    }

                    val png8 = runCatching { encodePng8(scaled, paletteColors) }.getOrNull()
                    if (png8 != null && (bestBytes == null || png8.size < bestBytes.size)) {
                        bestBytes = png8
                    }

                    val curSize = bestBytes?.size ?: Int.MAX_VALUE
                    if (maxDim == 1280 && curSize <= TARGET_SOFT_BYTES) break
                    if (maxDim <= 1024 && curSize <= TARGET_MAX_BYTES) break
                }
            } finally {
                if (currentBitmap != null && currentBitmap !== decoded) {
                    currentBitmap.recycle()
                }
            }

            val finalBytes = bestBytes ?: encodeLosslessPng(decoded)
            FileOutputStream(outFile).use { fos ->
                fos.write(finalBytes)
                fos.flush()
            }
            true
        } finally {
            decoded.recycle()
        }
    }.getOrDefault(false)

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = max(w, h)
        if (longest <= maxDim) return src
        val scale = maxDim.toFloat() / longest.toFloat()
        val nw = (w * scale).toInt().coerceAtLeast(1)
        val nh = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }

    private fun encodeLosslessPng(bmp: Bitmap): ByteArray {
        val baos = ByteArrayOutputStream(64 * 1024)
        bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
        return baos.toByteArray()
    }

    private class ColorBox(val pixels: IntArray, val start: Int, val end: Int) {
        var minR = 255; var maxR = 0
        var minG = 255; var maxG = 0
        var minB = 255; var maxB = 0
        val count: Int get() = end - start

        init {
            for (i in start until end) {
                val c = pixels[i]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                if (r < minR) minR = r; if (r > maxR) maxR = r
                if (g < minG) minG = g; if (g > maxG) maxG = g
                if (b < minB) minB = b; if (b > maxB) maxB = b
            }
        }

        val rSpan: Int get() = maxR - minR
        val gSpan: Int get() = maxG - minG
        val bSpan: Int get() = maxB - minB
        val maxSpan: Int get() = maxOf(rSpan, gSpan, bSpan)

        fun dominantChannel(): Int = when {
            rSpan >= gSpan && rSpan >= bSpan -> 0
            gSpan >= bSpan -> 1
            else -> 2
        }

        fun split(): Pair<ColorBox, ColorBox>? {
            if (count < 2) return null
            val ch = dominantChannel()
            val shift = when (ch) { 0 -> 16; 1 -> 8; else -> 0 }
            // Fast 256-bin counting sort along the dominant channel (O(n), zero boxing!)
            val counts = IntArray(256)
            for (i in start until end) {
                counts[(pixels[i] ushr shift) and 0xFF]++
            }
            val half = count / 2
            var acc = 0
            var splitBin = 0
            for (bin in 0..255) {
                acc += counts[bin]
                if (acc >= half) {
                    splitBin = bin
                    break
                }
            }
            var lo = start
            var hi = end - 1
            while (lo <= hi) {
                val v = (pixels[lo] ushr shift) and 0xFF
                if (v <= splitBin) {
                    lo++
                } else {
                    val tmp = pixels[lo]
                    pixels[lo] = pixels[hi]
                    pixels[hi] = tmp
                    hi--
                }
            }
            if (lo <= start || lo >= end) {
                val mid = (start + end) ushr 1
                return ColorBox(pixels, start, mid) to ColorBox(pixels, mid, end)
            }
            return ColorBox(pixels, start, lo) to ColorBox(pixels, lo, end)
        }

        fun averageColor(): Int {
            var sr = 0L; var sg = 0L; var sb = 0L
            for (i in start until end) {
                val c = pixels[i]
                sr += (c ushr 16) and 0xFF
                sg += (c ushr 8) and 0xFF
                sb += c and 0xFF
            }
            val n = count.coerceAtLeast(1)
            val r = (sr / n).toInt().coerceIn(0, 255)
            val g = (sg / n).toInt().coerceIn(0, 255)
            val b = (sb / n).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    private fun encodePng8(bmp: Bitmap, maxColors: Int): ByteArray {
        val w = bmp.width
        val h = bmp.height
        val total = w * h
        val pixels = IntArray(total)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        var hasAlpha = false
        for (i in 0 until total) {
            if (((pixels[i] ushr 24) and 0xFF) < 240) {
                hasAlpha = true
                break
            }
        }

        // Uniformly sample up to ~16,384 opaque pixels for ultra-fast adaptive median-cut
        val stride = max(1, ceil(sqrt(total.toDouble() / 16384.0)).toInt())
        val sampleBuf = IntArray(((total / (stride * stride)) + 1024).coerceAtMost(32_768))
        var sCount = 0
        var y = 0
        while (y < h) {
            var x = 0
            val rowOff = y * w
            while (x < w) {
                val argb = pixels[rowOff + x]
                if (((argb ushr 24) and 0xFF) >= 240) {
                    if (sCount < sampleBuf.size) {
                        sampleBuf[sCount++] = argb
                    }
                }
                x += stride
            }
            y += stride
        }

        val paletteLimit = maxColors.coerceIn(16, 256) - (if (hasAlpha) 1 else 0)
        val paletteList = ArrayList<Int>(maxColors)
        if (hasAlpha) {
            paletteList.add(0x00000000) // Index 0 reserved for transparency via tRNS
        }

        if (sCount == 0) {
            paletteList.add(0xFF000000.toInt())
        } else {
            val boxes = ArrayList<ColorBox>(paletteLimit)
            boxes.add(ColorBox(sampleBuf, 0, sCount))
            while (boxes.size < paletteLimit) {
                var bestIdx = -1
                var bestScore = 0L
                for (i in boxes.indices) {
                    val b = boxes[i]
                    val span = b.maxSpan
                    if (span <= 2 || b.count < 2) continue
                    val score = span.toLong() * b.count.toLong()
                    if (score > bestScore) {
                        bestScore = score
                        bestIdx = i
                    }
                }
                if (bestIdx < 0) break
                val split = boxes[bestIdx].split() ?: break
                boxes[bestIdx] = split.first
                boxes.add(split.second)
            }
            for (b in boxes) {
                paletteList.add(b.averageColor())
            }
        }

        val palSize = paletteList.size
        val palR = IntArray(palSize)
        val palG = IntArray(palSize)
        val palB = IntArray(palSize)
        val plteBytes = ByteArray(palSize * 3)
        for (i in 0 until palSize) {
            val c = paletteList[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            palR[i] = r; palG[i] = g; palB[i] = b
            plteBytes[i * 3] = r.toByte()
            plteBytes[i * 3 + 1] = g.toByte()
            plteBytes[i * 3 + 2] = b.toByte()
        }

        // Fast 15-bit RGB memoization table for nearest palette lookup
        val startOpaqueIdx = if (hasAlpha) 1 else 0
        val lut = IntArray(32768) { -1 }
        val scanlines = ByteArray(h * (w + 1))

        for (ry in 0 until h) {
            val rowOut = ry * (w + 1)
            scanlines[rowOut] = 0 // Filter type 0 (None) compresses crisp text & flats exceptionally well
            val rowIn = ry * w
            for (rx in 0 until w) {
                val argb = pixels[rowIn + rx]
                val a = (argb ushr 24) and 0xFF
                if (hasAlpha && a < 128) {
                    scanlines[rowOut + 1 + rx] = 0
                } else {
                    val r = (argb ushr 16) and 0xFF
                    val g = (argb ushr 8) and 0xFF
                    val b = argb and 0xFF
                    val key = ((r ushr 3) shl 10) or ((g ushr 3) shl 5) or (b ushr 3)
                    var best = lut[key]
                    if (best < 0) {
                        var bestDist = Int.MAX_VALUE
                        best = startOpaqueIdx.coerceAtMost(palSize - 1)
                        for (pi in startOpaqueIdx until palSize) {
                            val dr = r - palR[pi]
                            val dg = g - palG[pi]
                            val db = b - palB[pi]
                            // Weighted human perceptual distance (green sharpest for text clarity)
                            val dist = dr * dr * 2 + dg * dg * 4 + db * db * 3
                            if (dist < bestDist) {
                                bestDist = dist
                                best = pi
                                if (dist == 0) break
                            }
                        }
                        lut[key] = best
                    }
                    scanlines[rowOut + 1 + rx] = best.toByte()
                }
            }
        }

        // Compress scanlines with zlib BEST_COMPRESSION (level 9)
        val idatOut = ByteArrayOutputStream(scanlines.size / 3 + 1024)
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        try {
            DeflaterOutputStream(idatOut, deflater).use { dos ->
                dos.write(scanlines)
            }
        } finally {
            deflater.end()
        }
        val idatBytes = idatOut.toByteArray()

        // Assemble standard PNG binary
        val pngOut = ByteArrayOutputStream(idatBytes.size + plteBytes.size + 128)
        pngOut.write(PNG_SIGNATURE)

        val ihdr = ByteArrayOutputStream(13)
        DataOutputStream(ihdr).use { dos ->
            dos.writeInt(w)
            dos.writeInt(h)
            dos.writeByte(8) // bitDepth = 8
            dos.writeByte(3) // colorType = 3 (Indexed-color PNG-8)
            dos.writeByte(0) // compression = deflate
            dos.writeByte(0) // filter = adaptive
            dos.writeByte(0) // interlace = none
        }
        writeChunk(pngOut, "IHDR", ihdr.toByteArray())
        writeChunk(pngOut, "PLTE", plteBytes)
        if (hasAlpha) {
            writeChunk(pngOut, "tRNS", byteArrayOf(0))
        }
        writeChunk(pngOut, "IDAT", idatBytes)
        writeChunk(pngOut, "IEND", ByteArray(0))
        return pngOut.toByteArray()
    }

    private fun writeChunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
        val dos = DataOutputStream(out)
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        dos.writeInt(data.size)
        dos.write(typeBytes)
        if (data.isNotEmpty()) dos.write(data)
        val crc = CRC32()
        crc.update(typeBytes)
        if (data.isNotEmpty()) crc.update(data)
        dos.writeInt(crc.value.toInt())
    }
}
