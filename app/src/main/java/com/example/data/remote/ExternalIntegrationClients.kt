package com.example.data.remote

import com.example.data.security.IntegrationConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class DispatchResult(
    val delivered: Boolean,
    val statusCode: String, // SENT, FAILED, CONFIG_REQUIRED
    val message: String
)

/**
 * Real HTTP Email and SMS dispatcher using OkHttp against configurable REST providers
 * (Resend, SendGrid, Twilio, or Custom Webhook). Never fakes delivery when unconfigured.
 */
class ExternalIntegrationClients(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    fun sendEmail(
        config: IntegrationConfig,
        apiKey: String?,
        toEmail: String,
        subject: String,
        htmlBody: String,
        plainBody: String
    ): DispatchResult {
        if (config.senderEmail.isBlank() || apiKey.isNullOrBlank() || config.emailEndpointUrl.isBlank()) {
            return DispatchResult(
                delivered = false,
                statusCode = "CONFIG_REQUIRED",
                message = "Email provider not configured. Set Sender Email, Endpoint, and API Key in Super Admin > Integrations."
            )
        }
        return try {
            val jsonPayload = when (config.emailProvider.uppercase()) {
                "SENDGRID" -> JSONObject().apply {
                    put("personalizations", JSONArray().put(JSONObject().apply {
                        put("to", JSONArray().put(JSONObject().put("email", toEmail)))
                    }))
                    put("from", JSONObject().apply {
                        put("email", config.senderEmail)
                        put("name", config.senderName)
                    })
                    put("subject", subject)
                    put("content", JSONArray().put(JSONObject().apply {
                        put("type", "text/html")
                        put("value", htmlBody)
                    }))
                }
                else -> JSONObject().apply {
                    // Resend & standard REST email relay schema
                    put("from", "${config.senderName} <${config.senderEmail}>")
                    put("to", JSONArray().put(toEmail))
                    put("subject", subject)
                    put("html", htmlBody)
                    put("text", plainBody)
                }
            }
            val body = jsonPayload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(config.emailEndpointUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                val respText = response.body?.string().orEmpty().take(200)
                if (response.isSuccessful) {
                    DispatchResult(true, "SENT", "Delivered via ${config.emailProvider} (HTTP ${response.code})")
                } else {
                    DispatchResult(false, "FAILED", "HTTP ${response.code}: $respText")
                }
            }
        } catch (e: Exception) {
            DispatchResult(false, "FAILED", "${e.javaClass.simpleName}: ${e.message ?: "Network error"}")
        }
    }

    fun sendSms(
        config: IntegrationConfig,
        apiKey: String?,
        toPhone: String,
        messageText: String
    ): DispatchResult {
        if (config.smsEndpointUrl.isBlank() || apiKey.isNullOrBlank()) {
            return DispatchResult(
                delivered = false,
                statusCode = "CONFIG_REQUIRED",
                message = "SMS provider not configured. Set SMS Gateway URL and API Key in Super Admin > Integrations."
            )
        }
        return try {
            val payload = JSONObject().apply {
                put("to", toPhone)
                put("from", config.smsSenderId)
                put("body", messageText)
            }.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url(config.smsEndpointUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload)
                .build()

            client.newCall(request).execute().use { response ->
                val respText = response.body?.string().orEmpty().take(200)
                if (response.isSuccessful) {
                    DispatchResult(true, "SENT", "SMS dispatched via ${config.smsProvider} (HTTP ${response.code})")
                } else {
                    DispatchResult(false, "FAILED", "HTTP ${response.code}: $respText")
                }
            }
        } catch (e: Exception) {
            DispatchResult(false, "FAILED", "${e.javaClass.simpleName}: ${e.message ?: "Network error"}")
        }
    }
}
