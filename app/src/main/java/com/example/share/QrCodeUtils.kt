package com.example.share

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

sealed interface ScannedQrPayload {
  data class FastSharePair(
    val host: String,
    val port: Int,
    val deviceName: String,
    val token: String
  ) : ScannedQrPayload

  data class ShareLink(val token: String) : ScannedQrPayload

  data class RawText(val text: String) : ScannedQrPayload
}

object QrCodeUtils {
  fun generateQrBitmap(content: String, sizePx: Int = 512): ImageBitmap? {
    if (content.isBlank()) return null
    return runCatching {
      val hints = mapOf(EncodeHintType.MARGIN to 1)
      val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
      val pixels = IntArray(sizePx * sizePx)
      for (y in 0 until sizePx) {
        val offset = y * sizePx
        for (x in 0 until sizePx) {
          pixels[offset + x] = if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
      }
      Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888).asImageBitmap()
    }.getOrNull()
  }

  fun parseQrPayload(raw: String): ScannedQrPayload {
    val trimmed = raw.trim()
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
    if (uri?.scheme.equals("lifemate", ignoreCase = true)) {
      when (uri?.host?.lowercase()) {
        "pair" -> {
          val host = uri.getQueryParameter("host").orEmpty()
          val port = uri.getQueryParameter("port")?.toIntOrNull() ?: 0
          val name = uri.getQueryParameter("name").orEmpty().ifBlank { "Nearby Device" }
          val token = uri.getQueryParameter("token").orEmpty()
          if (host.isNotBlank() && port in 1..65535) {
            return ScannedQrPayload.FastSharePair(host, port, name, token)
          }
        }
        "share" -> {
          val token = uri.getQueryParameter("token").orEmpty()
          if (token.isNotBlank()) return ScannedQrPayload.ShareLink(token)
        }
      }
    }
    if (trimmed.matches(Regex("^[a-zA-Z0-9_\\-]{8,128}$"))) {
      return ScannedQrPayload.ShareLink(trimmed)
    }
    return ScannedQrPayload.RawText(trimmed)
  }
}
