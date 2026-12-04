package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri

data class WhatsAppDispatchResult(
    val status: String,
    val detail: String
)

object WhatsAppService {

    /**
     * Opens official WhatsApp / WhatsApp Business client with a structured institutional message.
     * Never claims server-confirmed API delivery when handed off to the device app.
     */
    fun launchOfficialWhatsAppIntent(
        context: Context,
        phoneWithCountryCode: String,
        message: String
    ): WhatsAppDispatchResult {
        val normalized = phoneWithCountryCode.replace(Regex("[^0-9+]"), "")
        return try {
            val encoded = Uri.encode(message)
            val uri = if (normalized.isNotBlank()) {
                Uri.parse("https://wa.me/${normalized.removePrefix("+")}?text=$encoded")
            } else {
                Uri.parse("https://wa.me/?text=$encoded")
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            WhatsAppDispatchResult(
                status = "ENCAMINHADO_APP",
                detail = "Mensagem aberta no WhatsApp oficial para confirmação do remetente."
            )
        } catch (e: Exception) {
            WhatsAppDispatchResult(
                status = "FALHA",
                detail = e.localizedMessage ?: "WhatsApp não disponível neste dispositivo."
            )
        }
    }

    /**
     * Launches email client for official activation or appointment notice.
     */
    fun launchEmailIntent(
        context: Context,
        toEmail: String,
        subject: String,
        body: String
    ): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(toEmail))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
