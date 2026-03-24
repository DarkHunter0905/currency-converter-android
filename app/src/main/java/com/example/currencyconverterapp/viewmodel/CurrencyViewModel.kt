package com.example.currencyconverterapp.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.currencyconverterapp.model.CurrencyResponse
import com.example.currencyconverterapp.model.HistoricalRatesResponse
import com.example.currencyconverterapp.repository.CurrencyRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CurrencyViewModel : ViewModel() {

    private val repository = CurrencyRepository()

    val conversionResult = MutableLiveData<String>()
    val errorMessage = MutableLiveData<String>()
    val loading = MutableLiveData<Boolean>()
    val chartData = MutableLiveData<List<Pair<String, Float>>>()

    private fun getCurrencySymbol(code: String): String {
        return when (code) {
            "USD" -> "$"
            "INR" -> "₹"
            "EUR" -> "€"
            "GBP" -> "£"
            "JPY" -> "¥"
            "AUD" -> "A$"
            "CAD" -> "C$"
            else -> code
        }
    }

    fun convertCurrency(amount: Double, from: String, to: String) {
        viewModelScope.launch {
            loading.value = true
            try {
                val response = repository.getRates(from, to)

                if (response.isSuccessful && response.body() != null) {
                    val body: CurrencyResponse = response.body()!!
                    val rate = body.rates[to]

                    if (rate != null) {
                        val convertedAmount = amount * rate
                        val apiDate = body.date
                        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

                        val fromSymbol = getCurrencySymbol(from)
                        val toSymbol = getCurrencySymbol(to)

                        val dateMessage = if (apiDate == todayDate) {
                            "Updated on: $apiDate"
                        } else {
                            "Latest available published rate used: $apiDate"
                        }

                        conversionResult.value =
                            """
                            %.2f $fromSymbol ($from) = %.2f $toSymbol ($to)

                            Rate: 1 $fromSymbol = %.4f $toSymbol
                            $dateMessage
                            """.trimIndent().format(amount, convertedAmount, rate)

                        loadHistoricalChart(from, to)
                    } else {
                        errorMessage.value = "Rate not found"
                        chartData.value = emptyList()
                    }
                } else {
                    errorMessage.value = "Failed to fetch latest exchange rate"
                    chartData.value = emptyList()
                }

            } catch (e: Exception) {
                errorMessage.value = "Error: ${e.message}"
                chartData.value = emptyList()
            } finally {
                loading.value = false
            }
        }
    }

    private suspend fun loadHistoricalChart(from: String, to: String) {
        try {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val endDate = Calendar.getInstance()
            val startDate = Calendar.getInstance()
            startDate.add(Calendar.DAY_OF_YEAR, -6)

            val dateRange = "${formatter.format(startDate.time)}..${formatter.format(endDate.time)}"

            val response = repository.getHistoricalRates(dateRange, from, to)

            if (response.isSuccessful && response.body() != null) {
                val body: HistoricalRatesResponse = response.body()!!
                val sortedRates = body.rates.toSortedMap()

                val points = sortedRates.mapNotNull { (date, rateMap) ->
                    val value = rateMap[to]
                    if (value != null) {
                        Pair(date.substring(5), value.toFloat())
                    } else {
                        null
                    }
                }

                if (points.isNotEmpty()) {
                    chartData.value = points
                } else {
                    errorMessage.value = "No historical chart data found"
                    chartData.value = emptyList()
                }
            } else {
                errorMessage.value = "Failed to fetch chart data"
                chartData.value = emptyList()
            }
        } catch (e: Exception) {
            errorMessage.value = "Chart error: ${e.message}"
            chartData.value = emptyList()
        }
    }
}