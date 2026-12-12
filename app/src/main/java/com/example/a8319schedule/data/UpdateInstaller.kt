package com.example.a8319schedule.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.a8319schedule.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

object UpdateInstaller {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun download(
        context: Context,
        url: String,
        version: String,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeVersion = version.replace(Regex("[^0-9A-Za-z._-]"), "_")
        val flavor = BuildConfig.FLAVOR.ifBlank { "standard" }
        val target = File(directory, "update-$safeVersion-$flavor.apk")
        target.delete()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "JXUST-Schedule/${AppVersion.CURRENT}")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("下载失败：HTTP ${response.code}")
            }
            val body = response.body ?: throw IOException("下载内容为空")
            val total = body.contentLength()
            var written = 0L
            var lastPercent = -1

            body.byteStream().use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        written += read
                        if (total > 0) {
                            val percent = ((written * 100) / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent / 100f)
                            }
                        }
                    }
                }
            }

            if (written == 0L) {
                target.delete()
                throw IOException("下载内容为空")
            }
            onProgress(1f)
        }
        target
    }

    fun verifyApk(context: Context, file: File): String? {
        if (!file.exists() || file.length() < 100_000L) return "安装包下载不完整"
        FileInputStream(file).use { input ->
            val header = ByteArray(4)
            if (input.read(header) != 4 ||
                header[0] != 'P'.code.toByte() ||
                header[1] != 'K'.code.toByte()
            ) {
                return "下载内容不是有效的 APK"
            }
        }

        @Suppress("DEPRECATION")
        val legacySignatureFlag = PackageManager.GET_SIGNATURES
        val flags = if (Build.VERSION.SDK_INT >= 28) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            legacySignatureFlag
        }
        val archive = context.packageManager
            .getPackageArchiveInfo(file.absolutePath, flags)
            ?: return "无法解析安装包"
        if (archive.packageName != context.packageName) {
            return "安装包包名与当前应用不一致"
        }

        val remoteSignatures = signatureDigests(archive)
        val localSignatures = runCatching {
            signatureDigests(
                context.packageManager.getPackageInfo(context.packageName, flags)
            )
        }.getOrDefault(emptySet())
        if (remoteSignatures.isEmpty() || localSignatures.isEmpty()) {
            return "无法校验安装包签名"
        }
        if (remoteSignatures.intersect(localSignatures).isEmpty()) {
            return "安装包签名与当前应用不一致"
        }
        return null
    }

    fun hasInstallPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return context.packageManager.canRequestPackageInstalls()
    }

    fun install(context: Context, file: File): Boolean {
        if (!hasInstallPermission(context)) {
            openInstallPermissionSettings(context)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("update_apk", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun signatureDigests(info: PackageInfo): Set<String> {
        if (Build.VERSION.SDK_INT >= 28) {
            val signingInfo = info.signingInfo ?: return emptySet()
            val signatures = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
            return signatures.map { sha256(it.toByteArray()) }.toSet()
        }
        @Suppress("DEPRECATION")
        val signatures = info.signatures ?: return emptySet()
        return signatures.map { sha256(it.toByteArray()) }.toSet()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
