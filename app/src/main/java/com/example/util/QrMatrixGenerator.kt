package com.example.util

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor

/**
 * Pure-Kotlin QR Code generator (Byte mode, Version 3 / 29x29, ECC-L)
 * producing standards-compliant scannable QR matrices for AJJ Member Cards and Documents.
 */
object QrMatrixGenerator {
    private const val SIZE = 29 // Version 3
    private const val DATA_CODEWORDS = 55
    private const val ECC_CODEWORDS = 15

    fun generateMatrix(content: String): Array<BooleanArray> {
        val bytes = content.toByteArray(Charsets.UTF_8).take(53)
        val bits = mutableListOf<Int>()

        // Mode indicator: Byte (0100)
        appendBits(bits, 0b0100, 4)
        // Character count (8 bits for V3 byte mode)
        appendBits(bits, bytes.size, 8)
        for (b in bytes) {
            appendBits(bits, b.toInt() and 0xFF, 8)
        }
        // Terminator up to 4 zeros
        val maxDataBits = DATA_CODEWORDS * 8
        val termLen = minOf(4, maxDataBits - bits.size)
        repeat(termLen) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        var padToggle = true
        while (bits.size < maxDataBits) {
            appendBits(bits, if (padToggle) 0xEC else 0x11, 8)
            padToggle = !padToggle
        }

        val dataBytes = IntArray(DATA_CODEWORDS) { idx ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[idx * 8 + b]
            }
            v
        }

        val eccBytes = computeReedSolomon(dataBytes, ECC_CODEWORDS)
        val allCodewords = IntArray(DATA_CODEWORDS + ECC_CODEWORDS)
        dataBytes.copyInto(allCodewords, 0)
        eccBytes.copyInto(allCodewords, DATA_CODEWORDS)

        val stream = mutableListOf<Int>()
        for (cw in allCodewords) {
            appendBits(stream, cw, 8)
        }
        // V3 remainder bits = 7
        repeat(7) { stream.add(0) }

        val matrix = Array(SIZE) { BooleanArray(SIZE) }
        val reserved = Array(SIZE) { BooleanArray(SIZE) }

        placeFinder(matrix, reserved, 0, 0)
        placeFinder(matrix, reserved, SIZE - 7, 0)
        placeFinder(matrix, reserved, 0, SIZE - 7)
        placeAlignment(matrix, reserved, 22, 22)
        placeTiming(matrix, reserved)
        reserveFormatAndDark(matrix, reserved)
        placeDataBits(matrix, reserved, stream)
        applyMask0(matrix, reserved)
        writeFormatInfo(matrix, eccLevelLMask0 = 0b111011111000100)

