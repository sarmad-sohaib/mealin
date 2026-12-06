package com.sarmad.mealin.bookmark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import java.util.Collections

// The instrumented test runs in the app process. This host lives in the debug
// app so ActivityScenario can open it there. It is not in the release app.
class BookmarkScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val state by BookmarkScreenLaunch.state
                BookmarkScreen(
                    state = state,
                    onIntent = { intent -> BookmarkScreenLaunch.intents.add(intent) },
                )
            }
        }
    }
}

object BookmarkScreenLaunch {
    val state = mutableStateOf(
        BookmarkState(
            opened = null,
            bookmarks = emptyList(),
            bookmarkedIds = emptySet(),
            error = null,
        ),
    )
    val intents: MutableList<BookmarkIntent> = Collections.synchronizedList(mutableListOf())
}
