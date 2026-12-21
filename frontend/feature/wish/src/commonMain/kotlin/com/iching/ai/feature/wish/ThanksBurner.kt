package com.iching.ai.feature.wish

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.components.ArtPaths

private val BURNER_WIDTH = 150.dp
private val BURNER_HEIGHT = 190.dp
private val THANKS_SMOKE_WIDTH = 60.dp
private val THANKS_SMOKE_RISE = 80.dp

/**
 * The altar's own burner with its three sticks, cut out of [AltarLayout] and drawn larger, with the first [lit] (0..3)
 * glowing and smoking.
 */
@Composable
internal fun ThanksBurner(lit: Int, modifier: Modifier = Modifier) {
    val burner = AltarLayout.burner
    val top = AltarLayout.sticks.minOf { stickTip(it).second }
    // How wide the whole altar would be for the sticks and the burner to fill this height.
    val w = BURNER_HEIGHT / (burner.top + burner.height - top)
    Box(modifier.width(BURNER_WIDTH).height(BURNER_HEIGHT)) {
        Box(Modifier.offset(BURNER_WIDTH / 2 - w * (burner.left + burner.width / 2), w * -top)) {
            Piece(ArtPaths.ALTAR_BURNER, burner, w)
            IncenseSticks(lit, onLight = null, w = w)
            AltarLayout.sticks.take(lit.coerceIn(0, AltarLayout.sticks.size)).forEach { s ->
                val (tx, ty) = stickTip(s)
                IncenseSmoke(
                    Modifier.offset(w * tx - THANKS_SMOKE_WIDTH / 2, w * ty - THANKS_SMOKE_RISE).size(THANKS_SMOKE_WIDTH, THANKS_SMOKE_RISE),
                    puffs = 18,
                )
            }
        }
    }
}
