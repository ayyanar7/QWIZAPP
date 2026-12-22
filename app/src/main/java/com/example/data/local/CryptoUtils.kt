package com.example.data.local

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CryptoUtils {
    private val secureRandom = SecureRandom()

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun normalizeMobile(raw: String): String = raw.filter { it.isDigit() }.takeLast(10)

    fun hashMobile(rawMobile: String): String = sha256Hex("tp_mob:${normalizeMobile(rawMobile)}")

    fun hashMpin(rawMpin: String): String = sha256Hex("tp_pin:$rawMpin")

    fun generateSixDigitOtp(): String = (100000 + secureRandom.nextInt(900000)).toString()

    fun todayIsoDate(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }
}
