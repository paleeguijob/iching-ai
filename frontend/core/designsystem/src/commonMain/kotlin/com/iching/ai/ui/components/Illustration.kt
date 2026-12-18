package com.iching.ai.ui.components

import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.iching.ai.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Where the 3D illustrations ship, under composeResources. Until a file exists its slot draws in code. */
object ArtPaths {
    /** The sage on Home's warm band: the seated, waving sage that also greets on the first intro page. */
    const val HERO = "files/art/onb_welcome.png"
    /** Three bronze coins: Home's I Ching tile and the I Ching page's ritual. */
    const val ICHING = "files/art/home_iching.png"
    /** The fortune-stick cylinder: Home's Siam Si tile and the set picker. */
    const val SIAMSI = "files/art/home_siamsi.png"
    /** Hexagram pieces (docs/design/3d-hexagram-pieces.md): every hexagram figure is built from these. */
    const val HEX_YANG = "files/art/hex_yang.png"
    const val HEX_YIN = "files/art/hex_yin.png"
    const val HEX_YANG_MOVING = "files/art/hex_yang_moving.png"
    const val HEX_YIN_MOVING = "files/art/hex_yin_moving.png"
    /** One fortune stick, rendered lying flat with its red tip on the right; the journal turns it upright. */
    const val SIAMSI_STICK = "files/art/siamsi_stick.png"
    /** The two faces of the tossing coin, straight on and trimmed to the coin's edge; the app flips and rims them. */
    const val COIN_HEADS = "files/art/coin_heads.png"
    const val COIN_TAILS = "files/art/coin_tails.png"
    /** The empty Siam Si cylinder, upright; the app stands the sticks in it and shakes it. */
    const val SIAMSI_CYLINDER = "files/art/siamsi_cylinder.png"
    /** One pua block landed หงาย (curved back up) and one landed คว่ำ (flat face up). */
    const val PUA_UP = "files/art/pua_up.png"
    const val PUA_DOWN = "files/art/pua_down.png"
    /** The sage in other poses, each telling what its page is about. */
    const val SAGE_WRITING = "files/art/sage_writing.png"
    const val SAGE_SEARCHING = "files/art/sage_searching.png"
    const val SAGE_PUZZLED = "files/art/sage_puzzled.png"
    const val SAGE_CHEER = "files/art/sage_cheer.png"
    /** The sage's head in a cream disc, beside his guidance. */
    const val SAGE_AVATAR = "files/art/sage_avatar.png"
    const val PAYWALL_HERO = "files/art/paywall_hero.png"
    /** The Premium badge on the More tab's card; until it ships, the card draws a gem of its own. */
    const val PREMIUM_BADGE = "files/art/premium_badge.png"
    const val DAILY_HERO = "files/art/daily_hero.png"
    const val ONB_WELCOME = "files/art/onb_welcome.png"
    /** The wish rite (docs/design/wish-rite-art.md): Home's tile, the altar, the offerings, the sage and the wish slip. */
    const val HOME_WISH = "files/art/home_wish.png"
    const val HOME_WISH_FESTIVAL = "files/art/home_wish_festival.png"
    const val ALTAR_TABLE = "files/art/altar_table.png"
    const val ALTAR_BURNER = "files/art/altar_burner.png"
    const val ALTAR_CANDLE = "files/art/altar_candle.png"
    const val ALTAR_STICK = "files/art/altar_stick.png"

