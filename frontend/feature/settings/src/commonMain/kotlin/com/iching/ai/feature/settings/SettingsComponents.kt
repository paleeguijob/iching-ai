package com.iching.ai.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.Account
import com.iching.ai.domain.model.AppTheme
import com.iching.ai.domain.model.SignInProvider
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.SageAvatar
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenCardDivider
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.components.bleedHorizontally
import com.iching.ai.ui.components.extendColorAbove
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.SettingsStrings
import com.iching.ai.ui.strings.formatNumber
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import com.iching.ai.ui.theme.paletteFor

/**
 * The first block of Settings. Signed out (an anonymous account on this device): a sign-in button per
 * provider, so linking is one tap away. Signed in with Apple/Google: who, and a way to sign out.
 */
@Composable
internal fun AccountCard(
    account: Account?,
    supportsApple: Boolean,
    supportsGoogle: Boolean,
    busy: Boolean,
    strings: SettingsStrings,
    onLink: (SignInProvider) -> Unit,
    onSignOut: () -> Unit,
) {
    val provider = account?.provider ?: SignInProvider.ANONYMOUS
    ZenCard(accentTop = provider == SignInProvider.ANONYMOUS) {
        if (provider == SignInProvider.ANONYMOUS) {
            Text(strings.signInTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(ZenSpacing.xs))
            Text(strings.linkHint, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
            Spacer(Modifier.height(ZenSpacing.md))
            // Apple leads where it is offered (App Store rule); Google then takes the quieter button.
            if (supportsApple) {
                ZenPrimaryButton(
                    strings.signInApple,
                    onClick = { onLink(SignInProvider.APPLE) },
                    enabled = !busy,
                    showSeal = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (supportsGoogle) {
                if (supportsApple) {
                    Spacer(Modifier.height(ZenSpacing.sm))
                    ZenSecondaryButton(
                        strings.signInGoogle,
                        onClick = { onLink(SignInProvider.GOOGLE) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    ZenPrimaryButton(
                        strings.signInGoogle,
                        onClick = { onLink(SignInProvider.GOOGLE) },
                        enabled = !busy,
                        showSeal = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            val label = if (provider == SignInProvider.APPLE) strings.linkedApple else strings.linkedGoogle
            val email = account?.email?.takeIf { it.isNotBlank() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(ZenColors.InkBlack),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (email?.firstOrNull() ?: if (provider == SignInProvider.APPLE) 'A' else 'G').uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = ZenColors.PaperCream,
                    )
                }
                Spacer(Modifier.width(ZenSpacing.md))
                Column(Modifier.weight(1f)) {
                    Text(
                        email ?: label,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (email != null) Text(label, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint)
                }
                ZenTextButton(strings.signOut, onClick = onSignOut, enabled = !busy)
            }
        }
    }
}

/**
 * One row of theme dots. The selected dot gets an ink ring; locked dots carry a small lock, and tapping
 * one says how to unlock it underneath instead of switching.
 */
@Composable
internal fun ThemePicker(
    selected: AppTheme,
    unlocked: Set<AppTheme>,
    hintFor: (AppTheme) -> String,
    lockedSuffix: String,
    onSelect: (AppTheme) -> Unit,
) {
    val common = LocalStrings.current.common
    var hinted by remember { mutableStateOf<AppTheme?>(null) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AppTheme.entries.forEach { theme ->
                val isUnlocked = theme in unlocked
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = common.theme(theme)) {
                            if (isUnlocked) {
                                hinted = null
                                onSelect(theme)
                            } else {
                                hinted = theme
                            }
                        }
                        .semantics {
                            contentDescription = common.theme(theme) + if (!isUnlocked) lockedSuffix else ""
                            this.selected = theme == selected
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .then(if (theme == selected) Modifier.border(2.dp, ZenColors.InkBlack, CircleShape) else Modifier)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(paletteFor(theme).paperCream)
                            // The theme's own ink as a rim, so similar papers (ink paper, bamboo) stay tellable apart.
                            .border(4.dp, paletteFor(theme).inkBlack, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!isUnlocked) {
                            Icon(AppIcons.Lock, null, tint = paletteFor(theme).inkFaint, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val h = hinted
        Text(
            if (h != null) "${common.theme(h)} · ${hintFor(h)}" else common.theme(selected),
            style = MaterialTheme.typography.labelSmall,
            color = if (h != null) ZenColors.InkSoft else ZenColors.InkFaint,
        )
    }
}

@Composable
internal fun SwitchRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, subtitle: String? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = ZenColors.InkBlack, checkedThumbColor = ZenColors.PaperCream),
        )
    }
}

@Composable
internal fun VersionLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = ZenColors.InkFaint,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun Card(content: @Composable ColumnScope.() -> Unit) {
    ZenCard(contentPadding = PaddingValues(0.dp), content = content)
}

@Composable
internal fun Divider() {
    ZenCardDivider()
}

@Composable
internal fun LinkRow(
    text: String,
    color: Color = ZenColors.InkBlack,
    enabled: Boolean = true,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (subtitle == null) 14.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = if (enabled) color else color.copy(alpha = 0.4f))
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint)
        }
        Icon(AppIcons.KeyboardArrowRight, null, tint = ZenColors.InkFaint)
    }
}

/** How far the Premium card rides up over the warm head of the More tab. */
internal val PremiumOverlap = 44.dp

/** Lays the content out [by] higher and gives that height back, so what follows closes up under it. */
internal fun Modifier.pullUp(by: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val px = by.roundToPx()
    layout(placeable.width, (placeable.height - px).coerceAtLeast(0)) { placeable.place(0, -px) }
}

/** The head of the More tab on the warm field: its title, then who is signed in. [overlapped] keeps room for the card that rides up over it. */
@Composable
internal fun ProfileHero(account: Account?, title: String, strings: SettingsStrings, busy: Boolean, onSignOut: () -> Unit, overlapped: Boolean = true) {
    val provider = account?.provider ?: SignInProvider.ANONYMOUS
    val email = account?.email?.takeIf { it.isNotBlank() }
    Column(
        Modifier
            .fillMaxWidth()
            .bleedHorizontally(ZenSpacing.screen)
            .intoStrip()
            .extendColorAbove(warmColors().field)
            .background(warmColors().field)
            .outOfStrip()
            .statusBarsPadding()
            .padding(horizontal = ZenSpacing.screen)
            .padding(top = 14.dp, bottom = if (overlapped) PremiumOverlap + 18.dp else 0.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = ZenColors.InkBlack)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (provider == SignInProvider.ANONYMOUS) {
                SageAvatar(size = 60.dp)
            } else {
                Box(
                    Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFC6603F), Color(0xFF8E2F1C)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (email?.firstOrNull() ?: if (provider == SignInProvider.APPLE) 'A' else 'G').uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                val label = when (provider) {
                    SignInProvider.ANONYMOUS -> strings.notLinked
                    SignInProvider.APPLE -> strings.linkedApple
                    else -> strings.linkedGoogle
                }
                Text(
                    email ?: label,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZenColors.InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (email != null) Text(label, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
            }
            if (provider != SignInProvider.ANONYMOUS) ZenTextButton(strings.signOut, onClick = onSignOut, enabled = !busy)
        }
    }
}

/**
 * Premium, as a card washed from gold through cinnabar to rose, with the badge to its right. A member's card
 * turns to jade and says until when.
 */
@Composable
internal fun PremiumCard(premium: Boolean, untilMillis: Long?, strings: SettingsStrings, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    val colors = if (premium) {
        listOf(Color(0xFF2F4A3C), Color(0xFF3F6A52), Color(0xFF5C8A5E))
    } else {
        listOf(Color(0xFFE0A64A), Color(0xFFCF6A3E), Color(0xFFB23A4C))
    }
    val accent = colors.first()
    Box(
        modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = colors[1], spotColor = colors[1])
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .drawBehind {
                // A soft light in the top right corner, as on lacquer.
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), center = Offset(size.width * 0.92f, 0f), radius = size.width * 0.45f),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.92f, 0f),
                )
            }
            .clickable(onClick = onClick)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(LocalStrings.current.paywall.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    if (premium) untilMillis?.let(strings::memberUntil) ?: strings.planPremium else strings.premiumPitch,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.94f),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (premium) strings.details else strings.upgrade,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (premium) accent else Color(0xFFB3452B),
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Color.White)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Illustration(ArtPaths.PREMIUM_BADGE, contentDescription = null, modifier = Modifier.size(88.dp)) { GemMark() }
        }
    }
}

