package com.quotexaipro.scanner

data class Candle(
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double
)

enum class Direction { CALL, PUT, WAIT }

data class Analysis(
    val direction: Direction,
    val score: Int,
    val explanation: String
)

/**
 * Conservative educational heuristic. It is NOT a prediction guarantee.
 * Feed it only verified candles for the exact instrument being traded.
 */
object CandleAnalyzer {
    fun analyze(candles: List<Candle>): Analysis {
        if (candles.size < 30) {
            return Analysis(Direction.WAIT, 0, "Need at least 30 verified candles.")
        }
        if (candles.any {
            !it.open.isFinite() || !it.high.isFinite() ||
            !it.low.isFinite() || !it.close.isFinite() ||
            it.high < maxOf(it.open, it.close) ||
            it.low > minOf(it.open, it.close) ||
            it.high < it.low
        }) {
            return Analysis(Direction.WAIT, 0, "Invalid candle data. No signal.")
        }

        val closes = candles.map { it.close }
        val last = candles.last()
        val ema9 = ema(closes.takeLast(30), 9)
        val ema21 = ema(closes.takeLast(30), 21)
        val rsi = rsi(closes.takeLast(15), 14)
        val body = kotlin.math.abs(last.close - last.open)
        val range = (last.high - last.low).coerceAtLeast(1e-12)
        val bodyRatio = body / range

        var bull = 0
        var bear = 0
        if (ema9 > ema21) bull++
        if (ema9 < ema21) bear++
        if (rsi >= 55.0) bull++
        if (rsi <= 45.0) bear++
        if (last.close > last.open && bodyRatio >= 0.55) bull++
        if (last.close < last.open && bodyRatio >= 0.55) bear++
        if (last.close > ema9) bull++
        if (last.close < ema9) bear++

        return when {
            bull >= 4 && bull > bear ->
                Analysis(Direction.CALL, bull * 20, "Bullish trend and momentum agree. Still uncertain.")
            bear >= 4 && bear > bull ->
                Analysis(Direction.PUT, bear * 20, "Bearish trend and momentum agree. Still uncertain.")
            else ->
                Analysis(Direction.WAIT, maxOf(bull, bear) * 20, "Indicators do not agree strongly. Wait.")
        }
    }

    private fun ema(values: List<Double>, period: Int): Double {
        val k = 2.0 / (period + 1.0)
        var result = values.first()
        for (v in values.drop(1)) result = v * k + result * (1.0 - k)
        return result
    }

    private fun rsi(values: List<Double>, period: Int): Double {
        var gains = 0.0
        var losses = 0.0
        for (i in 1..period) {
            val delta = values[i] - values[i - 1]
            if (delta >= 0) gains += delta else losses -= delta
        }
        if (losses == 0.0) return 100.0
        val rs = (gains / period) / (losses / period)
        return 100.0 - (100.0 / (1.0 + rs))
    }
}
