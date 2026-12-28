package com.multirium.mobile.launcher

import java.io.File
import android.content.Context
import android.util.Log

object Utils {
    // Match the native mode marker; use exact names first, then an unambiguous ASCII-insensitive match.
    private fun child(parent: File, name: String): File? {
        val direct = File(parent, name)
        if (direct.exists()) return direct
        return parent.listFiles()?.filter { it.name.equals(name, ignoreCase = true) }?.singleOrNull()
    }

    @JvmStatic
    fun hasNewCache(root: File?): Boolean {
        if (root == null) return false
        val models = child(root, "models") ?: return false
        return models.isDirectory && child(models, "imglist.dat")?.isFile == true
    }

    @JvmStatic
    fun prepareClientSettings(context: Context): Boolean =
        prepareClientSettingsAt(context, context.getExternalFilesDir(null))

    @JvmStatic
    fun prepareClientSettingsAt(context: Context, root: File?): Boolean {
        if (root == null) {
            Log.e("BREVO_CACHE", "App game-data directory is unavailable")
            return false
        }
        try {
            val dir = File(root, "SAMP")
            if (!dir.exists() && !dir.mkdirs()) {
                throw java.io.IOException("Cannot create SAMP settings directory")
            }
            val ini = File(dir, "settings.ini")
            if (!ini.exists()) {
                context.assets.open("settings.ini").use { input -> ini.outputStream().use { input.copyTo(it) } }
            }
            return ini.isFile
        } catch (e: Exception) {
            Log.e("BREVO_CACHE", "Cannot prepare game settings", e)
            return false
        }
    }

    @JvmStatic
    val isGameInstalled: Boolean
        get() {
            val str: String = Config.GAME_PATH ?: return false
            return isGameInstalledAt(File(str))
        }

    @JvmStatic
    fun isGameInstalledAt(root: File?): Boolean {
        if (root == null) return false
        val settings = child(root, "SAMP")?.let { child(it, "settings.ini") }
        if (settings?.isFile != true) return false
        if (hasNewCache(root)) return true
        return listOf("anim", "audio", "data", "models", "texdb")
            .all { child(root, it)?.isDirectory == true }
    }
}