/** Stands in for the Premium badge art until it ships: a rounded gem in the card's gradient, lit from the top left. */
@Composable
private fun GemMark() {
    Canvas(Modifier.size(64.dp)) {
        val side = size.minDimension * 0.66f
        rotate(45f) {
            drawRoundRect(
                Brush.linearGradient(
                    listOf(Color(0xFFFFF3C4), Color(0xFFF3C260), Color(0xFFE07A4A), Color(0xFFB8364A)),
                    start = Offset(center.x - side / 2, center.y - side / 2),
                    end = Offset(center.x + side / 2, center.y + side / 2),
                ),
                topLeft = Offset(center.x - side / 2, center.y - side / 2),
                size = Size(side, side),
                cornerRadius = CornerRadius(side * 0.22f),
            )
        }
        drawCircle(Color.White.copy(alpha = 0.8f), radius = side * 0.09f, center = Offset(center.x - side * 0.22f, center.y - side * 0.3f))
    }
}

/** Readings left today, coins, and days in a row, each as a small tile. */
@Composable
internal fun StatTiles(readingsLeft: Int, coins: Int, streak: Int, strings: SettingsStrings) {
    val lang = LocalAppLanguage.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            formatNumber(readingsLeft, lang) to strings.statReadingsLeft,
            formatNumber(coins, lang) to strings.statCoins,
            strings.statDays(streak) to strings.statStreak,
        ).forEach { (value, label) ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ZenColors.current.card)
                    .border(1.dp, ZenColors.current.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(value, style = MaterialTheme.typography.titleLarge, color = ZenColors.InkBlack, maxLines = 1)
                Text(label, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
