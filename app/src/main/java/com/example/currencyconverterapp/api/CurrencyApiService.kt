package com.example.currencyconverterapp.api

import com.example.currencyconverterapp.model.CurrencyResponse
import com.example.currencyconverterapp.model.HistoricalRatesResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface CurrencyApiService {

    @GET("v1/latest")
    suspend fun getRates(
        @Query("from") from: String,
        @Query("to") to: String
    ): Response<CurrencyResponse>

    @GET("v1/{dateRange}")
    suspend fun getHistoricalRates(
        @Path("dateRange", encoded = true) dateRange: String,
        @Query("from") from: String,
        @Query("to") to: String
    ): Response<HistoricalRatesResponse>
}