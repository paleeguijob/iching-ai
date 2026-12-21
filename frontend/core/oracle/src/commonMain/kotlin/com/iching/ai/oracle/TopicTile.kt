package com.iching.ai.oracle

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.theme.ZenColors

/** A question topic as a small card: its icon over its name, washed in cinnabar when chosen. */
@Composable
fun TopicTile(topic: QuestionCategory, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val lift by animateFloatAsState(if (selected) 1.08f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "topicLift")
    Column(
        modifier
            .clip(shape)
            .background(if (selected) ZenColors.CinnabarRed.copy(alpha = 0.10f) else ZenColors.Card)
            .border(1.dp, if (selected) ZenColors.CinnabarRed else ZenColors.current.outlineVariant, shape)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(top = 6.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val art = ArtPaths.category(topic)
        if (art != null) {
            Illustration(art, contentDescription = null, modifier = Modifier.size(34.dp).graphicsLayer { scaleX = lift; scaleY = lift }) {}
            Spacer(Modifier.height(2.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) ZenColors.CinnabarRed else ZenColors.InkSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
