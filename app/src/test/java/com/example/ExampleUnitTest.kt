package com.example

import com.example.data.engine.FileSecurityValidator
import com.example.data.engine.TextCaseMode
import com.example.data.engine.TextUtilityEngine
import com.example.data.model.ToolCatalog
import com.example.data.model.ToolCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `tool catalog contains all 32 expected tools across 4 categories`() {
        val all = ToolCatalog.allTools
        assertEquals(32, all.size)
        assertEquals(32, all.map { it.id }.toSet().size)
        assertEquals(11, all.count { it.category == ToolCategory.PDF })
        assertEquals(7, all.count { it.category == ToolCategory.IMAGE })
        assertEquals(7, all.count { it.category == ToolCategory.TEXT })
        assertEquals(7, all.count { it.category == ToolCategory.AI })
        assertNotNull(ToolCatalog.findById("pdf_to_word"))
        assertNotNull(ToolCatalog.findById("background_remover"))
        assertNotNull(ToolCatalog.findById("qr_generator"))
        assertNotNull(ToolCatalog.findById("ai_pdf_summarizer"))
    }

    @Test
    fun `text utility engine accurately analyzes cases cleans whitespace and generates passwords`() {
        val stats = TextUtilityEngine.analyzeText("Hello world!\n\nDocument convert free rocks.")
        assertEquals(6, stats.words)
        assertEquals(2, stats.sentences)
        assertEquals(2, stats.paragraphs)

        assertEquals("HELLO", TextUtilityEngine.convertCase("hello", TextCaseMode.UPPER))
        assertEquals("helloWorld", TextUtilityEngine.convertCase("hello world", TextCaseMode.CAMEL))
        assertEquals("hello_world", TextUtilityEngine.convertCase("Hello World", TextCaseMode.SNAKE))
        assertEquals("hello-world", TextUtilityEngine.convertCase("Hello World", TextCaseMode.KEBAB))

        val cleaned = TextUtilityEngine.removeExtraSpaces("  alpha   beta \n\n  gamma  ")
        assertEquals("alpha beta\ngamma", cleaned)

        val pass = TextUtilityEngine.generateSecurePassword(length = 20, excludeAmbiguous = true)
        assertEquals(20, pass.password.length)
        assertFalse(pass.password.contains('0'))
        assertFalse(pass.password.contains('O'))
        assertTrue(pass.entropyBits >= 70)
    }

    @Test
    fun `file security validator sanitizes traversal paths and formats sizes`() {
        val sanitized = FileSecurityValidator.sanitizeFileName("../../etc/passwd?bad*.pdf")
        assertFalse(sanitized.contains(".."))
        assertFalse(sanitized.contains("/"))
        assertTrue(sanitized.endsWith(".pdf"))

        assertEquals("512 B", FileSecurityValidator.formatBytes(512))
        assertTrue(FileSecurityValidator.formatBytes(2048).contains("KB"))
        assertTrue(FileSecurityValidator.formatBytes(3 * 1024 * 1024).contains("MB"))
    }
}
