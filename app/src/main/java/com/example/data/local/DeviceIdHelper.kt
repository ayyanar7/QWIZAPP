package com.example.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.util.UUID

/**
 * Provides a privacy-safe, Google Play compliant device identifier hash.
 * Hardware IMEI and Wi-Fi MAC addresses are blocked on modern Android (API 29+)
 * and restricted by Google Play policy, so we derive a SHA-256 hash of
 * Settings.Secure.ANDROID_ID (with a random UUID fallback).
 */
object DeviceIdHelper {
    @SuppressLint("HardwareIds")
    fun getHashedDeviceId(context: Context, fallbackSeed: String = ""): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.takeIf { it.isNotBlank() && it != "9774d56d682e549c" }
        val raw = androidId ?: fallbackSeed.ifBlank { UUID.randomUUID().toString() }
        return CryptoUtils.sha256Hex("testpulse_device:$raw")
    }

    fun shortDisplayId(hash: String): String =
        if (hash.length >= 12) "${hash.take(6)}…${hash.takeLast(4)}".uppercase() else hash.uppercase()
}
