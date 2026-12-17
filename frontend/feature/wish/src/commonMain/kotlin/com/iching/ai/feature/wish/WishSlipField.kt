package com.iching.ai.feature.wish

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.wish.MAX_WISH_CHARS
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors

/** The wish written on the red wish slip, with how many of its 300 characters are used. */
@Composable
fun WishSlipField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current.wish
    Box(modifier.fillMaxWidth().heightIn(min = 180.dp)) {
        Illustration(ArtPaths.WISH_SLIP, contentDescription = null, modifier = Modifier.matchParentSize()) {}
        Column(Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 28.dp)) {
            TextField(
                value = value,
                onValueChange = { if (it.length <= MAX_WISH_CHARS) onValueChange(it) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                placeholder = { Text(strings.wishHint, color = ZenColors.InkFaint) },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = ZenColors.InkBlack,
                    unfocusedTextColor = ZenColors.InkBlack,
                    cursorColor = ZenColors.CinnabarRed,
                ),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Text(
                strings.count(value.length, MAX_WISH_CHARS),
                style = MaterialTheme.typography.labelSmall,
                color = ZenColors.InkFaint,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}
