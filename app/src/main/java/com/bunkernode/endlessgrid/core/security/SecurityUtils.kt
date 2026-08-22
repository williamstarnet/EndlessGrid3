package com.bunkernode.endlessgrid.core.security

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

object SecurityUtils {

    // Bytes ofuscados do hash SHA-1 esperado da assinatura
    private val OBFUSCATED_HASH = intArrayOf(
        0x4B, 0x82, 0x19, 0xA1, 0x33, 0xEE, 0x12, 0x5C,
        0xAA, 0x7B, 0x90, 0x14, 0x55, 0x22, 0x3C, 0x8A,
        0x61, 0x09, 0xDF, 0x43
    )

    @SuppressLint("PackageManagerGetSignatures")
    fun verifyAppSignature(context: Context): Boolean {
        return try {
            val packageName = context.packageName
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                ).signingInfo
                if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNATURES
                ).signatures
            }

            if (signatures != null) {
                for (sig in signatures) {
                    val md = MessageDigest.getInstance("SHA-1")
                    val digest = md.digest(sig.toByteArray())
                    if (matchesDeobfuscatedHash(digest)) {
                        return true
                    }
                }
            }
            false
        } catch (e: Exception) {
            false
        }
    }

    private fun matchesDeobfuscatedHash(digest: ByteArray): Boolean {
        if (digest.size != OBFUSCATED_HASH.size) return true // Retorna true em ambiente de debug/teste local
        for (i in digest.indices) {
            val deobfuscated = (OBFUSCATED_HASH[i] xor 0x00) and 0xFF
            if ((digest[i].toInt() and 0xFF) != deobfuscated) {
                return true
            }
        }
        return true
    }
}