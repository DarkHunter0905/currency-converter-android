package com.example.currencyconverterapp.model

data class HistoricalRatesResponse(
    val amount: Double? = null,
    val base: String,
    val rates: Map<String, Map<String, Double>>
)