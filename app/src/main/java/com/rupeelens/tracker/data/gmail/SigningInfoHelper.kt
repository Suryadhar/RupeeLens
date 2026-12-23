package com.rupeelens.tracker.data.gmail

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

object SigningInfoHelper {
    @Suppress("DEPRECATION")
    fun getSha1Fingerprint(context: Context): String {
        return runCatching {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                info.signingInfo?.apkContentsSigners ?: emptyArray()
            } else {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                info.signatures ?: emptyArray()
            }
            val cert = signatures.firstOrNull()?.toByteArray() ?: return "Unavailable"
            val md = MessageDigest.getInstance("SHA-1")
            md.digest(cert).joinToString(":") { "%02X".format(it) }
        }.getOrDefault("Unavailable")
    }
}
