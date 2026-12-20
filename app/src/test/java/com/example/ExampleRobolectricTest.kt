package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.FileSecurityValidator
import com.example.data.engine.TextCaseMode
import com.example.data.engine.TextUtilityEngine
import com.example.data.model.ToolCatalog
import com.example.data.model.ToolCategory
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.ToolsDirectoryScreen
import com.example.ui.theme.DocConvertTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `app_name matches Document Convert`() {
        assertEquals("Document Convert", context.getString(R.string.app_name))
    }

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
    fun `text utility engine accurately analyzes cases cleans whitespace and builds qr and passwords`() {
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

        val qr = TextUtilityEngine.generateQrBitmap("https://documentconvertfree.blogspot.com", sizePx = 128)
        assertEquals(128, qr.width)
        assertEquals(128, qr.height)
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

    @Test
    fun `auth landing screen displays brand and triggers google sign in and legal`() {
        var signInClicked = false
        var legalClicked = false
        composeRule.setContent {
            DocConvertTheme {
                AuthLandingScreen(
                    isSigningIn = false,
                    authError = null,
                    onGoogleSignInClick = { signInClicked = true },
                    onOpenLegalClick = { legalClicked = true }
                )
            }
        }
        composeRule.onNodeWithText("DOCUMENT CONVERT FREE").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performClick()
        assertTrue(signInClicked)

        composeRule.onNodeWithTag("open_legal_preauth_button").performClick()
        assertTrue(legalClicked)
    }

    @Test
    fun `tools directory filters by category and search query`() {
        var openedId = ""
        composeRule.setContent {
            DocConvertTheme {
                ToolsDirectoryScreen(
                    toolConfigs = emptyMap(),
                    reducedMotion = true,
                    onSelectTool = { openedId = it.id }
                )
            }
        }
        composeRule.onNodeWithTag("tools_search_input").performTextInput("QR")
        composeRule.onNodeWithTag("tool_card_qr_generator").assertIsDisplayed()
        composeRule.onNodeWithTag("tool_card_qr_generator").performClick()
        assertEquals("qr_generator", openedId)
    }
}
