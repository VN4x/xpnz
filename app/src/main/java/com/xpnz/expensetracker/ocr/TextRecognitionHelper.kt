package com.xpnz.expensetracker.ocr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.content.Context
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object TextRecognitionHelper {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun recognizeBitmap(bitmap: Bitmap): String = suspendCancellableCoroutine { cont ->
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { cont.resume(it.text) }
            .addOnFailureListener { cont.resumeWithException(it) }
    }

    suspend fun recognizeUri(context: Context, uri: Uri): String {
        val type = context.contentResolver.getType(uri).orEmpty()
        return when {
            type.contains("pdf") -> recognizePdf(context, uri)
            type.contains("xml") || uri.toString().endsWith(".xml", true) ->
                parseXmlInvoice(context, uri)
            else -> {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream)
                        ?: throw IllegalArgumentException("Could not decode image")
                    recognizeBitmap(bitmap)
                } ?: ""
            }
        }
    }

    private suspend fun recognizePdf(context: Context, uri: Uri): String {
        val textParts = mutableListOf<String>()
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount.coerceAtMost(5)) {
                    renderer.openPage(i).use { page ->
                        val bitmap = Bitmap.createBitmap(
                            page.width * 2,
                            page.height * 2,
                            Bitmap.Config.ARGB_8888,
                        )
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        textParts.add(recognizeBitmap(bitmap))
                        bitmap.recycle()
                    }
                }
            }
        }
        return textParts.joinToString("\n")
    }

    private fun parseXmlInvoice(context: Context, uri: Uri): String {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            parser.setInput(stream, null)
            val parts = mutableListOf<String>()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.TEXT) {
                    parser.text?.trim()?.takeIf { it.isNotEmpty() }?.let { parts.add(it) }
                }
                event = parser.next()
            }
            return parts.joinToString("\n")
        }
        return ""
    }
}
