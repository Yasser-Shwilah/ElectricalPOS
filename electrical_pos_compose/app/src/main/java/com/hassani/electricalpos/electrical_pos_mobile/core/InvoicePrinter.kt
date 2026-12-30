package com.hassani.electricalpos.electrical_pos_mobile.core

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.hassani.electricalpos.electrical_pos_mobile.data.ReportSummaryModel
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord

/**
 * Zero-dependency native Android printer & share helper for Arabic RTL invoices
 * and financial reports (supports Thermal printers, Wi-Fi printers, and Save as PDF).
 */
object InvoicePrinter {

    private fun escape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun printSaleInvoice(context: Context, sale: SaleRecord, activeRate: Double) {
        val isSyp = sale.currency.equals("SYP", ignoreCase = true)
        val rate = sale.exchangeRateAtSale ?: activeRate
        val rows = buildString {
            sale.items.forEach { item ->
                val unitDisplay = when {
                    isSyp && item.originalSypUnitPrice != null -> PosFormatters.syp(item.originalSypUnitPrice)
                    isSyp && rate > 0 -> PosFormatters.syp(item.unitPrice * rate)
                    else -> PosFormatters.usd(item.unitPrice)
                }
                val discValue = when {
                    isSyp && item.originalSypDiscountAmount != null -> item.originalSypDiscountAmount
                    isSyp && rate > 0 -> item.discountAmount * rate
                    else -> item.discountAmount
                }
                val discDisplay = if (discValue > 0) {
                    if (isSyp) PosFormatters.syp(discValue) else PosFormatters.usd(discValue)
                } else "-"
                val lineGross = when {
                    isSyp && item.originalSypTotalPrice != null -> item.originalSypTotalPrice
                    isSyp && rate > 0 -> item.totalPrice * rate
                    else -> item.totalPrice
                }
                val netLine = (lineGross - discValue).coerceAtLeast(0.0)
                val netDisplay = if (isSyp) PosFormatters.syp(netLine) else PosFormatters.usd(netLine)
                append(
                    """
                    <tr>
                        <td>${escape(item.productName)}</td>
                        <td class="num">${item.quantity}</td>
                        <td class="num">${escape(unitDisplay)}</td>
                        <td class="num">${escape(discDisplay)}</td>
                        <td class="num">${escape(netDisplay)}</td>
                    </tr>
                    """.trimIndent(),
                )
            }
        }
        val sypTotalHtml = if (isSyp && sale.originalSypTotal != null) {
            """<div class="row grand"><span>المبلغ بالليرة السورية:</span><span>${escape(PosFormatters.syp(sale.originalSypTotal))}</span></div>"""
        } else if (rate > 0) {
            """<div class="row sub"><span>المعادل بالليرة السورية:</span><span>${escape(PosFormatters.syp(sale.totalAmount * rate))}</span></div>"""
        } else ""

        val html = """
            <!doctype html>
            <html dir="rtl" lang="ar">
            <head>
              <meta charset="utf-8" />
              <style>
                body { font-family: sans-serif; color: #0B1F3A; margin: 0; padding: 24px; direction: rtl; }
                .header { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 2px solid #0B1F3A; padding-bottom: 12px; margin-bottom: 14px; }
                .brand { font-size: 22px; font-weight: 800; color: #0B1F3A; }
                .subbrand { font-size: 12px; color: #154B9E; margin-top: 2px; }
                .meta { font-size: 12px; color: #334155; line-height: 1.7; text-align: left; }
                table { width: 100%; border-collapse: collapse; margin-top: 10px; }
                th { background: #F1F5F9; color: #0B1F3A; font-size: 12px; padding: 8px 6px; border-bottom: 1px solid #CBD5E1; text-align: right; }
                td { font-size: 12px; padding: 8px 6px; border-bottom: 1px solid #E2E8F0; }
                .num { text-align: left; direction: ltr; font-variant-numeric: tabular-nums; }
                .totals { margin-top: 16px; border-top: 1.5px solid #0B1F3A; padding-top: 10px; }
                .row { display: flex; justify-content: space-between; font-size: 13px; padding: 4px 0; }
                .grand { font-size: 16px; font-weight: 800; color: #0B1F3A; }
                .sub { color: #475569; font-size: 12px; }
                .footer { margin-top: 28px; text-align: center; font-size: 11px; color: #64748B; border-top: 1px dashed #CBD5E1; padding-top: 10px; }
              </style>
            </head>
            <body>
              <div class="header">
                <div>
                  <div class="brand">الحاج حساني للتجارة</div>
                  <div class="subbrand">الأجهزة الكهربائية والمنزلية • منذ 1990</div>
                </div>
                <div class="meta">
                  <div><strong>رقم الفاتورة:</strong> ${escape(sale.invoiceNumber)}</div>
                  <div><strong>التاريخ:</strong> ${escape(PosFormatters.dateTime(sale.date))}</div>
                  <div><strong>العميل:</strong> ${escape(sale.customerName ?: "زبون نقدي")}</div>
                  ${if (!sale.customerPhone.isNullOrBlank()) "<div><strong>الهاتف:</strong> ${escape(sale.customerPhone)}</div>" else ""}
                </div>
              </div>
              <table>
                <thead>
                  <tr><th>الصنف</th><th class="num">الكمية</th><th class="num">السعر</th><th class="num">الخصم</th><th class="num">الصافي</th></tr>
                </thead>
                <tbody>$rows</tbody>
              </table>
              <div class="totals">
                ${if (sale.discount > 0) "<div class='row sub'><span>إجمالي الخصم:</span><span>${escape(PosFormatters.usd(sale.discount))}</span></div>" else ""}
                <div class="row grand"><span>الإجمالي النهائي (USD):</span><span>${escape(PosFormatters.usd(sale.totalAmount))}</span></div>
                $sypTotalHtml
              </div>
              <div class="footer">شكراً لتعاملكم مع الحاج حساني للتجارة • نشكر ثقتكم</div>
            </body>
            </html>
        """.trimIndent()

        printHtml(context, "Invoice_${sale.invoiceNumber}", html)
    }

