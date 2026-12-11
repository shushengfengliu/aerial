package app.orchard.tv.apps

import android.content.Context
import android.os.Environment
import android.util.Log
import java.io.File

/**
 * Copies an installed app's own package into the TV's Download/Aerial, the folder the phone page
 * lists, so firmware apps that cannot be downloaded anywhere else can be carried off the TV.
 *
 * Nothing about the app changes: no uninstall, no permission, just a copy of the APK it was
 * installed from. System apps are readable, which is the point — this is how a stock remote or a
 * firmware tool gets kept after the box it came on dies.
 */
object AppExtract {
    private const val TAG = "AppExtract"

    /**
     * The folder the phone page lists files from; PhoneServer writes uploads here too.
     *
     * The card's Download/Aerial while a card is in and writable, the app's own storage otherwise:
     * on these TVs the card is the only shared storage, and a card that is pulled or has gone
     * read-only would otherwise take the page's whole file list with it.
     */
    fun downloadsDir(context: Context): File {
        val card = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Aerial")
        if (writable(card)) return card
        return File(context.filesDir, "downloads").also { writable(it) }
    }

    private fun writable(dir: File): Boolean = runCatching {
        (dir.isDirectory || dir.mkdirs()) && dir.canWrite()
    }.getOrDefault(false)

    /**
     * Writes [pkg]'s APK into that folder and answers the name it took, or null when the package
     * keeps no readable APK (a split install, or one the firmware holds back).
     */
    fun toDownloads(context: Context, pkg: String): String? = runCatching {
        val pm = context.packageManager
        val info = pm.getApplicationInfo(pkg, 0)
        val from = File(info.sourceDir)
        if (!from.isFile || from.length() <= 0L) return null
        val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(pkg)
        val version = runCatching { pm.getPackageInfo(pkg, 0).versionName }.getOrNull()
        val dir = downloadsDir(context)
        // Room for the copy with a margin, so a big package cannot fill the folder the rest of
        // the page writes to.
        if (from.length() > dir.usableSpace - 8L * 1024 * 1024) return null
        var target = File(dir, fileName(label, version))
        var n = 2
        // Same name and same size is the same package: replace it. A different one keeps both.
        while (target.exists() && target.length() != from.length()) {
            target = File(dir, fileName("$label ($n)", version))
            n++
        }
        from.inputStream().use { input ->
            target.outputStream().use { out -> input.copyTo(out, 256 * 1024) }
        }
        target.name
    }.getOrElse {
        Log.w(TAG, "no copy of $pkg", it)
        null
    }

    /** [label]-[version].apk, with the characters a FAT folder or a browser would trip over out. */
    private fun fileName(label: String, version: String?): String {
        fun clean(s: String) = s.replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]"), "_").trim()
        val name = clean(label).take(60).ifEmpty { "app" }
        val v = version?.let { clean(it) }?.takeIf { it.isNotEmpty() }?.let { "-$it" } ?: ""
        return "$name$v.apk"
    }
}