    /** An offering as it stands on the altar, cut out and lit like the table (the tray uses [offering]). */
    fun altarOffering(o: com.iching.ai.domain.wish.Offering): String = "files/art/altar_" + o.name.lowercase() + ".png"
    const val SAGE_PRAYING = "files/art/sage_praying.png"
    const val SAGE_BLESSING = "files/art/sage_blessing.png"
    const val SAGE_THANKS = "files/art/sage_thanks.png"
    const val WISH_SLIP = "files/art/wish_slip.png"
    const val WISH_SLIP_FULFILLED = "files/art/wish_slip_fulfilled.png"
    fun offering(o: com.iching.ai.domain.wish.Offering): String = "files/art/offer_" + o.name.lowercase() + ".png"
    /** The eight trigrams, each a 3D render of its nature (heaven, earth, thunder…): the library and the share card. */
    fun trigram(trigram: com.iching.ai.domain.model.Trigram): String = "files/art/tri_" + when (trigram) {
        com.iching.ai.domain.model.Trigram.QIAN -> "heaven"
        com.iching.ai.domain.model.Trigram.KUN -> "earth"
        com.iching.ai.domain.model.Trigram.ZHEN -> "thunder"
        com.iching.ai.domain.model.Trigram.KAN -> "water"
        com.iching.ai.domain.model.Trigram.GEN -> "mountain"
        com.iching.ai.domain.model.Trigram.XUN -> "wind"
        com.iching.ai.domain.model.Trigram.LI -> "fire"
        com.iching.ai.domain.model.Trigram.DUI -> "lake"
    } + ".png"
    /** One icon per question topic, for the I Ching page's topic cards. */
    fun category(category: com.iching.ai.domain.model.QuestionCategory): String? =
        if (category.pickable) "files/art/cat_${category.wire}.png" else null
}

/** Max decoded bitmaps retained simultaneously; evicts least-recently-used non-pinned entries. */
private const val MAX_CACHED_ILLUSTRATIONS = 40

/** Small core art used across Home, Library, and Journal lists; kept pinned in cache. */
private val PINNED_ILLUSTRATIONS = setOf(
    ArtPaths.HERO,
    ArtPaths.ICHING,
    ArtPaths.SIAMSI,
    ArtPaths.HEX_YANG,
    ArtPaths.HEX_YIN,
    ArtPaths.HEX_YANG_MOVING,
    ArtPaths.HEX_YIN_MOVING,
    ArtPaths.SIAMSI_STICK,
)

/** Illustrations already read this run: a bitmap when the file ships, null when it does not. Main thread only. */
private val illustrationCache = LinkedHashMap<String, ImageBitmap?>()

/** Reads in flight or done, so a preload and the slot that shows the same file decode it once. Main thread only. */
private val illustrationLoads = mutableMapOf<String, Deferred<ImageBitmap?>>()
private val illustrationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private fun putCachedIllustration(path: String, bitmap: ImageBitmap?) {
    illustrationCache.remove(path)
    illustrationCache[path] = bitmap
    while (illustrationCache.size > MAX_CACHED_ILLUSTRATIONS) {
        val victim = illustrationCache.keys.firstOrNull { it !in PINNED_ILLUSTRATIONS } ?: break
        illustrationCache.remove(victim)
        illustrationLoads.remove(victim)
    }
}

/** Whether [path] has been read this run (it may still be null: the file does not ship). */
internal fun isIllustrationCached(path: String) = illustrationCache.containsKey(path)

/** The bitmap for [path] if it has been read this run and ships. */
fun cachedIllustration(path: String): ImageBitmap? {
    if (!illustrationCache.containsKey(path)) return null
    val bitmap = illustrationCache.remove(path)
    illustrationCache[path] = bitmap
    return bitmap
}

/** Reads and decodes [path] off the main thread, once per run. Call from the main thread. */
@OptIn(ExperimentalResourceApi::class)
suspend fun loadIllustration(path: String): ImageBitmap? {
    if (illustrationCache.containsKey(path)) return cachedIllustration(path)
    val bitmap = illustrationLoads.getOrPut(path) {
        illustrationScope.async { runCatching { Res.readBytes(path).decodeToImageBitmap() }.getOrNull() }
    }.await()
    putCachedIllustration(path, bitmap)
    return bitmap
}

/** Drops [path] from this run's cache, for a large picture no screen needs any more. Main thread only. */
fun forgetIllustration(path: String) {
    illustrationCache.remove(path)
    illustrationLoads.remove(path)
}

