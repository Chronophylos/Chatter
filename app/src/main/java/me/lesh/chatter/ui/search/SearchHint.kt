package me.lesh.chatter.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.lesh.chatter.R

/**
 * Over the chat while the user looks at a message a search found: the search's typed words, or
 * just "Search" without any, and a cross. A tap goes back to the search, the cross ends it. Hidden
 * while [words] is null.
 */
@Composable
internal fun SearchHint(words: String?, onReturn: () -> Unit, onEnd: () -> Unit, modifier: Modifier = Modifier) {
    // Kept while the hint slides away, after the search ended.
    var shown by remember { mutableStateOf("") }
    words?.let { shown = it }
    val back = stringResource(R.string.chat_search_back)
    AnimatedVisibility(
        visible = words != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier,
    ) {
        Surface(
            onClick = onReturn,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            shadowElevation = 3.dp,
            modifier = Modifier
                .padding(top = 8.dp)
                .widthIn(max = 240.dp)
                // The words alone would not say what a tap does.
                .semantics { onClick(label = back) { onReturn(); true } },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp)) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    shown.ifBlank { stringResource(R.string.chat_search_title) },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                IconButton(onClick = onEnd) {
                    Icon(Icons.Default.Close, stringResource(R.string.chat_search_end), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