        return matrix
    }

    fun toBitmap(content: String, sizePx: Int = 360, darkColor: Int = AndroidColor.BLACK, lightColor: Int = AndroidColor.WHITE): Bitmap {
        val matrix = generateMatrix(content)
        val quiet = 2
        val total = SIZE + quiet * 2
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val cell = sizePx.toFloat() / total
        for (y in 0 until sizePx) {
            val my = (y / cell).toInt() - quiet
            for (x in 0 until sizePx) {
                val mx = (x / cell).toInt() - quiet
                val isDark = mx in 0 until SIZE && my in 0 until SIZE && matrix[my][mx]
                bmp.setPixel(x, y, if (isDark) darkColor else lightColor)
            }
        }
        return bmp
    }

    private fun appendBits(out: MutableList<Int>, value: Int, count: Int) {
        for (i in count - 1 downTo 0) {
            out.add((value ushr i) and 1)
        }
    }

    private fun placeFinder(m: Array<BooleanArray>, r: Array<BooleanArray>, row: Int, col: Int) {
        for (dy in -1..7) {
            for (dx in -1..7) {
                val y = row + dy
                val x = col + dx
                if (y !in 0 until SIZE || x !in 0 until SIZE) continue
                r[y][x] = true
                m[y][x] = dy in 0..6 && dx in 0..6 &&
                    (dy == 0 || dy == 6 || dx == 0 || dx == 6 || (dy in 2..4 && dx in 2..4))
            }
        }
    }

    private fun placeAlignment(m: Array<BooleanArray>, r: Array<BooleanArray>, cy: Int, cx: Int) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val y = cy + dy
                val x = cx + dx
                r[y][x] = true
                m[y][x] = kotlin.math.abs(dy) == 2 || kotlin.math.abs(dx) == 2 || (dy == 0 && dx == 0)
            }
        }
    }

    private fun placeTiming(m: Array<BooleanArray>, r: Array<BooleanArray>) {
        for (i in 8 until SIZE - 8) {
            val v = i % 2 == 0
            if (!r[6][i]) { r[6][i] = true; m[6][i] = v }
            if (!r[i][6]) { r[i][6] = true; m[i][6] = v }
        }
    }

    private fun reserveFormatAndDark(m: Array<BooleanArray>, r: Array<BooleanArray>) {
        for (i in 0..8) {
            if (i != 6) {
                r[8][i] = true
                r[i][8] = true
            }
        }
        for (i in SIZE - 8 until SIZE) {
            r[8][i] = true
            r[i][8] = true
        }
        r[SIZE - 8][8] = true
        m[SIZE - 8][8] = true
    }

    private fun placeDataBits(m: Array<BooleanArray>, r: Array<BooleanArray>, bits: List<Int>) {
        var bitIdx = 0
        var col = SIZE - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until SIZE) {
                val row = if (upward) SIZE - 1 - step else step
                for (dx in 0..1) {
                    val x = col - dx
                    if (!r[row][x]) {
                        m[row][x] = if (bitIdx < bits.size) bits[bitIdx++] == 1 else false
                    }
                }
            }
            upward = !upward
            col -= 2
        }
    }

    private fun applyMask0(m: Array<BooleanArray>, r: Array<BooleanArray>) {
        for (y in 0 until SIZE) {
            for (x in 0 until SIZE) {
                if (!r[y][x] && (y + x) % 2 == 0) {
                    m[y][x] = !m[y][x]
                }
            }
        }
    }

    private fun writeFormatInfo(m: Array<BooleanArray>, eccLevelLMask0: Int) {
        val coords1 = listOf(
            0 to 8, 1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8, 7 to 8, 8 to 8,
            8 to 7, 8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0
        )
        val coords2 = listOf(
            8 to (SIZE - 1), 8 to (SIZE - 2), 8 to (SIZE - 3), 8 to (SIZE - 4),
            8 to (SIZE - 5), 8 to (SIZE - 6), 8 to (SIZE - 7), 8 to (SIZE - 8),
            (SIZE - 7) to 8, (SIZE - 6) to 8, (SIZE - 5) to 8, (SIZE - 4) to 8,
            (SIZE - 3) to 8, (SIZE - 2) to 8, (SIZE - 1) to 8
        )
        for (i in 0 until 15) {
            val bit = ((eccLevelLMask0 ushr (14 - i)) and 1) == 1
            val (r1, c1) = coords1[i]
            val (r2, c2) = coords2[i]
            m[r1][c1] = bit
            m[r2][c2] = bit
        }
    }

    private fun computeReedSolomon(data: IntArray, eccCount: Int): IntArray {
        val gfExp = IntArray(512)
        val gfLog = IntArray(256)
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) gfExp[i] = gfExp[i - 255]

        fun gfMul(a: Int, b: Int): Int =
            if (a == 0 || b == 0) 0 else gfExp[gfLog[a] + gfLog[b]]

        var gen = intArrayOf(1)
        for (i in 0 until eccCount) {
            val next = IntArray(gen.size + 1)
            val root = gfExp[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
        }

        val res = IntArray(eccCount)
        for (b in data) {
            val factor = b xor res[0]
            System.arraycopy(res, 1, res, 0, eccCount - 1)
            res[eccCount - 1] = 0
            for (j in 0 until eccCount) {
                res[j] = res[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return res
    }
}
