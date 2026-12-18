package com.familytree.app.data

import android.net.Uri
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhotoStoreTest {
    @Test
    fun importCopiesIntoAppPrivateStorageAndDeleteRemovesIt() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val source = File(context.cacheDir, "picked-photo.png")
        val bytes = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4,
        )
        source.writeBytes(bytes)

        val store = PhotoStore(context)
        val path = store.importFromUri(Uri.fromFile(source))
        assertNotNull(path)
        val imported = File(path!!)
        assertTrue(imported.exists())
        assertTrue(imported.absolutePath.startsWith(context.filesDir.absolutePath))
        assertArrayEquals(bytes, imported.readBytes())

        store.delete(path)
        assertFalse(imported.exists())
    }
}
