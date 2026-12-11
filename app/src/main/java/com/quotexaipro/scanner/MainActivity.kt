package com.quotexaipro.scanner

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.widget.*

class MainActivity : Activity() {

    private lateinit var symbolPicker: Spinner
    private lateinit var status: TextView
    private lateinit var details: TextView

    private val symbols = listOf(
        "EURUSD_otc", "GBPUSD_otc", "USDJPY_otc",
        "AUDUSD_otc", "USDCAD_otc", "EURGBP_otc",
        "USDCHF_otc", "NZDUSD_otc", "EURJPY_otc",
        "GBPJPY_otc", "AUDJPY_otc", "EURCHF_otc",
        "GBPCHF_otc", "CADJPY_otc", "CHFJPY_otc",
        "EURAUD_otc", "GBPAUD_otc", "AUDCAD_otc",
        "NZDJPY_otc", "GBPCAD_otc"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(26, 30, 26, 24)
            setBackgroundColor(Color.rgb(12, 18, 28))
        }

        fun label(
            value: String,
            size: Float,
            color: Int,
            bold: Boolean = false
        ) = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 9, 0, 9)
        }

        page.addView(label("QUOTEX AI PRO", 26f, Color.WHITE, true))
        page.addView(label("OTC PAIR SELECTOR", 14f, Color.GREEN, true))
        page.addView(label("API KEY NOT REQUIRED", 13f, Color.LTGRAY))
        page.addView(label("SELECT OTC PAIR", 15f, Color.WHITE, true))

        symbolPicker = Spinner(this)
        symbolPicker.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            symbols
        )
        page.addView(symbolPicker)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(Color.rgb(27, 38, 54))
        }

        card.addView(label("NEXT CANDLE SIGNAL", 14f, Color.LTGRAY, true))

        status = label("WAIT", 34f, Color.YELLOW, true)
        details = label("NO VERIFIED MARKET DATA", 15f, Color.WHITE)

        card.addView(status)
        card.addView(details)
        page.addView(card)

        page.addView(Button(this).apply {
            text = "CHECK SELECTED PAIR"
            setOnClickListener { showWait() }
        })

        symbolPicker.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    showWait()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    showWait()
                }
            }

        page.addView(label(
            "IMPORTANT: Pair names are a sample list. " +
            "They do not confirm current Quotex availability. " +
            "Without verified candle data, genuine CALL or PUT " +
            "signals cannot be produced.",
            12f,
            Color.LTGRAY
        ))

        setContentView(ScrollView(this).apply {
            addView(page)
        })
    }

    private fun showWait() {
        val pair = if (::symbolPicker.isInitialized) {
            symbolPicker.selectedItem?.toString() ?: "No pair selected"
        } else {
            "No pair selected"
        }

        status.text = "WAIT"
        status.setTextColor(Color.YELLOW)
        details.text =
            "$pair\n\nNO VERIFIED MARKET DATA\n" +
            "Real candle data is required for analysis."
    }
}
