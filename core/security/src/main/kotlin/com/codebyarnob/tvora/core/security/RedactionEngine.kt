package com.codebyarnob.tvora.core.security

/**
 * Scrubs sensitive network addresses, pairing codes, serial numbers, MAC addresses,
 * and RSA key blobs before diagnostic reports leave the device.
 */
object RedactionEngine {

    private val IPV4_REGEX = Regex("""\b(?:(?:25[0-5]|2[0-4]\d|[01]?\d\d?)\.){3}(?:25[0-5]|2[0-4]\d|[01]?\d\d?)\b""")
    private val IPV6_REGEX = Regex("""\b(?:[0-9a-fA-F]{1,4}:){2,7}[0-9a-fA-F]{0,4}\b""")
    private val MAC_REGEX = Regex("""\b(?:[0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}\b""")
    private val SERIAL_PROP_REGEX = Regex("""(\[?(?:ro\.serialno|ro\.boot\.serialno|persist\.sys\.serialno)\]?:?\s*\[?)([A-Za-z0-9_-]{4,})\]?""")
    private val PAIRING_CODE_REGEX = Regex("""(?i)(pairing\s*code|pair\s*pin|pin|code)\s*[:=]\s*["']?(\d{6})["']?""")
    private val RSA_KEY_REGEX = Regex("""AAAA[A-Za-z0-9+/=]{40,}""")
    private val FINGERPRINT_HEX_REGEX = Regex("""(?:[0-9A-Fa-f]{2}:){15,}[0-9A-Fa-f]{2}""")

    fun redact(input: String): String {
        var result = input
        result = FINGERPRINT_HEX_REGEX.replace(result, "[REDACTED_KEY_FINGERPRINT]")
        result = MAC_REGEX.replace(result, "[REDACTED_MAC]")
        result = IPV4_REGEX.replace(result, "[REDACTED_IPV4]")
        result = IPV6_REGEX.replace(result, "[REDACTED_IPV6]")
        result = SERIAL_PROP_REGEX.replace(result) { m -> "${m.groupValues[1]}[REDACTED_SERIAL]" }
        result = PAIRING_CODE_REGEX.replace(result) { m -> "${m.groupValues[1]}=[REDACTED_PAIRING_CODE]" }
        result = RSA_KEY_REGEX.replace(result, "[REDACTED_ADB_PUBKEY]")
        return result
    }
}
