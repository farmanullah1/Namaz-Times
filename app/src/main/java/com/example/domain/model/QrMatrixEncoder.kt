package com.example.domain.model

/**
 * Pure-Kotlin ISO-18004 QR Code Byte-mode encoder (ECC Level L, Versions 1..24)
 * enabling offline Mosque JSON QR sharing without third-party QR dependencies.
 */
data class QrMatrix(
    val version: Int,
    val size: Int,
    val modules: BooleanArray
) {
    fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

object QrMatrixEncoder {

    private data class VersionSpec(
        val version: Int,
        val totalCodewords: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1Data: Int,
        val g2Blocks: Int,
        val g2Data: Int
    ) {
        val dataCapacityBytes: Int get() = g1Blocks * g1Data + g2Blocks * g2Data
        val maxBytePayload: Int
            get() {
                val countBits = if (version <= 9) 8 else 16
                return ((dataCapacityBytes * 8 - 4 - countBits) / 8).coerceAtLeast(0)
            }
    }

    // Standard ISO-18004 ECC-L tables covering payloads up to 1,171 UTF-8 bytes
    private val versions = listOf(
        VersionSpec(1, 26, 7, 1, 19, 0, 0),
        VersionSpec(2, 44, 10, 1, 34, 0, 0),
        VersionSpec(3, 70, 15, 1, 55, 0, 0),
        VersionSpec(4, 100, 20, 1, 80, 0, 0),
        VersionSpec(5, 134, 26, 1, 108, 0, 0),
        VersionSpec(6, 172, 18, 2, 68, 0, 0),
        VersionSpec(7, 196, 20, 2, 78, 0, 0),
        VersionSpec(8, 242, 24, 2, 97, 0, 0),
        VersionSpec(9, 292, 30, 2, 116, 0, 0),
        VersionSpec(10, 346, 18, 2, 68, 2, 69),
        VersionSpec(11, 404, 20, 4, 81, 0, 0),
        VersionSpec(12, 466, 24, 2, 92, 2, 93),
        VersionSpec(13, 532, 26, 4, 107, 0, 0),
        VersionSpec(14, 581, 30, 3, 115, 1, 116),
        VersionSpec(15, 655, 22, 5, 87, 1, 88),
        VersionSpec(16, 733, 24, 5, 98, 1, 99),
        VersionSpec(18, 901, 30, 5, 120, 1, 121),
        VersionSpec(20, 1085, 28, 3, 107, 5, 108),
        VersionSpec(24, 1471, 30, 6, 117, 4, 118)
    )

    fun maxSupportedBytes(): Int = versions.last().maxBytePayload

    fun encodeUtf8(text: String): QrMatrix? {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = versions.firstOrNull { bytes.size <= it.maxBytePayload } ?: return null
        val size = 17 + 4 * spec.version
        val dataCodewords = buildDataCodewords(bytes, spec)
        val allCodewords = interleaveWithEcc(dataCodewords, spec)

        val grid = BooleanArray(size * size)
        val isFunction = BooleanArray(size * size)
        drawFunctionPatterns(spec.version, size, grid, isFunction)
        drawCodewords(allCodewords, size, grid, isFunction)

        // Evaluate all 8 masks and apply the lowest penalty one
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        for (mask in 0..7) {
            val testGrid = grid.copyOf()
            applyMask(mask, size, testGrid, isFunction)
            drawFormatBits(mask, size, testGrid)
            val p = penaltyScore(size, testGrid)
            if (p < bestPenalty) {
                bestPenalty = p
                bestMask = mask
            }
        }
        applyMask(bestMask, size, grid, isFunction)
        drawFormatBits(bestMask, size, grid)
        return QrMatrix(version = spec.version, size = size, modules = grid)
    }

    private fun buildDataCodewords(payload: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Int>(spec.dataCapacityBytes * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add((value ushr i) and 1)
        }
        appendBits(0b0100, 4) // Byte mode
        appendBits(payload.size, if (spec.version <= 9) 8 else 16)
        payload.forEach { b -> appendBits(b.toInt() and 0xFF, 8) }

        val capBits = spec.dataCapacityBytes * 8
        val termLen = minOf(4, capBits - bits.size)
        repeat(termLen) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val out = IntArray(spec.dataCapacityBytes)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < out.size) {
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[i + b]
            out[byteIdx++] = v
            i += 8
        }
        var pad = 0xEC
        while (byteIdx < out.size) {
            out[byteIdx++] = pad
            pad = if (pad == 0xEC) 0x11 else 0xEC
        }
        return out
    }

    private fun interleaveWithEcc(data: IntArray, spec: VersionSpec): IntArray {
        val totalBlocks = spec.g1Blocks + spec.g2Blocks
        val dataBlocks = Array(totalBlocks) { IntArray(0) }
        val eccBlocks = Array(totalBlocks) { IntArray(0) }
        val divisor = rsDivisor(spec.ecPerBlock)
        var offset = 0
        for (b in 0 until totalBlocks) {
            val len = if (b < spec.g1Blocks) spec.g1Data else spec.g2Data
            val block = data.copyOfRange(offset, offset + len)
            dataBlocks[b] = block
            eccBlocks[b] = rsRemainder(block, divisor, spec.ecPerBlock)
            offset += len
        }
        val result = IntArray(spec.totalCodewords)
        var outIdx = 0
        val maxDataLen = maxOf(spec.g1Data, spec.g2Data)
        for (col in 0 until maxDataLen) {
            for (b in 0 until totalBlocks) {
                if (col < dataBlocks[b].size) result[outIdx++] = dataBlocks[b][col]
            }
        }
        for (col in 0 until spec.ecPerBlock) {
            for (b in 0 until totalBlocks) {
                result[outIdx++] = eccBlocks[b][col]
            }
        }
        return result
    }

    private fun drawFunctionPatterns(version: Int, size: Int, grid: BooleanArray, fn: BooleanArray) {
        fun setFn(x: Int, y: Int, black: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                grid[y * size + x] = black
                fn[y * size + x] = true
            }
        }
        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    val x = cx + dx
                    val y = cy + dy
                    if (x in 0 until size && y in 0 until size) {
                        setFn(x, y, dist != 2 && dist != 4)
                    }
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        for (i in 0 until size) {
            if (!fn[6 * size + i]) setFn(i, 6, i % 2 == 0)
            if (!fn[i * size + 6]) setFn(6, i, i % 2 == 0)
        }

        val alignCoords = alignmentPositions(version, size)
        for (ay in alignCoords) {
            for (ax in alignCoords) {
                val overlapsFinder =
                    (ax <= 8 && ay <= 8) || (ax >= size - 9 && ay <= 8) || (ax <= 8 && ay >= size - 9)
                if (!overlapsFinder) {
                    for (dy in -2..2) {
                        for (dx in -2..2) {
                            val d = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                            setFn(ax + dx, ay + dy, d != 1)
                        }
                    }
                }
            }
        }

        // Format placeholders + dark module
        for (i in 0..8) {
            if (i != 6) {
                setFn(8, i, false)
                setFn(i, 8, false)
            }
        }
        for (i in 0 until 8) setFn(size - 1 - i, 8, false)
        for (i in 0 until 7) setFn(8, size - 1 - i, false)
        setFn(8, size - 8, true)

        if (version >= 7) {
            var rem = version
            repeat(12) { rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25) }
            val bits = (version shl 12) or rem
            for (i in 0 until 18) {
                val black = ((bits ushr i) and 1) != 0
                val a = size - 11 + i % 3
                val b = i / 3
                setFn(a, b, black)
                setFn(b, a, black)
            }
        }
    }

    private fun alignmentPositions(version: Int, size: Int): IntArray {
        if (version == 1) return IntArray(0)
        val numAlign = version / 7 + 2
        val step = if (version == 32) 26 else (version * 4 + numAlign * 2 + 1) / (numAlign * 2 - 2) * 2
        val coords = IntArray(numAlign)
        coords[0] = 6
        var pos = size - 7
        for (i in numAlign - 1 downTo 1) {
            coords[i] = pos
            pos -= step
        }
        return coords
    }

    private fun drawCodewords(codewords: IntArray, size: Int, grid: BooleanArray, fn: BooleanArray) {
        var bitIndex = 0
        val totalBits = codewords.size * 8
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                val upward = ((right + 1) and 2) == 0
                val y = if (upward) size - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    if (!fn[y * size + x] && bitIndex < totalBits) {
                        val cw = codewords[bitIndex ushr 3]
                        val bit = ((cw ushr (7 - (bitIndex and 7))) and 1) != 0
                        grid[y * size + x] = bit
                        bitIndex++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(mask: Int, size: Int, grid: BooleanArray, fn: BooleanArray) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (fn[y * size + x]) continue
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (x / 3 + y / 2) % 2 == 0
                    5 -> (x * y) % 2 + (x * y) % 3 == 0
                    6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                    else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                }
                if (invert) grid[y * size + x] = !grid[y * size + x]
            }
        }
    }

    private fun drawFormatBits(mask: Int, size: Int, grid: BooleanArray) {
        val data = (0b01 shl 3) or mask // ECC Level L = 01
        var rem = data
        repeat(10) { rem = (rem shl 1) xor ((rem ushr 9) * 0x537) }
        val bits = ((data shl 10) or rem) xor 0x5412
        for (i in 0..5) grid[8 * size + i] = ((bits ushr i) and 1) != 0
        grid[8 * size + 7] = ((bits ushr 6) and 1) != 0
        grid[8 * size + 8] = ((bits ushr 7) and 1) != 0
        grid[7 * size + 8] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) grid[(14 - i) * size + 8] = ((bits ushr i) and 1) != 0
        for (i in 0..7) grid[(size - 1 - i) * size + 8] = ((bits ushr i) and 1) != 0
        for (i in 8..14) grid[8 * size + (size - 15 + i)] = ((bits ushr i) and 1) != 0
    }

    private fun penaltyScore(size: Int, grid: BooleanArray): Int {
        var score = 0
        for (y in 0 until size) {
            var runLen = 1
            var prev = grid[y * size]
            for (x in 1 until size) {
                val cur = grid[y * size + x]
                if (cur == prev) runLen++ else {
                    if (runLen >= 5) score += 3 + (runLen - 5)
                    prev = cur
                    runLen = 1
                }
            }
            if (runLen >= 5) score += 3 + (runLen - 5)
        }
        for (x in 0 until size) {
            var runLen = 1
            var prev = grid[x]
            for (y in 1 until size) {
                val cur = grid[y * size + x]
                if (cur == prev) runLen++ else {
                    if (runLen >= 5) score += 3 + (runLen - 5)
                    prev = cur
                    runLen = 1
                }
            }
            if (runLen >= 5) score += 3 + (runLen - 5)
        }
        return score
    }

    private fun rsDivisor(degree: Int): IntArray {
        val result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                result[j] = gfMul(result[j], root)
                if (j + 1 < degree) result[j] = result[j] xor result[j + 1]
            }
            root = gfMul(root, 0x02)
        }
        return result
    }

    private fun rsRemainder(data: IntArray, divisor: IntArray, degree: Int): IntArray {
        val result = IntArray(degree)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, degree - 1)
            result[degree - 1] = 0
            for (i in 0 until degree) result[i] = result[i] xor gfMul(divisor[i], factor)
        }
        return result
    }

    private fun gfMul(a: Int, b: Int): Int {
        var x = a
        var y = b
        var r = 0
        for (i in 7 downTo 0) {
            r = (r shl 1) xor ((r ushr 7) * 0x11D)
            if (((y ushr i) and 1) != 0) r = r xor x
        }
        return r
    }
}
