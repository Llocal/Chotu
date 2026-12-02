package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.BillEntity
import com.example.data.local.ShopSettings
import com.example.data.local.deserializeBillItems
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

object IntentHelpers {

    fun dialShop(context: Context, phoneNumber: String) {
        val sanitized = phoneNumber.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "कॉल डायलर नहीं खुल सका", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsAppChat(context: Context, whatsappNumber: String, message: String) {
        val digits = whatsappNumber.filter { it.isDigit() }.ifBlank { "919876543210" }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$digits?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "WhatsApp या ब्राउज़र उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareBillTextWhatsApp(context: Context, bill: BillEntity, shopSettings: ShopSettings) {
        val items = bill.itemsSummary.deserializeBillItems()
        val lines = buildString {
            appendLine("*${shopSettings.shopName}*")
            appendLine(shopSettings.shopAddress)
            appendLine("फ़ोन: ${shopSettings.phoneNumber}")
            appendLine("------------------------------")
            appendLine("*बिल नं.:* ${bill.billNumber}")
            appendLine("*दिनांक:* ${Formatters.formatDateTime(bill.createdAt)}")
            appendLine("*ग्राहक:* ${bill.customerName} (${bill.customerPhone})")
            appendLine("------------------------------")
            items.forEachIndexed { idx, item ->
                appendLine("${idx + 1}. ${item.title} x${item.qty} = ${Formatters.formatInr(item.lineTotal)}")
            }
            appendLine("------------------------------")
            appendLine("कुल राशि: ${Formatters.formatInr(bill.subtotalInr)}")
            if (bill.discountInr > 0) {
                appendLine("छूट (Discount): -${Formatters.formatInr(bill.discountInr)}")
            }
            appendLine("*अंतिम देय राशि: ${Formatters.formatInr(bill.totalInr)}*")
            appendLine("भुगतान माध्यम: ${bill.paymentMode}")
            appendLine()
            appendLine(shopSettings.billFooterNote)
            appendLine("धन्यवाद!")
        }

        val cleanCustomerPhone = bill.customerPhone.filter { it.isDigit() }
        if (cleanCustomerPhone.length >= 10) {
            val targetNumber = if (cleanCustomerPhone.length == 10) "91$cleanCustomerPhone" else cleanCustomerPhone
            openWhatsAppChat(context, targetNumber, lines)
        } else {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, lines)
            }
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, "बिल शेयर करें"))
            }.onFailure {
                Toast.makeText(context, "शेयर करने में समस्या आई", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun generateAndShareBillPdf(
        context: Context,
        bill: BillEntity,
        shopSettings: ShopSettings,
        previewOnly: Boolean = false,
    ) {
        runCatching {
            val billsDir = File(context.cacheDir, "bills").apply { mkdirs() }
            val pdfFile = File(billsDir, "${bill.billNumber}.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val headerBgPaint = Paint().apply {
                color = Color.parseColor("#0F766E")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 595f, 118f, headerBgPaint)

            val whiteTitlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 22f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val whiteSubPaint = Paint().apply {
                color = Color.parseColor("#CCFBF1")
                textSize = 12f
                isAntiAlias = true
            }
            val darkBoldPaint = Paint().apply {
                color = Color.parseColor("#0F172A")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#334155")
                textSize = 12f
                isAntiAlias = true
            }
            val mutedPaint = Paint().apply {
                color = Color.parseColor("#64748B")
                textSize = 11f
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            canvas.drawText(shopSettings.shopName, 36f, 44f, whiteTitlePaint)
            canvas.drawText(shopSettings.shopAddress, 36f, 68f, whiteSubPaint)
            canvas.drawText("संपर्क: ${shopSettings.phoneNumber}", 36f, 88f, whiteSubPaint)

            val invoiceBadgePaint = Paint().apply {
                color = Color.WHITE
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
                isAntiAlias = true
            }
            canvas.drawText("DIGITAL INVOICE", 559f, 44f, invoiceBadgePaint)
            canvas.drawText("#${bill.billNumber}", 559f, 66f, invoiceBadgePaint)

            var y = 152f
            canvas.drawText("ग्राहक विवरण:", 36f, y, darkBoldPaint)
            canvas.drawText("दिनांक: ${Formatters.formatDateTime(bill.createdAt)}", 360f, y, bodyPaint)
            y += 20f
            canvas.drawText("नाम: ${bill.customerName}", 36f, y, bodyPaint)
            canvas.drawText("भुगतान: ${bill.paymentMode}", 360f, y, bodyPaint)
            y += 18f
            canvas.drawText("मोबाइल: ${bill.customerPhone}", 36f, y, bodyPaint)

            y += 24f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 22f

            canvas.drawText("विवरण (Item)", 36f, y, darkBoldPaint)
            canvas.drawText("मात्रा", 350f, y, darkBoldPaint)
            canvas.drawText("दर", 420f, y, darkBoldPaint)
            canvas.drawText("कुल राशि", 495f, y, darkBoldPaint)

            y += 10f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 24f

            val items = bill.itemsSummary.deserializeBillItems()
            items.forEachIndexed { idx, item ->
                val titleText = "${idx + 1}. ${item.title}".take(44)
                canvas.drawText(titleText, 36f, y, bodyPaint)
                canvas.drawText("${item.qty}", 360f, y, bodyPaint)
                canvas.drawText(Formatters.formatInr(item.unitPriceInr), 415f, y, bodyPaint)
                canvas.drawText(Formatters.formatInr(item.lineTotal), 495f, y, darkBoldPaint)
                y += 24f
            }

            y += 8f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 26f

            canvas.drawText("उप-योग (Subtotal):", 340f, y, bodyPaint)
            canvas.drawText(Formatters.formatInr(bill.subtotalInr), 495f, y, bodyPaint)
            y += 20f

            if (bill.discountInr > 0) {
                canvas.drawText("छूट (Discount):", 340f, y, bodyPaint)
                canvas.drawText("-${Formatters.formatInr(bill.discountInr)}", 495f, y, bodyPaint)
                y += 22f
            }

            val totalBoxPaint = Paint().apply {
                color = Color.parseColor("#F1F5F9")
                style = Paint.Style.FILL
            }
            canvas.drawRect(330f, y - 16f, 559f, y + 18f, totalBoxPaint)
            canvas.drawText("अंतिम देय राशि:", 340f, y + 5f, darkBoldPaint)
            canvas.drawText(Formatters.formatInr(bill.totalInr), 495f, y + 5f, darkBoldPaint)

            y += 60f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 22f
            canvas.drawText(shopSettings.billFooterNote.take(85), 36f, y, mutedPaint)
            y += 18f
            canvas.drawText("Powered by PhoneCare Hub", 36f, y, mutedPaint)

            document.finishPage(page)
            FileOutputStream(pdfFile).use { out ->
                document.writeTo(out)
            }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile,
            )

            val intent = if (previewOnly) {
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Invoice ${bill.billNumber} - ${shopSettings.shopName}")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "${shopSettings.shopName} की ओर से बिल #${bill.billNumber} (${Formatters.formatInr(bill.totalInr)}) संलग्न है।",
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            context.startActivity(
                Intent.createChooser(
                    intent,
                    if (previewOnly) "PDF बिल देखें" else "PDF बिल WhatsApp / शेयर करें",
                ),
            )
        }.onFailure {
            Toast.makeText(context, "PDF बिल बनाने में त्रुटि: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
