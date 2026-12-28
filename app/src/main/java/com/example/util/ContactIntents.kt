package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

object ContactIntents {
    fun dialWorker(context: Context, phone: String): Boolean {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) return false
        return try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = "tel:$clean".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun openWhatsApp(context: Context, phone: String, message: String = ""): Boolean {
        val digits = phone.filter { it.isDigit() }
        if (digits.isBlank()) return false
        val waNumber = when {
            digits.startsWith("880") -> digits
            digits.startsWith("01") -> "88$digits"
            else -> "880$digits"
        }
        val encodedMsg = java.net.URLEncoder.encode(message, "UTF-8")
        val url = if (message.isBlank()) {
            "https://wa.me/$waNumber"
        } else {
            "https://wa.me/$waNumber?text=$encodedMsg"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}
