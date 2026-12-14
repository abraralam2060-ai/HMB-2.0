package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.BillEntity
import com.example.data.local.BillLineEntity
import com.example.data.local.OrganizationEntity
import java.io.ByteArrayOutputStream

object PrintAndExportUtils {

  private fun escapeHtml(text: String): String {
    return text
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
  }

  private fun bitmapToBase64Png(bitmap: Bitmap?): String {
    if (bitmap == null) return ""
    val stream = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
  }

  fun printHtml(
    context: Context,
    jobName: String,
    html: String,
    mediaSize: PrintAttributes.MediaSize = PrintAttributes.MediaSize.ISO_A4
  ) {
    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
      override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
      override fun onPageFinished(view: WebView, url: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = view.createPrintDocumentAdapter(jobName)
        printManager.print(
          jobName,
          adapter,
          PrintAttributes.Builder().setMediaSize(mediaSize).build()
        )
      }
    }
    webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
  }

  fun buildA4InvoiceHtml(
    org: OrganizationEntity,
    bill: BillEntity,
    lines: List<BillLineEntity>
  ): String {
    val title = when (bill.billType) {
      "TAX_INVOICE" -> "TAX INVOICE"
      "ABBREVIATED_TAX_INVOICE" -> "ABBREVIATED TAX INVOICE"
      "PAN_INVOICE" -> "INVOICE"
      "CREDIT_NOTE" -> "CREDIT NOTE"
      "DEBIT_NOTE" -> "DEBIT NOTE"
      else -> "TAX INVOICE"
    }
    val copyBanner = if (bill.printCount > 1) {
      """<div style="text-align:center;color:#C8102E;font-weight:700;font-size:13px;margin:8px 0;">Copy of Original &ndash; ${bill.printCount - 1}</div>"""
    } else ""

    val qrPayload = "${org.panVatNumber}|${bill.billNumber}|${bill.dateBs}|${bill.taxableAmount}|${bill.vatAmount}|${bill.totalAmount}"
    val qrB64 = bitmapToBase64Png(QrCodeGenerator.generateQrBitmap(qrPayload, 200))
    val mainColor = org.invoiceMainColorHex.ifBlank { "#1E3A5F" }
    val accentColor = org.invoiceAccentColorHex.ifBlank { "#64748B" }

    val rowsHtml = lines.mapIndexed { idx, line ->
      val bg = if (org.invoiceLayoutStyle.contains("Striped", true) && idx % 2 == 1) "#F8FAFC" else "#FFFFFF"
      """
      <tr style="background:$bg;">
        <td>${idx + 1}</td>
        <td>${escapeHtml(line.description)}</td>
        <td>${escapeHtml(line.hsCode.ifBlank { "-" })}</td>
        <td style="text-align:right;">${CurrencyUtils.formatNpr(line.quantity, false).removeSuffix(".00")}</td>
        <td>${escapeHtml(line.unit)}</td>
        <td style="text-align:right;">${CurrencyUtils.formatNpr(line.rate, false)}</td>
        <td style="text-align:right;">${CurrencyUtils.formatNpr(line.discountPercent, false)}</td>
        <td style="text-align:right;">${CurrencyUtils.formatNpr(line.taxableAmount, false)}</td>
        <td style="text-align:right;">${CurrencyUtils.formatNpr(line.vatAmount, false)}</td>
        <td style="text-align:right;font-weight:600;">${CurrencyUtils.formatNpr(line.lineTotal, false)}</td>
      </tr>
      """
    }.joinToString("")

    return """
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="utf-8" />
        <style>
          body { font-family: sans-serif; color: #0F172A; margin: 24px; font-size: 12px; }
          .header { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 2px solid $mainColor; padding-bottom: 12px; }
          .biz-name { font-size: 20px; font-weight: 700; color: $mainColor; }
          .inv-title { font-size: 20px; font-weight: 700; color: $mainColor; text-align: right; }
          .meta-grid { display: flex; justify-content: space-between; background: #F1F5F9; padding: 12px; margin: 14px 0; border-radius: 6px; }
          table { width: 100%; border-collapse: collapse; margin-top: 8px; }
          th { background: $mainColor; color: #FFFFFF; padding: 7px 6px; text-align: left; font-size: 11px; }
          td { padding: 7px 6px; border-bottom: 1px solid #E2E8F0; font-size: 11px; }
          .bottom-grid { display: flex; justify-content: space-between; margin-top: 16px; align-items: flex-start; }
          .totals { width: 260px; }
          .totals-row { display: flex; justify-content: space-between; padding: 4px 0; border-bottom: 1px solid #E2E8F0; }
          .totals-final { display: flex; justify-content: space-between; padding: 8px; background: $mainColor; color: #FFFFFF; font-weight: 700; font-size: 13px; margin-top: 4px; }
          .footer { margin-top: 24px; font-size: 10px; color: $accentColor; border-top: 1px solid #CBD5E1; padding-top: 8px; }
        </style>
      </head>
      <body>
        <div class="header">
          <div>
            <div class="biz-name">${escapeHtml(org.businessName)}</div>
            ${if (org.businessNameNepali.isNotBlank()) "<div>${escapeHtml(org.businessNameNepali)}</div>" else ""}
            <div>${escapeHtml(org.address)}</div>
            <div>${if (org.isVatRegistered) "VAT No:" else "PAN No:"} ${escapeHtml(org.panVatNumber)}</div>
            ${if (org.phone.isNotBlank()) "<div>Phone: ${escapeHtml(org.phone)}</div>" else ""}
          </div>
          <div>
            <div class="inv-title">$title</div>
            <div style="text-align:right;font-weight:600;margin-top:4px;">No. ${escapeHtml(bill.billNumber)}</div>
          </div>
        </div>
        $copyBanner
        <div class="meta-grid">
          <div>
            <div style="font-size:10px;color:$accentColor;font-weight:700;">BILL TO</div>
            <div style="font-weight:700;margin-top:2px;">${escapeHtml(bill.buyerName)}</div>
            ${if (bill.buyerPan.isNotBlank()) "<div>PAN/VAT No: ${escapeHtml(bill.buyerPan)}</div>" else ""}
            ${if (bill.buyerAddress.isNotBlank()) "<div>${escapeHtml(bill.buyerAddress)}</div>" else ""}
            ${if (!bill.originalBillNumber.isNullOrBlank()) "<div>Against: ${escapeHtml(bill.originalBillNumber)}</div>" else ""}
          </div>
          <div style="text-align:right;">
            <div style="font-size:10px;color:$accentColor;font-weight:700;">INVOICE DETAILS</div>
            <div>Date (BS): ${escapeHtml(bill.dateBs)}</div>
            <div>Date (AD): ${escapeHtml(bill.dateAd)}</div>
            <div>Fiscal year: ${escapeHtml(bill.fiscalYear.replace("-", "/"))}</div>
            <div>Payment: ${escapeHtml(bill.paymentMethod)}</div>
          </div>
        </div>
        <table>
          <thead>
            <tr>
              <th>#</th><th>Description</th><th>HS Code</th><th style="text-align:right;">Qty</th><th>Unit</th>
              <th style="text-align:right;">Rate</th><th style="text-align:right;">Disc%</th>
              <th style="text-align:right;">Taxable</th><th style="text-align:right;">VAT</th><th style="text-align:right;">Amount</th>
            </tr>
          </thead>
          <tbody>$rowsHtml</tbody>
        </table>
        <div class="bottom-grid">
          <div>
            ${if (qrB64.isNotEmpty()) """<img src="data:image/png;base64,$qrB64" width="96" height="96" />""" else ""}
            <div style="margin-top:8px;max-width:340px;"><b>In words:</b> ${escapeHtml(CurrencyUtils.amountInWords(bill.totalAmount))}</div>
            ${if (bill.notes.isNotBlank()) "<div style='margin-top:6px;'><b>Notes:</b> ${escapeHtml(bill.notes)}</div>" else ""}
          </div>
          <div class="totals">
            <div class="totals-row"><span>Subtotal</span><span>${CurrencyUtils.formatNpr(bill.subtotal, false)}</span></div>
            <div class="totals-row"><span>Discount</span><span>${CurrencyUtils.formatNpr(bill.discountTotal, false)}</span></div>
            <div class="totals-row"><span>Taxable amount</span><span>${CurrencyUtils.formatNpr(bill.taxableAmount, false)}</span></div>
            <div class="totals-row"><span>VAT (13%)</span><span>${CurrencyUtils.formatNpr(bill.vatAmount, false)}</span></div>
            <div class="totals-final"><span>Total (NPR)</span><span>${CurrencyUtils.formatNpr(bill.totalAmount, false)}</span></div>
          </div>
        </div>
        <div class="footer">
          Issued by: ${escapeHtml(bill.issuedBy)} &middot; Printed: ${BikramSambat.formatDateTime(System.currentTimeMillis())} &middot; This is a computer-generated bill.<br/>
          ${escapeHtml(org.invoiceFooterNote)}
        </div>
      </body>
      </html>
    """.trimIndent()
  }

  fun buildThermalReceiptHtml(
    org: OrganizationEntity,
    bill: BillEntity,
    lines: List<BillLineEntity>
  ): String {
    val title = when (bill.billType) {
      "ABBREVIATED_TAX_INVOICE" -> "ABBREVIATED TAX INVOICE"
      "PAN_INVOICE" -> "INVOICE"
      else -> "TAX INVOICE"
    }
    val copyBanner = if (bill.printCount > 1) {
      """<div style="text-align:center;font-weight:700;margin:4px 0;">Copy of Original &ndash; ${bill.printCount - 1}</div>"""
    } else ""
    val qrPayload = "${org.panVatNumber}|${bill.billNumber}|${bill.dateBs}|${bill.taxableAmount}|${bill.vatAmount}|${bill.totalAmount}"
    val qrB64 = bitmapToBase64Png(QrCodeGenerator.generateQrBitmap(qrPayload, 180))

    val lineRows = lines.joinToString("") { line ->
      """
      <tr>
        <td>${escapeHtml(line.description)}</td>
        <td style="text-align:right;">${CurrencyUtils.formatNpr(line.quantity, false).removeSuffix(".00")}</td>
        <td style="text-align:right;">${CurrencyUtils.formatNpr(line.rate, false)}</td>
        <td style="text-align:right;">${CurrencyUtils.formatNpr(line.taxableAmount, false)}</td>
      </tr>
      """
    }

    return """
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="utf-8" />
        <style>
          body { font-family: monospace; width: 280px; margin: 0 auto; font-size: 11px; color: #000; }
          .center { text-align: center; }
          .line { border-top: 1px dashed #000; margin: 6px 0; }
          table { width: 100%; border-collapse: collapse; }
          th, td { padding: 3px 0; font-size: 11px; }
          .row { display: flex; justify-content: space-between; padding: 2px 0; }
        </style>
      </head>
      <body>
        <div class="center">
          <div style="font-size:14px;font-weight:700;">${escapeHtml(org.businessName)}</div>
          <div>${escapeHtml(org.address)}</div>
          <div>VAT No: ${escapeHtml(org.panVatNumber)} &middot; Ph: ${escapeHtml(org.phone)}</div>
          <div style="font-weight:700;margin-top:6px;">$title</div>
          $copyBanner
        </div>
        <div style="margin-top:6px;">
          <div>Bill No: <b>${escapeHtml(bill.billNumber)}</b></div>
          <div>Date: ${escapeHtml(bill.dateBs)} BS (${escapeHtml(bill.dateAd)})</div>
          <div>Time: ${BikramSambat.formatTime24(System.currentTimeMillis())}</div>
          <div>Buyer: ${escapeHtml(bill.buyerName)}${if (bill.buyerPan.isNotBlank()) " (PAN ${escapeHtml(bill.buyerPan)})" else ""}</div>
        </div>
        <div class="line"></div>
        <table>
          <thead><tr><th style="text-align:left;">Item</th><th style="text-align:right;">Qty</th><th style="text-align:right;">Rate</th><th style="text-align:right;">Amount</th></tr></thead>
          <tbody>$lineRows</tbody>
        </table>
        <div class="line"></div>
        <div class="row"><span>Subtotal</span><span>${CurrencyUtils.formatNpr(bill.subtotal, false)}</span></div>
        <div class="row"><span>Taxable amount</span><span>${CurrencyUtils.formatNpr(bill.taxableAmount, false)}</span></div>
        <div class="row"><span>VAT 13%</span><span>${CurrencyUtils.formatNpr(bill.vatAmount, false)}</span></div>
        <div class="line"></div>
        <div class="row" style="font-size:13px;font-weight:700;"><span>TOTAL (NPR)</span><span>${CurrencyUtils.formatNpr(bill.totalAmount, false)}</span></div>
        <div style="margin-top:4px;">${escapeHtml(CurrencyUtils.amountInWords(bill.totalAmount))}</div>
        <div>Paid by: ${escapeHtml(bill.paymentMethod)}</div>
        ${if (qrB64.isNotEmpty()) """<div class="center" style="margin:8px 0;"><img src="data:image/png;base64,$qrB64" width="110" height="110"/></div>""" else ""}
        <div class="line"></div>
        <div class="center">Cashier: ${escapeHtml(bill.issuedBy)}<br/>${escapeHtml(org.invoiceFooterNote)}</div>
      </body>
      </html>
    """.trimIndent()
  }

  fun buildReportHtml(
    org: OrganizationEntity,
    reportTitle: String,
    subtitle: String,
    headers: List<String>,
    rows: List<List<String>>
  ): String {
    val headCells = headers.joinToString("") { "<th>${escapeHtml(it)}</th>" }
    val bodyRows = rows.joinToString("") { row ->
      "<tr>${row.joinToString("") { "<td>${escapeHtml(it)}</td>" }}</tr>"
    }
    return """
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="utf-8" />
        <style>
          body { font-family: sans-serif; margin: 20px; color: #0F172A; font-size: 11px; }
          h2 { color: #0E2956; margin-bottom: 2px; }
          .sub { color: #475569; margin-bottom: 12px; }
          table { width: 100%; border-collapse: collapse; }
          th { background: #0E2956; color: #FFF; padding: 6px; text-align: left; }
          td { padding: 6px; border-bottom: 1px solid #E2E8F0; }
        </style>
      </head>
      <body>
        <h2>${escapeHtml(reportTitle)}</h2>
        <div class="sub">${escapeHtml(org.businessName)} &middot; PAN ${escapeHtml(org.panVatNumber)} &middot; ${escapeHtml(subtitle)}</div>
        <table>
          <thead><tr>$headCells</tr></thead>
          <tbody>$bodyRows</tbody>
        </table>
      </body>
      </html>
    """.trimIndent()
  }

  fun exportCsvToUri(
    context: Context,
    uri: Uri,
    headers: List<String>,
    rows: List<List<String>>
  ): Boolean {
    return try {
      context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
        fun csvCell(value: String): String {
          val escaped = value.replace("\"", "\"\"")
          return "\"$escaped\""
        }
        writer.write(headers.joinToString(",") { csvCell(it) })
        writer.newLine()
        for (row in rows) {
          writer.write(row.joinToString(",") { csvCell(it) })
          writer.newLine()
        }
      }
      true
    } catch (_: Exception) {
      false
    }
  }
}
