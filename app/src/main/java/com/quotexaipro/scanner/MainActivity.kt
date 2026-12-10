
package com.quotexaipro.scanner

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var apiKey: EditText
    private lateinit var symbolPicker: Spinner
    private lateinit var status: TextView
    private lateinit var details: TextView
    private lateinit var loadSymbols: Button
    private lateinit var scan: Button

    // Local sample list. Actual availability must be checked with the data provider.
    private val symbols = mutableListOf(
        "EURUSD_otc",
        "GBPUSD_otc",
        "USDJPY_otc",
        "AUDUSD_otc",
        "USDCAD_otc",
        "EURGBP_otc",
        "USDCHF_otc",
        "NZDUSD_otc",
        "EURJPY_otc",
        "GBPJPY_otc",
        "AUDJPY_otc",
        "EURCHF_otc",
        "GBPCHF_otc",
        "CADJPY_otc",
        "CHFJPY_otc"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(26, 30, 26, 24)
            setBackgroundColor(Color.rgb(12, 18, 28))
        }

        fun label(s: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = s
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 7, 0, 7)
            }

        fun field(hintText: String, secret: Boolean = false) =
            EditText(this).apply {
                hint = hintText
                setSingleLine(true)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.LTGRAY)
                setPadding(14, 10, 14, 10)
                setBackgroundColor(Color.rgb(32, 44, 61))
                if (secret) inputType = 129
            }

        page.addView(label("QUOTEX AI PRO", 25f, Color.WHITE, true))
        page.addView(label(
            "OTC NEXT-CANDLE ANALYZER • 1 MIN",
            12f, Color.rgb(90, 220, 150), true
        ))
        page.addView(label(
            "Read-only analysis. No broker login or auto-trading.",
            12f, Color.LTGRAY
        ))

        page.addView(label("OTCharts API key", 14f, Color.WHITE, true))
        apiKey = field("Enter OTCharts API key (not Quotex password)", true)
        page.addView(apiKey)

        loadSymbols = Button(this).apply {
            text = "SHOW OTC PAIR LIST"
            setOnClickListener {
                details.text =
                    "Showing ${symbols.size} sample OTC pair names. " +
                    "Actual availability depends on your data provider."
                symbolPicker.setSelection(0)
            }
        }
        page.addView(loadSymbols)

        page.addView(label("Choose OTC pair", 14f, Color.WHITE, true))

        symbolPicker = Spinner(this)
        symbolPicker.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            symbols
        )
        page.addView(symbolPicker)

        page.addView(label(
            "These are sample pair names, not confirmation that they are currently available.",
            11f, Color.LTGRAY
        ))

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            setBackgroundColor(Color.rgb(27, 38, 54))
        }

        card.addView(label(
            "NEXT 1-MINUTE CANDLE",
            12f, Color.LTGRAY, true
        ))

        status = label(
            "WAIT",
            32f,
            Color.rgb(255, 205, 90),
            true
        )

        details = label(
            "Pair list ready. Enter a valid data-provider API key to scan.",
            14f,
            Color.WHITE
        )

        card.addView(status)
        card.addView(details)
        page.addView(card)

        scan = Button(this).apply {
            text = "FETCH OTC CANDLES & ANALYZE"
            setOnClickListener { fetchAndAnalyze() }
        }
        page.addView(scan)

        page.addView(label(
            "Signals are uncertain and are not guaranteed. " +
            "The score is indicator confluence, not win probability. " +
            "Never enter your Quotex password here.",
            12f, Color.rgb(205, 212, 222)
        ))

        page.addView(label(
            "This app needs a working OTCharts API key and verified candle data " +
            "to analyze a selected pair. The local pair list does not provide live prices.",
            11f, Color.LTGRAY
        ))

        setContentView(ScrollView(this).apply {
            addView(page)
        })
    }

    private fun apiRequest(path: String): JSONObject {
        val key = apiKey.text.toString().trim()

        if (key.isBlank()) {
            throw IllegalStateException("Enter your OTCharts API key.")
        }

        val conn = (URL("https://otcharts.com$path")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Accept", "application/json")
        }

        val code = conn.responseCode
        val stream =
            if (code in 200..299) conn.inputStream
            else conn.errorStream

        val body = stream.bufferedReader().use { it.readText() }
        conn.disconnect()

        if (code !in 200..299) {
            throw IllegalStateException(
                "Provider returned HTTP $code: ${body.take(220)}"
            )
        }

        return JSONObject(body)
    }

    private fun fetchAndAnalyze() {
        if (apiKey.text.toString().trim().isBlank()) {
            Toast.makeText(
                this,
                "Enter your OTCharts API key to scan.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val pair = symbolPicker.selectedItem?.toString() ?: ""

        if (!pair.endsWith("_otc")) {
            Toast.makeText(
                this,
                "Choose an OTC pair.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        scan.isEnabled = false
        status.text = "LOADING..."
        status.setTextColor(Color.LTGRAY)
        details.text = "Requesting one-minute candles for $pair..."

        thread {
            try {
                val encoded = URLEncoder.encode(pair, "UTF-8")
                val json = apiRequest(
                    "/v1/candles?venue=quotex&symbol=$encoded&tf=60&limit=60"
                )

                val array = json.optJSONArray("candles")
                    ?: throw IllegalStateException(
                        "No candles in provider response."
                    )

                val candles = mutableListOf<Candle>()
                val times = mutableListOf<Long>()

                for (i in 0 until array.length()) {
                    val c = array.getJSONObject(i)

                    candles.add(
                        Candle(
                            c.getDouble("open"),
                            c.getDouble("high"),
                            c.getDouble("low"),
                            c.getDouble("close")
                        )
                    )

                    times.add(c.getLong("time"))
                }

                val missing = json.optJSONObject("gaps")
                    ?.optInt("missingBars", 0) ?: 0

                if (missing > 0) {
                    throw IllegalStateException(
                        "Feed has missing candles. No signal issued."
                    )
                }

                if (times.size >= 2 &&
                    times.zipWithNext().any { (a, b) -> b - a != 60L }
                ) {
                    throw IllegalStateException(
                        "Candle timestamps are not continuous. No signal issued."
                    )
                }

                val result = CandleAnalyzer.analyze(candles)

                runOnUiThread {
                    status.text = when (result.direction) {
                        Direction.CALL -> "CALL ↑"
                        Direction.PUT -> "PUT ↓"
                        Direction.WAIT -> "WAIT"
                    }

                    status.setTextColor(
                        when (result.direction) {
                            Direction.CALL -> Color.rgb(80, 225, 145)
                            Direction.PUT -> Color.rgb(255, 105, 105)
                            Direction.WAIT -> Color.rgb(255, 205, 90)
                        }
                    )

                    details.text =
                        "$pair • Bars: ${candles.size} • " +
                        "Indicator score: ${result.score}/100\n" +
                        "${result.explanation}\n" +
                        "This is NOT a win probability."

                    scan.isEnabled = true
                }

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "WAIT"
                    status.setTextColor(Color.rgb(255, 205, 90))
                    details.text =
                        "No signal: ${e.message ?: "Data request failed"}"
                    scan.isEnabled = true
                }
            }
        }
    }
}
