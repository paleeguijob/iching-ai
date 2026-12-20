package com.iching.ai.ui.strings

import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.ProductKind
import com.iching.ai.domain.model.StoreProduct
import com.iching.ai.domain.oracle.ReadingSection
import kotlinx.datetime.TimeZone
import java.io.File
import java.lang.reflect.Method
import kotlin.test.Test
import kotlin.test.fail

/**
 * The localization baseline: every user-visible string, Thai beside English, in `docs/l10n/strings-baseline.tsv`.
 * Strings that take arguments are rendered with fixed sample values (each enum value, true and false, ...), so a
 * changed sentence shows up as a changed row.
 *
 * The test fails when the wording no longer matches the baseline. After an intended wording change, record the
 * new baseline and commit it with the change, so the diff shows reviewers exactly what was reworded:
 *
 *     RECORD_L10N=1 ./gradlew :core:strings:testAndroidHostTest --tests '*LocalizationBaselineTest*'
 */
class LocalizationBaselineTest {
    private val baseline = File("../../../docs/l10n/strings-baseline.tsv")

    @Test
    fun wordingMatchesTheBaseline() {
        val actual = render()
        if (System.getenv("RECORD_L10N") == "1") {
            baseline.parentFile.mkdirs()
            baseline.writeText(actual)
            return
        }
        if (!baseline.exists()) fail("No baseline at ${baseline.absolutePath}; record it with RECORD_L10N=1")
        val expected = baseline.readText()
        if (expected == actual) return
        val old = expected.lines().toSet()
        val new = actual.lines().toSet()
        val changed = (old - new).map { "- $it" } + (new - old).map { "+ $it" }
        fail(
            "The wording differs from docs/l10n/strings-baseline.tsv (${changed.size} lines). If it is intended, " +
                "record it with RECORD_L10N=1 and commit the baseline.\n" + changed.sorted().take(40).joinToString("\n"),
        )
    }

    private fun render(): String {
        val th = stringsFor(AppLanguage.TH)
        val en = stringsFor(AppLanguage.EN)
        val rows = mutableListOf("key\tth\ten")
        for (sectionGetter in Strings::class.java.methods.filter { it.parameterCount == 0 }.sortedBy { it.name }) {
            val section = sectionGetter.name.removePrefix("get").replaceFirstChar { it.lowercase() }
            val thSection = sectionGetter.invoke(th)
            val enSection = sectionGetter.invoke(en)
            for (method in sectionGetter.returnType.methods.filter { !it.isSynthetic }.sortedWith(compareBy({ it.name }, { it.parameterCount }))) {
                for (args in samples(method)) {
                    val key = "$section.${keyOf(method)}" + if (args.isEmpty()) "" else args.joinToString(", ", "(", ")") { label(it) }
                    rows += "$key\t${cell(method.invoke(thSection, *args.toTypedArray()))}\t${cell(method.invoke(enSection, *args.toTypedArray()))}"
                }
            }
        }
        return rows.joinToString("\n") + "\n"
    }

    private fun keyOf(method: Method): String =
        if (method.parameterCount == 0 && method.name.startsWith("get") && method.name.length > 3) {
            method.name.removePrefix("get").replaceFirstChar { it.lowercase() }
        } else if (method.parameterCount == 0 && method.name.startsWith("is")) {
            method.name
        } else {
            method.name
        }

    /** Every combination of sample values for the method's parameters. */
    private fun samples(method: Method): List<List<Any?>> =
        method.parameterTypes.fold(listOf(emptyList())) { acc, type ->
            acc.flatMap { prefix -> valuesFor(type).map { prefix + it } }
        }

    private fun valuesFor(type: Class<*>): List<Any?> = when {
        type == Int::class.javaPrimitiveType || type == Int::class.javaObjectType -> listOf(1, 3)
        type == Long::class.javaPrimitiveType || type == Long::class.javaObjectType -> listOf(SAMPLE_MILLIS)
        type == Boolean::class.javaPrimitiveType || type == Boolean::class.javaObjectType -> listOf(false, true)
        type == String::class.java -> listOf("‹x›")
        type == TimeZone::class.java -> listOf(TimeZone.of("Asia/Bangkok"))
        type == AppLanguage::class.java -> AppLanguage.entries
        type == StoreProduct::class.java -> PRODUCTS
        // The hermit writes these three headings; any other is shown as written.
        type == ReadingSection::class.java -> listOf("ดวงเด่น", "ควรระวัง", "คำแนะนำ").map { ReadingSection(it, "") }
        type == PuaRite::class.java -> PUA_RITES
        // A list parameter is the changing lines of a wish's cast: none, or two of them.
        type == List::class.java -> listOf(emptyList<Int>(), listOf(2, 5))
        type == com.iching.ai.domain.wish.WishPayState::class.java -> listOf(
            com.iching.ai.domain.wish.WishPayState.PremiumDaily(3),
            com.iching.ai.domain.wish.WishPayState.PremiumMixed,
            com.iching.ai.domain.wish.WishPayState.Coins(7),
            com.iching.ai.domain.wish.WishPayState.NeedCoins(1),
            com.iching.ai.domain.wish.WishPayState.AiOff,
        )
        type.isEnum -> type.enumConstants.toList()
        else -> fail("No sample for ${type.name}; add one to LocalizationBaselineTest.valuesFor")
    }

    private fun label(value: Any?): String = when (value) {
        is StoreProduct -> value.kind.name + if (value.trialDays != null) "+trial" else ""
        is TimeZone -> value.id
        is ReadingSection -> value.label
        is PuaRite -> value.tosses.joinToString("-") { it.name.lowercase() } + if (value.mode == PuaMode.QUICK) "@quick" else ""
        is String -> "text"
        is List<*> -> "[" + value.joinToString(",") + "]"
        else -> value.toString()
    }

    /** One line per string: line breaks and tabs are written as \n and \t. */
    private fun cell(value: Any?): String = when (value) {
        null -> "∅"
        is List<*> -> value.joinToString(" | ") { cell(it) }
        else -> value.toString().replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")
    }

    private companion object {
        /** A rite under way, one confirmed, and a laugh and a no, with and without saks before them. */
        val PUA_RITES = listOf(
            PuaRite.of(PuaResult.SAK, 1), PuaRite.of(PuaResult.SAK, 2), PuaRite.of(PuaResult.SAK, 3),
            PuaRite.of(PuaResult.LAUGH, 0), PuaRite.of(PuaResult.LAUGH, 2), PuaRite.of(PuaResult.NO, 0), PuaRite.of(PuaResult.NO, 1),
        ) + listOf(PuaResult.SAK to 1, PuaResult.LAUGH to 0, PuaResult.NO to 0).map { (last, saks) -> PuaRite.of(last, saks, PuaMode.QUICK) }
        /** 2026-11-20 14:05 in Bangkok. */
        const val SAMPLE_MILLIS = 1_795_158_300_000L
        val PRODUCTS = listOf(
            StoreProduct("m", "monthly", ProductKind.MONTHLY, "Monthly", "US$3.00", "เดือน", null, priceMicros = 3_000_000),
            StoreProduct("y", "yearly", ProductKind.YEARLY, "Yearly", "US$18.00", "ปี", "ทดลองฟรี 7 วัน", trialDays = 7, priceMicros = 18_000_000),
            StoreProduct("c", "coins", ProductKind.COINS, "10 coins", "US$0.99", null, null),
        )
    }
}
