package com.sarmad.mealin.bookmark

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Pattern: docs/examples/android-log-water.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Opened row: docs/decisions/2026-12-06-bookmark-screen-shows-the-opened-row.md

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R

@Composable
fun BookmarkScreen(
    state: BookmarkState,
    onIntent: (BookmarkIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val opened = state.opened
        if (opened == null) {
            Button(
                onClick = {
                    onIntent(
                        BookmarkIntent.Bookmark(
                            id = "42",
                            title = "Listed oats",
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.bookmark_open))
            }
            return@Column
        }
        val title = opened.title
        if (title != null) {
            Text(text = stringResource(R.string.bookmark_title, title))
        }
        val imageUrl = opened.imageUrl
        if (imageUrl != null) {
            Text(text = stringResource(R.string.bookmark_image, imageUrl))
        }
        val time = opened.time
        if (time != null) {
            Text(text = stringResource(R.string.bookmark_time, time))
        }
        val calories = opened.calories
        if (calories != null) {
            Text(text = stringResource(R.string.bookmark_calories, calories))
        }
        Button(
            onClick = {
                onIntent(
                    BookmarkIntent.Bookmark(
                        id = opened.id,
                        title = opened.title,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.bookmark_action))
        }
    }
}
