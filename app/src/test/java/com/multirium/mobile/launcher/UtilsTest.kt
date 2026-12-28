package com.multirium.mobile.launcher

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UtilsTest {
    @Rule
    @JvmField
    val temporaryFolder = TemporaryFolder()

    @Test
    fun newCacheRequiresSettingsFile() {
        val root = temporaryFolder.newFolder()
        writeFile(root, "models/imglist.dat")

        assertTrue(Utils.hasNewCache(root))
        assertFalse(Utils.isGameInstalledAt(root))

        writeFile(root, "SAMP/settings.ini")
        assertTrue(Utils.isGameInstalledAt(root))
    }

    @Test
    fun legacyCacheRequiresEveryDirectoryAndSettings() {
        val root = temporaryFolder.newFolder()
        listOf("anim", "audio", "data", "models", "texdb").forEach {
            File(root, it).mkdirs()
        }
        writeFile(root, "SAMP/settings.ini")

        assertTrue(Utils.isGameInstalledAt(root))

        File(root, "texdb").deleteRecursively()
        assertFalse(Utils.isGameInstalledAt(root))
    }

    private fun writeFile(root: File, path: String) {
        val file = File(root, path)
        file.parentFile?.mkdirs()
        file.writeText("")
    }
}