    fun printReport(context: Context, title: String, report: ReportSummaryModel, activeRate: Double) {
        val catRows = report.categorySales.joinToString("") {
            "<tr><td>${escape(it.name)}</td><td class='num'>${escape(PosFormatters.usd(it.value))}</td></tr>"
        }
        val prodRows = report.topProducts.joinToString("") {
            "<tr><td>${escape(it.name)}</td><td class='num'>${it.value.toInt()} قطعة</td></tr>"
        }
        val html = """
            <!doctype html>
            <html dir="rtl" lang="ar">
            <head>
              <meta charset="utf-8" />
              <style>
                body { font-family: sans-serif; color: #0B1F3A; padding: 24px; direction: rtl; }
                h1 { margin: 0 0 4px; font-size: 20px; }
                .sub { color: #154B9E; font-size: 12px; margin-bottom: 16px; }
                .grid { display: table; width: 100%; border-collapse: separate; border-spacing: 8px; margin-bottom: 16px; }
                .card { display: table-cell; background: #F5F7FA; border: 1px solid #CBD5E1; border-radius: 8px; padding: 10px; text-align: center; }
                .lbl { font-size: 11px; color: #475569; }
                .val { font-size: 16px; font-weight: 800; color: #0B1F3A; margin-top: 4px; }
                table { width: 100%; border-collapse: collapse; margin-top: 8px; margin-bottom: 16px; }
                th, td { border-bottom: 1px solid #E2E8F0; padding: 6px; font-size: 12px; text-align: right; }
                th { background: #F1F5F9; }
                .num { text-align: left; direction: ltr; }
              </style>
            </head>
            <body>
              <h1>الحاج حساني للتجارة — ${escape(title)}</h1>
              <div class="sub">الفترة: ${escape(PosFormatters.dateTime(report.fromDate))} ← ${escape(PosFormatters.dateTime(report.toDate))} • سعر الصرف: ${PosFormatters.exchangeRateLabel(activeRate)}</div>
              <div class="grid">
                <div class="card"><div class="lbl">المبيعات</div><div class="val">${escape(PosFormatters.usd(report.totalSales))}</div></div>
                <div class="card"><div class="lbl">صافي الربح</div><div class="val">${escape(PosFormatters.usd(report.totalProfit))}</div></div>
                <div class="card"><div class="lbl">المشتريات</div><div class="val">${escape(PosFormatters.usd(report.totalPurchases))}</div></div>
                <div class="card"><div class="lbl">المصاريف</div><div class="val">${escape(PosFormatters.usd(report.totalExpenses))}</div></div>
              </div>
              <h3>المبيعات حسب التصنيف</h3>
              <table><thead><tr><th>التصنيف</th><th class="num">الإجمالي</th></tr></thead><tbody>$catRows</tbody></table>
              <h3>الأكثر مبيعاً</h3>
              <table><thead><tr><th>المنتج</th><th class="num">الكمية</th></tr></thead><tbody>$prodRows</tbody></table>
            </body>
            </html>
        """.trimIndent()
        printHtml(context, "Report_Hassani", html)
    }

