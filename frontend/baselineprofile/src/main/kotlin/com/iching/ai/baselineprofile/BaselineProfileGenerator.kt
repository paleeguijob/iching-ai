package com.iching.ai.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates a Baseline Profile covering the core user journeys:
 * cold start -> Home -> switching tabs (Library, Journal, Settings) -> scrolling lists.
 *
 * Run on an API 33+ device or emulator with:
 * `./gradlew :androidApp:generateReleaseBaselineProfile`
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(
            packageName = "com.iching.ai",
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            device.waitForIdle()

            // Exercise the bottom navigation tabs and scrolling when past first-launch onboarding.
            val tabLabels = listOf(
                listOf("คัมภีร์", "Library"),
                listOf("บันทึก", "Journal"),
                listOf("เพิ่มเติม", "More"),
                listOf("เสี่ยงทาย", "Ask"),
            )
            for (candidates in tabLabels) {
                val tab = candidates.firstNotNullOfOrNull { label ->
                    device.wait(Until.findObject(By.text(label)), 1_500)
                } ?: continue
                tab.click()
                device.waitForIdle()
                // Scroll the first scrollable list on Library / Journal tabs.
                device.findObject(By.scrollable(true))?.let { scrollable ->
                    scrollable.setGestureMargin(device.displayWidth / 5)
                    scrollable.fling(Direction.DOWN)
                    device.waitForIdle()
                    scrollable.fling(Direction.UP)
                    device.waitForIdle()
                }
            }
        }
    }
}
