package com.mortex.csvreader.ui.csvlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.mortex.csvreader.R
import com.mortex.csvreader.ui.theme.CsvReaderTheme

@Composable
fun CsvItemCard(item: CsvItemUi, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item.imageUrl?.let { Avatar(url = it) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item.fields.forEach { field -> FieldRow(field) }
            }
        }
    }
}

@Composable
private fun Avatar(url: String) {
    var isImageLoaded by remember(url) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(AvatarSize)
            .clip(CircleShape)
            .testTag(CsvListTestTags.AVATAR),
        contentAlignment = Alignment.Center
    ) {
        if (!isImageLoaded) EmptyAvatar()
        AsyncImage(
            model = url,
            contentDescription = null,
            onState = { state -> isImageLoaded = state is AsyncImagePainter.State.Success },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun EmptyAvatar() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .testTag(CsvListTestTags.EMPTY_AVATAR),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_avatar_placeholder),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AvatarSize * 0.6f)
        )
    }
}

private val AvatarSize = 56.dp

@Composable
private fun FieldRow(field: CsvFieldUi) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.field_label, field.label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = field.value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview
@Composable
private fun CsvItemCardPreview() {
    CsvReaderTheme {
        CsvItemCard(
            CsvItemUi(
                id = 0,
                imageUrl = null,
                fields = listOf(
                    CsvFieldUi(label = "First name", value = "Theo"),
                    CsvFieldUi(label = "Sur name", value = "Jansen"),
                    CsvFieldUi(label = "Issue count", value = "5"),
                    CsvFieldUi(label = "Date of birth", value = "Jan 2, 1978")
                )
            )
        )
    }
}
