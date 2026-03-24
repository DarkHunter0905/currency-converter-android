package com.example.currencyconverterapp

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.currencyconverterapp.viewmodel.CurrencyViewModel
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet

class MainActivity : AppCompatActivity() {

    private val viewModel: CurrencyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etAmount = findViewById<EditText>(R.id.etAmount)
        val spinnerFrom = findViewById<Spinner>(R.id.spinnerFrom)
        val spinnerTo = findViewById<Spinner>(R.id.spinnerTo)
        val btnSwap = findViewById<Button>(R.id.btnSwap)
        val btnConvert = findViewById<Button>(R.id.btnConvert)
        val btnClear = findViewById<Button>(R.id.btnClear)
        val btnTheme = findViewById<Button>(R.id.btnTheme)
        val switchGraph = findViewById<Switch>(R.id.switchGraph)
        val tvResult = findViewById<TextView>(R.id.tvResult)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val lineChart = findViewById<LineChart>(R.id.lineChart)

        val prefs = getSharedPreferences("currency_app_prefs", Context.MODE_PRIVATE)

        val currencyList = arrayOf("USD", "INR", "EUR", "GBP", "JPY", "AUD", "CAD")

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, currencyList)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        spinnerFrom.adapter = adapter
        spinnerTo.adapter = adapter

        spinnerFrom.setSelection(0)
        spinnerTo.setSelection(1)

        val savedResult = prefs.getString("last_result", null)
        if (savedResult != null) {
            tvResult.text = savedResult
        }

        lineChart.visibility = View.GONE
        switchGraph.text = "📊 Show Graph"

        fun updateThemeButtonText() {
            val currentMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            if (currentMode == Configuration.UI_MODE_NIGHT_YES) {
                btnTheme.text = "☀ Light Mode"
            } else {
                btnTheme.text = "🌙 Dark Mode"
            }
        }

        updateThemeButtonText()

        btnTheme.setOnClickListener {
            val currentMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK

            if (currentMode == Configuration.UI_MODE_NIGHT_YES) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            }

            recreate()
        }

        switchGraph.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                switchGraph.text = "📉 Hide Graph"
                lineChart.visibility = View.VISIBLE
            } else {
                switchGraph.text = "📊 Show Graph"
                lineChart.visibility = View.GONE
            }
        }

        btnSwap.setOnClickListener {
            val fromPosition = spinnerFrom.selectedItemPosition
            val toPosition = spinnerTo.selectedItemPosition
            spinnerFrom.setSelection(toPosition)
            spinnerTo.setSelection(fromPosition)
        }

        btnConvert.setOnClickListener {
            val amountText = etAmount.text.toString().trim()
            val fromCurrency = spinnerFrom.selectedItem.toString()
            val toCurrency = spinnerTo.selectedItem.toString()

            if (amountText.isEmpty()) {
                etAmount.error = "Please enter amount"
                return@setOnClickListener
            }

            val amount = amountText.toDoubleOrNull()

            if (amount == null) {
                Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (fromCurrency == toCurrency) {
                val sameResult = "$amount $fromCurrency = $amount $toCurrency"
                tvResult.text = sameResult
                prefs.edit().putString("last_result", sameResult).apply()

                if (switchGraph.isChecked) {
                    lineChart.clear()
                    lineChart.setNoDataText("Graph not needed for same currency")
                    lineChart.invalidate()
                }

                return@setOnClickListener
            }

            viewModel.convertCurrency(amount, fromCurrency, toCurrency)
        }

        btnClear.setOnClickListener {
            etAmount.text.clear()
            tvResult.text = "Converted amount will appear here"
            etAmount.error = null
            spinnerFrom.setSelection(0)
            spinnerTo.setSelection(1)
            prefs.edit().remove("last_result").apply()

            switchGraph.isChecked = false
            switchGraph.text = "📊 Show Graph"
            lineChart.clear()
            lineChart.setNoDataText("No historical data available")
            lineChart.visibility = View.GONE
            lineChart.invalidate()
        }

        viewModel.conversionResult.observe(this) { result ->
            tvResult.text = result
            prefs.edit().putString("last_result", result).apply()
        }

        viewModel.errorMessage.observe(this) { error ->
            Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
        }

        viewModel.loading.observe(this) { isLoading ->
            progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        viewModel.chartData.observe(this) { points ->
            if (switchGraph.isChecked) {
                if (points.isNotEmpty()) {
                    val entries = points.mapIndexed { index, pair ->
                        Entry(index.toFloat(), pair.second)
                    }

                    val dataSet = LineDataSet(entries, "7-Day Trend")
                    dataSet.valueTextSize = 10f
                    dataSet.lineWidth = 2f
                    dataSet.setDrawCircles(true)
                    dataSet.setDrawValues(true)

                    val lineData = LineData(dataSet)
                    lineChart.data = lineData
                    lineChart.setNoDataText("")
                    lineChart.description.isEnabled = false
                    lineChart.axisRight.isEnabled = false
                    lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
                    lineChart.xAxis.granularity = 1f
                    lineChart.animateX(800)
                    lineChart.notifyDataSetChanged()
                    lineChart.invalidate()
                    lineChart.visibility = View.VISIBLE
                } else {
                    lineChart.clear()
                    lineChart.setNoDataText("No historical data available")
                    lineChart.invalidate()
                    lineChart.visibility = View.VISIBLE
                }
            } else {
                lineChart.visibility = View.GONE
            }
        }
    }
}