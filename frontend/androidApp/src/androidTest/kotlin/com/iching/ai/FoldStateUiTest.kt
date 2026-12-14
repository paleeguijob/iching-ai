package com.iching.ai

import android.app.Activity
import android.os.ParcelFileDescriptor
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.After
import org.junit.Assert.assertTrue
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
        awaitInFront { true }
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

    private fun shell(command: String): String {
        val out = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(out).bufferedReader().use { it.readText() }
    }

    private var folded = false

    /** Puts the device in [state] ("CLOSED", "HALF_OPENED" or "OPENED"); the test is skipped on a phone that does not fold. */
    private fun fold(state: String) {
        val id = Regex("identifier=(\\d+), name='$state'").find(shell("cmd device_state print-states"))?.groupValues?.get(1)
        assumeTrue("This device does not fold", id != null)
        folded = true
        shell("cmd device_state state $id")
        awaitInFront { (it.resources.configuration.screenWidthDp < 600) == (state == "CLOSED") }
    }

    /** Waits for the app to be in front, focused (a key sent before that is lost) and [ready]. Folding may put the device to sleep a moment later, so keep waking it. */
    private fun awaitInFront(ready: (Activity) -> Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        repeat(30) {
            shell("input keyevent KEYCODE_WAKEUP")
            shell("wm dismiss-keyguard")
            var inFront = false
            instrumentation.runOnMainSync {
                inFront = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).any { it is MainActivity && it.hasWindowFocus() && ready(it) }
            }
            if (inFront) return
            Thread.sleep(500)
        }
        error("The app did not come back to the front")
    }

    private fun widthDp(): Int {
        var width = 0
        rule.activityRule.scenario.onActivity { width = it.resources.configuration.screenWidthDp }
        return width
    }

    private var resized = false

    /** Makes the folded screen as low as a closed iPhone Duo's. */
    private fun lowScreen(heightDp: Int) {
        resized = true
        val now = Regex("density: (\\d+)").findAll(shell("wm density")).last().groupValues[1].toInt()
        var height = 0
        rule.activityRule.scenario.onActivity { height = it.resources.configuration.screenHeightDp }
        shell("wm density ${now * height / heightDp}")
        awaitInFront { it.resources.configuration.screenHeightDp <= heightDp + 8 }
    }

    @After
    fun unfoldAgain() {
        if (resized) shell("wm density reset")
        if (!folded) return
        shell("cmd device_state state reset")
        awaitInFront { true }
    }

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
        back()
        val leave = hasText("ยังเสี่ยงไม่จบ", substring = true)
        waitFor(leave)
        recreate()
        waitFor(leave)
    }

    private val questionBox = hasSetTextAction()

    private fun openIChing() {
        val card = hasContentDescription("อี้จิง.", substring = true)
        waitFor(card)
        rule.onNode(card).performClick()
        waitFor(questionBox)
    }

    @Test
    fun typedQuestionSurvivesFoldingBothWays() {
        fold("OPENED")
        openIChing()
        rule.onNode(questionBox).performTextInput("career")
        val topic = hasText("การงาน") and isSelectable()
        rule.onNode(topic).performClick()
        val kept = { has(questionBox and hasText("career")) && rule.onAllNodes(topic and isSelected()).fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(5_000) { kept() }
        fold("CLOSED")
        rule.waitUntil(10_000) { kept() }
        fold("OPENED")
        rule.waitUntil(10_000) { kept() }
    }

    @Test
    fun openIChingShowsCoinsAndQuestionBoxSideBySide() {
        fold("OPENED")
        openIChing()
        val coins = rule.onNode(hasContentDescription("เริ่มเสี่ยงทาย")).getBoundsInRoot()
        val box = rule.onNode(questionBox).getBoundsInRoot()
        val middle = (widthDp() / 2).dp
        assertTrue("coins $coins, middle $middle, box $box", coins.right <= middle && middle <= box.left)
    }

    private fun openToss() {
        openIChing()
        click(hasText("เริ่มเสี่ยงทาย"))
        val pray = hasText("อธิษฐานแล้ว เริ่มโยนเหรียญ")
        waitFor(pray)
        click(pray)
        waitFor(hasText("โยนเหรียญ"))
    }

    @Test
    fun coinsAndHexagramStandSideBySideAndTheCastLineSurvivesFolding() {
        fold("OPENED")
        openToss()
        click(hasText("โยนเหรียญ"))
        val next = hasText("โยนครั้งต่อไป")
        val one = hasText("๑ / ๖")
        waitFor(next)
        waitFor(one)
        val middle = (widthDp() / 2).dp
        val progress = rule.onNode(one, useUnmergedTree = true).getBoundsInRoot()
        val button = rule.onNode(next, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("progress $progress, middle $middle, button $button", progress.right <= middle && middle <= button.left)
        fold("CLOSED")
        waitFor(one, 10_000)
        fold("OPENED")
        waitFor(one, 10_000)
        assertTrue("folding must not throw again", !has(hasText("๒ / ๖")))
    }

    @Test
    fun tossButtonsAreWholeOnALowScreen() {
        fold("CLOSED")
        lowScreen(660)
        openToss()
        val toss = rule.onNode(hasText("โยนเหรียญ") and hasClickAction()).getBoundsInRoot()
        val rest = rule.onNode(hasText("โยนต่อเนื่องจนครบ") and hasClickAction()).getBoundsInRoot()
        val card = rule.onNode(hasText("กวาของท่าน", substring = true), useUnmergedTree = true).getBoundsInRoot()
        assertTrue("toss $toss, rest $rest", toss.height >= 48.dp && rest.height >= 40.dp && rest.top >= toss.bottom)
        assertTrue("card $card, toss $toss", card.bottom < toss.top)
    }

    /** Needs a server that answers; skipped where no reading arrives. */
    @Test
    fun theCardStandsBesideTheReadingAndThePhoneRemembersWhichWasOpen() {
        fold("OPENED")
        openToss()
        click(hasText("โยนต่อเนื่องจนครบ"))
        val save = hasText("บันทึกรูป")
        val done = hasText("กลับหน้าแรก")
        assumeTrue("No reading arrived", runCatching { waitFor(done, 90_000) }.isSuccess)
        waitFor(save)
        val full = hasText("ดูคำทำนายฉบับเต็ม")
        val judgment = hasText("คำตัดสิน")
        val middle = (widthDp() / 2).dp
        val card = rule.onAllNodes(save, useUnmergedTree = true).onFirst().getBoundsInRoot()
        // It may be scrolled out of view, which empties its bounds but not its position.
        val text = (rule.onNode(done, useUnmergedTree = true).fetchSemanticsNode().positionInRoot.x / rule.density.density).dp
        assertTrue("card $card, middle $middle, text $text", card.right <= middle && middle <= text)
        assertTrue("both are in view, so no button between them", !has(full))
        // Unfolded from the start, the phone folds onto the card; the full text, once opened, is what it folds back to.
        fold("CLOSED")
        waitOnScreen(full)
        click(full)
        val shareCard = hasText("แชร์การ์ดคำทำนาย")
        waitOnScreen(judgment)
        fold("OPENED")
        rule.waitUntil(10_000) { onScreen(save) && onScreen(judgment) && !has(full) && !has(shareCard) }
        fold("CLOSED")
        waitOnScreen(judgment)
        assertTrue("the full text is in front", !onScreen(full))
        back()
        waitOnScreen(full)
        assertTrue("back uncovers the card, it does not ask", !has(hasText("ปิดหน้าคำทำนาย?")))
    }

    @Test
    fun siamSiDrawStepSurvivesFolding() {
        fold("OPENED")
        openSiamSi(guanyin)
        click(hasText("เริ่มเสี่ยงเซียมซี"))
        val pray = hasText("อธิษฐานแล้ว เริ่มเขย่า")
        waitFor(pray)
        click(pray)
        val shake = hasText("แตะเพื่อเขย่า")
        waitFor(shake)
        click(shake)
        val confirm = hasText("เสี่ยงไม้ปัวยืนยัน")
        waitFor(confirm)
        val number = hasContentDescription("ได้ไม้หมายเลข", substring = true)
        val drawn = rule.onNode(number, useUnmergedTree = true).fetchSemanticsNode()
        val label = drawn.config[SemanticsProperties.ContentDescription].single()
        val middle = (widthDp() / 2).dp
        val stick = rule.onNode(number, useUnmergedTree = true).getBoundsInRoot()
        val button = rule.onNode(confirm, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("stick $stick, middle $middle, button $button", stick.right <= middle && middle <= button.left)
        for (state in listOf("CLOSED", "OPENED")) {
            fold(state)
            waitFor(confirm)
            assertTrue("the same stick after $state", has(hasContentDescription(label)))
        }
    }

    private val howToCast = hasText("วิธีเสี่ยงทาย")

    /** Opens More > About the app. */
    private fun openAbout() {
        click(hasText("อื่นๆ"))
        val about = hasText("เกี่ยวกับแอป")
        waitFor(about)
        rule.onAllNodes(about).onFirst().performScrollTo().performClick()
        waitFor(howToCast)
        rule.waitForIdle()
    }

    private fun bounds(matcher: SemanticsMatcher) = rule.onAllNodes(matcher, useUnmergedTree = true).onFirst().getBoundsInRoot()

    @Test
    fun settingsSubPageStaysBesideTheProfileAndSurvivesFolding() {
        fold("OPENED")
        click(hasText("อื่นๆ"))
        val profile = hasText("ยังไม่เชื่อมบัญชี")
        assumeTrue("Signed in here", runCatching { waitFor(profile, 5_000) }.isSuccess)
        openAbout()
        val middle = (widthDp() / 2).dp
        assertTrue("the profile stays", has(profile))
        assertTrue("profile ${bounds(profile)}", bounds(profile).right <= middle)
        assertTrue("sub-page ${bounds(howToCast)}", bounds(howToCast).left >= middle)
        for (state in listOf("CLOSED", "OPENED")) {
            fold(state)
            waitFor(howToCast)
        }
        back()
        rule.waitUntil(5_000) { !has(howToCast) }
        assertTrue("back leads to the list", has(profile))
    }

    @Test
    fun guideStepSurvivesFolding() {
        fold("OPENED")
        openAbout()
        click(howToCast)
        val next = hasText("ถัดไป")
        waitFor(next)
        click(next)
        val second = hasContentDescription("หน้า ๒ จาก ๓")
        val title = hasText("โยนเหรียญหกครั้ง")
        waitFor(second)
        waitOnScreen(title)
        val middle = (widthDp() / 2).dp
        assertTrue("title ${bounds(title)}", bounds(title).left >= middle)
        for (state in listOf("CLOSED", "OPENED")) {
            fold(state)
            waitFor(second)
            waitOnScreen(title)
        }
        back()
        waitFor(hasContentDescription("หน้า ๑ จาก ๓"))
    }

    private val firstHexagram = hasText("กวาที่ ๑")
    private val thirdHexagram = hasText("กวาที่ ๓")
    private val librarySearch = hasText("ค้นหาด้วยชื่อ เลข หรือความหมาย")

    private fun openLibrary() {
        click(hasText("คัมภีร์"))
        waitFor(librarySearch)
    }

    private fun back() = InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)

    @Test
    fun libraryShowsTheFirstHexagramUntilOneIsChosen() {
        fold("OPENED")
        openLibrary()
        waitFor(firstHexagram)
        fold("CLOSED")
        waitFor(librarySearch)
        assertTrue("nothing was chosen, so the phone shows the list", !has(firstHexagram))
    }

    @Test
    fun chosenHexagramFollowsTheFold() {
        fold("OPENED")
        openLibrary()
        waitFor(firstHexagram)
        click(hasText("屯", substring = true))
        waitFor(thirdHexagram)
        assertTrue("the list stays beside it", has(librarySearch))
        fold("CLOSED")
        waitFor(thirdHexagram)
        rule.waitUntil(10_000) { !has(librarySearch) }
        back()
        waitFor(librarySearch)
        rule.waitUntil(10_000) { !has(thirdHexagram) }
    }

    @Test
    fun searchingAwayTheChoiceFallsBackToTheFirstResult() {
        fold("OPENED")
        openLibrary()
        waitFor(firstHexagram)
        click(hasText("屯", substring = true))
        waitFor(thirdHexagram)
        rule.onNode(hasSetTextAction()).performTextInput("1")
        waitFor(firstHexagram)
        rule.waitUntil(10_000) { !has(thirdHexagram) }
        // The choice is gone for good: the phone folds onto the results.
        fold("CLOSED")
        waitFor(hasSetTextAction() and hasText("1"))
        assertTrue(!has(firstHexagram))
    }

    /** The phone keeps the card and the full text both composed, the hidden one beyond the window's side. */
    private fun onScreen(matcher: SemanticsMatcher): Boolean {
        val widthPx = widthDp() * rule.density.density
        return rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes()
            .any { it.positionInRoot.x >= 0 && it.positionInRoot.x < widthPx }
    }

    private fun waitOnScreen(matcher: SemanticsMatcher) = rule.waitUntil(15_000) { onScreen(matcher) }
}
