package com.example.currencyconverterapp.repository

import com.example.currencyconverterapp.api.RetrofitInstance
import com.example.currencyconverterapp.model.CurrencyResponse
import com.example.currencyconverterapp.model.HistoricalRatesResponse
import retrofit2.Response

class CurrencyRepository {

    suspend fun getRates(from: String, to: String): Response<CurrencyResponse> {
        return RetrofitInstance.api.getRates(from, to)
    }

    suspend fun getHistoricalRates(dateRange: String, from: String, to: String): Response<HistoricalRatesResponse> {
        return RetrofitInstance.api.getHistoricalRates(dateRange, from, to)
    }
}