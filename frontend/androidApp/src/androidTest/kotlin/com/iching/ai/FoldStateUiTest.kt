package com.iching.ai

import android.view.KeyEvent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What must still be there after Android rebuilds the Activity, which folding and unfolding does.
 * The Siam Si tests need the server to have switched it on (or the app already onboarded with it on); they are
 * skipped otherwise.
 */
@RunWith(AndroidJUnit4::class)
class FoldStateUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun anyText(vararg labels: String): SemanticsMatcher = labels.map { hasText(it) }.reduce { a, b -> a or b }

    private fun has(matcher: SemanticsMatcher) = rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitFor(matcher: SemanticsMatcher, millis: Long = 15_000) = rule.waitUntil(millis) { has(matcher) }

    private fun click(matcher: SemanticsMatcher) = rule.onAllNodes(matcher, useUnmergedTree = true).onFirst().performClick()

    private val homeTab = anyText("หน้าแรก", "Home")

    @Before
    fun reachHome() {
        val language = hasText("ภาษาไทย")
        val skip = anyText("ข้าม", "Skip")
        val accept = anyText("รับทราบและเริ่มต้น", "I understand, begin")
        rule.waitUntil(20_000) { has(homeTab) || has(language) || has(skip) || has(accept) }
        if (has(homeTab)) return
        if (has(language)) {
            click(language)
            waitFor(skip or accept)
        }
        if (has(skip)) {
            click(skip)
            waitFor(accept)
        }
        click(accept)
        waitFor(homeTab)
    }

    private val guanyin = hasText("เซียมซีเจ้าแม่กวนอิม", substring = true)
    private val jiazi = hasText("เซียมซีหกสิบกะจื๊อ", substring = true)

    private fun openSiamSi(set: SemanticsMatcher) {
        // The card is one button; its name may also be a plain heading elsewhere.
        val card = hasContentDescription("เซียมซี.", substring = true)
        assumeTrue("Siam Si is switched off here", runCatching { waitFor(card, 8_000) }.isSuccess)
        rule.onNode(card).performClick()
        waitFor(set)
        rule.onNode(set and isSelectable()).performScrollTo().performClick()
        waitForSelected(set)
    }

    private fun waitForSelected(set: SemanticsMatcher) =
        rule.waitUntil(10_000) { rule.onAllNodes(set and isSelected()).fetchSemanticsNodes().isNotEmpty() }

    private fun recreate() = rule.activityRule.scenario.recreate()

    @Test
    fun pickedSiamSiSetSurvivesRecreation() {
        openSiamSi(jiazi)
        recreate()
        waitForSelected(jiazi)
    }

    @Test
    fun prayerSurvivesRecreation() {
        openSiamSi(jiazi)
        click(hasText("เริ่มเสี่ยงเซียมซี"))
        val pray = hasText("อธิษฐานแล้ว เริ่มเขย่า")
        waitFor(pray)
        recreate()
        waitFor(pray)
    }

    @Test
    fun leaveDialogSurvivesRecreation() {
        openSiamSi(guanyin)
        click(hasText("เริ่มเสี่ยงเซียมซี"))
        val pray = hasText("อธิษฐานแล้ว เริ่มเขย่า")
        waitFor(pray)
        click(pray)
        // Leaving costs nothing until a stick has fallen.
        val shake = hasText("แตะเพื่อเขย่า")
        waitFor(shake)
        click(shake)
        waitFor(hasText("เสี่ยงไม้ปัวยืนยัน"))
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        val leave = hasText("ยังเสี่ยงไม่จบ", substring = true)
        waitFor(leave)
        recreate()
        waitFor(leave)
    }
}
