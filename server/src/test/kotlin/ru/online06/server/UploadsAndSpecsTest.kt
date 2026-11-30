package ru.online06.server

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UploadsAndSpecsTest {

    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3)
    private val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    private fun store() = UploadStore(File.createTempFile("upl", "").let { it.delete(); it })

    @Test fun savesImagesAndServesThemBack() {
        val s = store()
        val url = s.save(jpeg)
        assertNotNull(url)
        assertTrue(UploadStore.isUploadPath(url))
        assertTrue(url.endsWith(".jpg"))
        val f = s.file(url.removePrefix(UploadStore.PREFIX))
        assertNotNull(f)
        assertEquals(jpeg.toList(), f.readBytes().toList())
        assertTrue(s.save(png)!!.endsWith(".png"))
    }

    @Test fun rejectsNonImagesAndSvg() {
        val s = store()
        assertNull(s.save("<svg onload=alert(1)>".toByteArray()))
        assertNull(s.save("<?php echo 1;".toByteArray()))
        assertNull(s.save(ByteArray(0)))
    }

    @Test fun cannotEscapeFolder() {
        val s = store()
        assertNull(s.file("../etc/passwd"))
        assertNull(s.file("..%2f..%2fetc"))
        assertNull(s.file("a.jpg"))
        assertFalse(UploadStore.isUploadPath("/uploads/../x.jpg"))
        assertFalse(UploadStore.isUploadPath("/uploads/abc.svg"))
    }

    @Test fun absoluteUrls() {
        assertEquals("https://online06.ru/uploads/a.jpg", UploadStore.absolute("/uploads/a.jpg", "https://online06.ru"))
        assertEquals("https://x.ru/a.jpg", UploadStore.absolute("https://x.ru/a.jpg", "https://online06.ru"))
    }

    @Test fun imagesAcceptUploadsAndLinksOnly() {
        val s = store()
        val up = s.save(jpeg)!!
        assertTrue(Validation.parseImages("$up\nhttps://x.ru/a.jpg").second.isEmpty())
        assertFalse(Validation.parseImages("javascript:alert(1)").second.isEmpty())
        assertFalse(Validation.parseImages("/uploads/evil.php").second.isEmpty())
    }

    @Test fun specsAreFreeForm() {
        val text = "Основные характеристики\n" +
            "• Основные камеры (Leica):\n" +
            "• 50 Мп — основной модуль (23 мм, OIS)\n" +
            "Аккумулятор: 5240 мА·ч: проводная 90 Вт\n" +
            "\n   \n- Вес: 191 г"
        val (specs, errors) = Validation.parseSpecs(text)
        assertTrue(errors.isEmpty())
        assertEquals(5, specs.size)
        assertEquals("", specs["Основные характеристики"])
        assertEquals("", specs["Основные камеры (Leica)"])
        assertEquals("", specs["50 Мп — основной модуль (23 мм, OIS)"])
        assertEquals("5240 мА·ч: проводная 90 Вт", specs["Аккумулятор"])
        assertEquals("191 г", specs["Вес"])
        assertEquals(text.lines().filter { it.isNotBlank() }.size, specs.size)
    }

    @Test fun duplicateSpecLinesAreKept() {
        val (specs, _) = Validation.parseSpecs("Цвет: чёрный\nЦвет: белый")
        assertEquals(2, specs.size)
    }
}