/** Decodes [paths] side by side, so a screen can be held back until its art is ready to draw. */
suspend fun preloadIllustrations(vararg paths: String) = coroutineScope {
    paths.map { async { loadIllustration(it) } }.awaitAll()
    Unit
}

/**
 * The bitmap for [path] once read, or null while reading and when the file does not ship, for art that is
 * drawn by hand (flipped, stacked, clipped) rather than shown in an [Illustration] slot.
 */
@Composable
fun rememberArt(path: String): ImageBitmap? {
    if (isIllustrationCached(path)) return cachedIllustration(path)
    val art by produceState<ImageBitmap?>(null, path) {
        // The state outlives a change of [path], so it takes the new file's bitmap rather than keeping the old one.
        value = if (isIllustrationCached(path)) cachedIllustration(path) else loadIllustration(path)
    }
    return art
}

private sealed interface ArtState {
    data object Loading : ArtState
    data object Missing : ArtState
    data class Found(val bitmap: ImageBitmap) : ArtState
}

/**
 * A slot for one of the app's 3D illustrations, read from `composeResources/[path]` (a transparent PNG).
 * Until that file ships, [fallback] draws the object in code, so a missing asset never leaves a hole.
 * Nothing draws for the moment it takes to look, so the fallback never flashes before a real image.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
fun Illustration(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallback: @Composable BoxScope.() -> Unit,
) {
    val state = if (isIllustrationCached(path)) {
        cachedIllustration(path)?.let { ArtState.Found(it) } ?: ArtState.Missing
    } else {
        produceState<ArtState>(ArtState.Loading, path) {
            val bitmap = loadIllustration(path)
            value = bitmap?.let { ArtState.Found(it) } ?: ArtState.Missing
        }.value
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        when (state) {
            ArtState.Loading -> Unit
            ArtState.Missing -> fallback()
            is ArtState.Found -> Image(
                state.bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Lets an illustration hover: it drifts up and down a few dp while a soft contact shadow on the floor
 * tightens as it rises. [phaseMillis] staggers neighbours so they never bob in step. The motion runs in
 * the layer and draw phases only, and follows the system's animation scale (off when animations are off).
 */
/** Whether the page this sits on is sliding or fading in or out; read in the draw phase. */
val LocalPageMoving = staticCompositionLocalOf<() -> Boolean> { { false } }

@Composable
fun FloatingArt(
    modifier: Modifier = Modifier,
    amplitude: Dp = 4.dp,
    periodMillis: Int = 3600,
    phaseMillis: Int = 0,
    shadow: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "float")
    val lift = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(periodMillis / 2, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
            StartOffset(phaseMillis),
        ),
        label = "lift",
    )
    // While the page moves, the art holds still: the page sits in a texture then, and a bob would repaint it
    // on every frame of the slide.
    val moving = LocalPageMoving.current
    // Plain memory, not state: it is written while drawing and must not ask for another frame.
    val held = remember { FloatArray(1) }
    val height = { if (moving()) held[0] else lift.value.also { held[0] = it } }
    Box(
        modifier.drawBehind {
            if (!shadow) return@drawBehind
            val l = height()
            val w = size.width * 0.62f * (1f - l * 0.12f)
            val h = size.height * 0.07f * (1f - l * 0.12f)
            drawOval(
                Color.Black.copy(alpha = 0.16f * (1f - l * 0.35f)),
                topLeft = Offset((size.width - w) / 2, size.height * 0.95f - h / 2),
                size = Size(w, h),
            )
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer { translationY = -height() * amplitude.toPx() },
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** The sage's face in a cream disc, at the head of his guidance. Shows nothing until the art is read. */
@Composable
fun SageAvatar(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Illustration(ArtPaths.SAGE_AVATAR, contentDescription = null, modifier = modifier.size(size)) {}
}
