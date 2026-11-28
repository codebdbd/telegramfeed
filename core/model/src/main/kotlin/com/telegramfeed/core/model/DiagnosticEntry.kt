package com.telegramfeed.core.model

/**
 * Diagnostic log entry for auditing, troubleshooting and bug reporting.
 * Strictly sanitised: never contains message texts, phone numbers, OTPs,
 * auth keys, tokens or storage secrets.
 */
data class DiagnosticEntry(
    val id: Long? = null,
    val timestamp: Long,
    val component: String,
    val severity: Severity,
    val sanitizedCode: String,
    val sanitizedMessage: String,
)

enum class Severity {
    DEBUG,
    INFO,
    WARN,
    ERROR,
}
