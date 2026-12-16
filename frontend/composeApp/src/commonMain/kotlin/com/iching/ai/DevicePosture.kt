package com.iching.ai

import androidx.compose.runtime.Composable
import com.iching.ai.ui.layout.Posture

/** The screen's fold and side bar as they are right now; follows folding, unfolding and turning. */
@Composable
internal expect fun rememberDevicePosture(): Posture

/** Whether the tab pages get a strip at the side when the app shows two pages (Android; iOS decides by its own bar). */
internal expect val stripInBook: Boolean
