package com.iching.ai.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/**
 * The app is hosted in SwiftUI, whose status bar follows the window's light or dark style.
 * So the window takes the style of the app's own theme: light text on the dark themes, dark text on the light ones.
 * System alerts and the keyboard follow it too. The app's theme is the seeker's choice, never the system's,
 * so overriding the window's style cannot feed back into which theme is shown.
 */
@Composable
actual fun SystemBarsEffect(darkIcons: Boolean) {
    LaunchedEffect(darkIcons) {
        val style = if (darkIcons) {
            UIUserInterfaceStyle.UIUserInterfaceStyleLight
        } else {
            UIUserInterfaceStyle.UIUserInterfaceStyleDark
        }
        // Null where no app is running, as in the iOS UI tests, though its Kotlin type says otherwise.
        val app: UIApplication? = UIApplication.sharedApplication
        app?.connectedScenes?.forEach { scene ->
            (scene as? UIWindowScene)?.windows?.forEach { window ->
                (window as? UIWindow)?.overrideUserInterfaceStyle = style
            }
        }
    }
}
