package com.xpnz.expensetracker.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class PbListResponse<T>(
    val page: Int,
    @SerializedName("perPage") val perPage: Int,
    @SerializedName("totalItems") val totalItems: Int,
    val items: List<T>,
)

data class PbExpenseRecord(
    val id: String,
    @SerializedName("row_number") val rowNumber: Int,
    val date: String,
    @SerializedName("doc_number") val docNumber: String,
    val vendor: String,
    val tag: String,
    @SerializedName("zero_vat") val zeroVat: Double,
    val vat: Double,
    @SerializedName("with_vat") val withVat: Double,
    val attachment: String? = null,
)

data class PbExpenseBody(
    @SerializedName("row_number") val rowNumber: Int,
    val date: String,
    @SerializedName("doc_number") val docNumber: String,
    val vendor: String,
    val tag: String,
    @SerializedName("zero_vat") val zeroVat: Double,
    val vat: Double,
    @SerializedName("with_vat") val withVat: Double,
)

data class PbTagRecord(
    val id: String,
    val name: String,
)

data class PbTagBody(val name: String)

data class AuthRequest(val identity: String, val password: String)

data class AuthResponse(
    val token: String,
    val record: AuthRecord,
)

data class AuthRecord(val id: String, val email: String)

interface PocketBaseApi {
    @POST("/api/collections/users/auth-with-password")
    suspend fun login(@Body body: AuthRequest): AuthResponse

    @GET("/api/collections/expenses/records")
    suspend fun listExpenses(
        @Header("Authorization") token: String,
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 500,
        @Query("sort") sort: String = "-date",
    ): PbListResponse<PbExpenseRecord>

    @POST("/api/collections/expenses/records")
    suspend fun createExpense(
        @Header("Authorization") token: String,
        @Body body: PbExpenseBody,
    ): PbExpenseRecord

    @PATCH("/api/collections/expenses/records/{id}")
    suspend fun updateExpense(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body body: PbExpenseBody,
    ): PbExpenseRecord

    @DELETE("/api/collections/expenses/records/{id}")
    suspend fun deleteExpense(
        @Header("Authorization") token: String,
        @Path("id") id: String,
    ): Response<Unit>

    @GET("/api/collections/saved_tags/records")
    suspend fun listTags(
        @Header("Authorization") token: String,
        @Query("perPage") perPage: Int = 200,
    ): PbListResponse<PbTagRecord>

    @POST("/api/collections/saved_tags/records")
    suspend fun createTag(
        @Header("Authorization") token: String,
        @Body body: PbTagBody,
    ): PbTagRecord
}
