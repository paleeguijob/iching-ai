package com.iching.ai

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end Compose UI tests covering first-launch onboarding, Navigation 3 multi-backstack
 * tab switching, detail push/pop, and TextField2 input across Library and I Ching screens.
 */
@RunWith(AndroidJUnit4::class)
class AppNavigationUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun hasAnyText(vararg labels: String): SemanticsMatcher =
        labels.map { hasText(it) }.reduce { acc, next -> acc or next }

    private fun hasNode(matcher: SemanticsMatcher): Boolean =
        rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitForNode(matcher: SemanticsMatcher, timeoutMillis: Long = 15_000) {
        rule.waitUntil(timeoutMillis) { hasNode(matcher) }
    }

    /**
     * Completes first-launch language pick / onboarding when running on a fresh install,
     * then waits until the 4-tab Navigation 3 bar is visible.
     */
    private fun ensureOnHomeTabs() {
        val homeTabs = hasAnyText("หน้าแรก", "Home")
        val langPick = hasText("ภาษาไทย")
        val skipOnboarding = hasAnyText("ข้าม", "Skip")
        val acceptOnboarding = hasAnyText("รับทราบและเริ่มต้น", "I understand, begin")

        rule.waitUntil(15_000) {
            hasNode(homeTabs) || hasNode(langPick) || hasNode(skipOnboarding) || hasNode(acceptOnboarding)
        }

        if (!hasNode(homeTabs) && hasNode(langPick)) {
            rule.onAllNodes(langPick, useUnmergedTree = true).onFirst().performClick()
            rule.waitUntil(10_000) {
                hasNode(homeTabs) || hasNode(skipOnboarding) || hasNode(acceptOnboarding)
            }
        }
        if (!hasNode(homeTabs) && hasNode(skipOnboarding)) {
            rule.onAllNodes(skipOnboarding, useUnmergedTree = true).onFirst().performClick()
            waitForNode(acceptOnboarding, timeoutMillis = 10_000)
        }
        if (!hasNode(homeTabs) && hasNode(acceptOnboarding)) {
            rule.onAllNodes(acceptOnboarding, useUnmergedTree = true).onFirst().performClick()
        }

        waitForNode(hasAnyText("หน้าแรก", "Home"))
        waitForNode(hasAnyText("คัมภีร์", "Library"))
        waitForNode(hasAnyText("บันทึกชะตา", "Journal"))
        waitForNode(hasAnyText("อื่นๆ", "More"))
    }

    @Test
    fun switchAcrossAllFourTabsAndSearchLibrary() {
        ensureOnHomeTabs()

        // Home -> Library tab
        rule.onAllNodes(hasAnyText("คัมภีร์", "Library"), useUnmergedTree = true).onFirst().performClick()
        waitForNode(hasSetTextAction())

        // Type into TextField2 search bar in Library
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("1")

        // Library -> Journal tab
        rule.onAllNodes(hasAnyText("บันทึกชะตา", "Journal"), useUnmergedTree = true).onFirst().performClick()
        waitForNode(hasAnyText("บันทึกชะตา", "Journal"))

        // Journal -> More (Settings) tab
        rule.onAllNodes(hasAnyText("อื่นๆ", "More"), useUnmergedTree = true).onFirst().performClick()
        waitForNode(hasAnyText("ธีม", "Theme"))

        // More -> Back to Home tab
        rule.onAllNodes(hasAnyText("หน้าแรก", "Home"), useUnmergedTree = true).onFirst().performClick()
        waitForNode(hasAnyText("อี้จิง", "I Ching"))
    }

    @Test
    fun openIChingScreenTypeQuestionAndNavigateBack() {
        ensureOnHomeTabs()

        // Open I Ching screen from the Home card tagline
        val ichingCard = hasAnyText(
            "โยนเหรียญ ๖ ครั้ง\nฟังคำชี้แนะจากนักพรต",
            "Toss the coins six times,\nhear the hermit's guidance",
        )
        waitForNode(ichingCard)
        rule.onAllNodes(ichingCard, useUnmergedTree = true).onFirst().performClick()
        waitForNode(hasSetTextAction())

        // Type into TextField2 AskField
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("career")

        // System back returns cleanly to Home with tab bar visible again
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        val returned = runCatching {
            waitForNode(hasAnyText("คัมภีร์", "Library"), timeoutMillis = 4_000)
            true
        }.getOrDefault(false)
        if (!returned) {
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
            waitForNode(hasAnyText("คัมภีร์", "Library"), timeoutMillis = 10_000)
        }
    }
}
