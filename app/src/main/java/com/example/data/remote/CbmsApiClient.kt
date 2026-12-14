package com.example.data.remote

import com.example.data.local.BillEntity
import com.example.data.local.OrganizationEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CbmsSubmissionResult(
  val success: Boolean,
  val httpCode: Int?,
  val message: String
)

class CbmsApiClient {
  private val client = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .writeTimeout(15, TimeUnit.SECONDS)
    .build()

  suspend fun submitBill(
    org: OrganizationEntity,
    bill: BillEntity,
    isCancellationReturn: Boolean
  ): CbmsSubmissionResult = withContext(Dispatchers.IO) {
    if (org.cbmsUsername.isBlank() || org.cbmsPassword.isBlank()) {
      return@withContext CbmsSubmissionResult(
        success = false,
        httpCode = null,
        message = "Missing IRD CBMS username or password in Settings -> IRD CBMS."
      )
    }

    val baseUrl = org.cbmsServerUrl.trim().trimEnd('/')
    val endpoint = if (isCancellationReturn) "$baseUrl/api/billreturn" else "$baseUrl/api/bill"

    val payload = JSONObject().apply {
      put("username", org.cbmsUsername)
      put("password", org.cbmsPassword)
      put("seller_pan", org.panVatNumber)
      put("buyer_pan", bill.buyerPan)
      put("buyer_name", bill.buyerName)
      put("fiscal_year", org.let { bill.fiscalYear.replace("-", ".") })
      put("invoice_number", bill.billNumber)
      put("invoice_date", bill.dateBs.replace("-", "."))
      put("total_sales", bill.totalAmount)
      put("taxable_sales_vat", bill.taxableAmount)
      put("vat", bill.vatAmount)
      put("excisable_amount", 0.0)
      put("excise", 0.0)
      put("taxable_sales_hst", 0.0)
      put("hst", 0.0)
      put("amount_for_esf", 0.0)
      put("esf", 0.0)
      put("export_sales", bill.exportSalesAmount)
      put("tax_exempted_sales", bill.nonTaxableAmount)
      put("isrealtime", true)
      put("datetimeClient", bill.dateAd)
      if (isCancellationReturn) {
        put("ref_invoice_number", bill.originalBillNumber ?: bill.billNumber)
        put("credit_note_number", bill.billNumber)
        put("reason_for_return", bill.cancelledReason ?: bill.notes)
        put("credit_note_date", bill.dateBs.replace("-", "."))
      }
    }

    return@withContext try {
      val mediaType = "application/json; charset=utf-8".toMediaType()
      val request = Request.Builder()
        .url(endpoint)
        .post(payload.toString().toRequestBody(mediaType))
        .build()

      client.newCall(request).execute().use { response ->
        val bodyStr = response.body?.string().orEmpty().take(300)
        if (response.isSuccessful) {
          CbmsSubmissionResult(
            success = true,
            httpCode = response.code,
            message = if (bodyStr.isBlank()) "Accepted by IRD CBMS (HTTP ${response.code})" else bodyStr
          )
        } else {
          CbmsSubmissionResult(
            success = false,
            httpCode = response.code,
            message = "CBMS HTTP ${response.code}: ${bodyStr.ifBlank { response.message }}"
          )
        }
      }
    } catch (e: Exception) {
      CbmsSubmissionResult(
        success = false,
        httpCode = null,
        message = "Offline / network error (${e.javaClass.simpleName}): queued for retry"
      )
    }
  }
}