    private fun printHtml(context: Context, jobName: String, html: String) {
        val webView = WebView(context).apply {
            settings.javaScriptEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.blockNetworkLoads = true
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                try {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    if (printManager != null) {
                        val adapter = view.createPrintDocumentAdapter(jobName)
                        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
                    }
                } catch (e: Exception) {
                    PosLogger.error("InvoicePrinter", "Failed to start print job: ${e.message}", e)
                } finally {
                    // Defer destroy so PrintManager finishes capturing the document before teardown.
                    view.postDelayed({ runCatching { view.destroy() } }, 15_000L)
                }
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    fun shareSaleText(context: Context, sale: SaleRecord, activeRate: Double) {
        val rate = sale.exchangeRateAtSale ?: activeRate
        val isSyp = sale.currency.equals("SYP", ignoreCase = true)
        val text = buildString {
            appendLine("الحاج حساني للتجارة")
            appendLine("فاتورة: ${sale.invoiceNumber}")
            appendLine("التاريخ: ${PosFormatters.dateTime(sale.date)}")
            appendLine("العميل: ${sale.customerName ?: "زبون نقدي"}")
            if (sale.items.isNotEmpty()) {
                appendLine("────────────")
                sale.items.forEach {
                    if (isSyp && it.originalSypTotalPrice != null) {
                        val sypGross = MoneyMath.roundSypWhole(it.originalSypTotalPrice)
                        val sypDisc = MoneyMath.roundSypWhole(it.originalSypDiscountAmount ?: 0.0)
                        val sypNet = (sypGross - sypDisc).coerceAtLeast(0.0)
                        val discSuffix = if (sypDisc > 0.0) " (خصم ${PosFormatters.syp(sypDisc)})" else ""
                        appendLine("• ${it.productName} (×${it.quantity}) — ${PosFormatters.syp(sypNet)}$discSuffix")
                    } else {
                        val discSuffix = if (it.discountAmount > 0.0) " (خصم ${PosFormatters.usd(it.discountAmount)})" else ""
                        appendLine("• ${it.productName} (×${it.quantity}) — ${PosFormatters.usd(it.netTotalUsd)}$discSuffix")
                    }
                }
            }
            appendLine("────────────")
            if (sale.discount > 0) appendLine("الخصم: ${PosFormatters.usd(sale.discount)}")
            appendLine("الإجمالي: ${PosFormatters.usd(sale.totalAmount)}")
            if (sale.originalSypTotal != null) {
                appendLine("بالليرة السورية: ${PosFormatters.syp(sale.originalSypTotal)}")
            } else if (rate > 0) {
                appendLine("المعادل بالليرة: ${PosFormatters.syp(MoneyMath.usdToSyp(sale.totalAmount, rate))}")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "فاتورة ${sale.invoiceNumber}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الفاتورة"))
    }
}
