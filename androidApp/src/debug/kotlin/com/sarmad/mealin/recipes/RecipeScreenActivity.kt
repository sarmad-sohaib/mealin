package com.sarmad.mealin.recipes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.sarmad.mealin.bookmark.BookmarkIntent
import com.sarmad.mealin.bookmark.BookmarkState
import java.util.Collections

// The instrumented test runs in the app process. This host lives in the debug
// app so ActivityScenario can open it there. It is not in the release app.
class RecipeScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val state by RecipeScreenLaunch.state
                val bookmarks by RecipeScreenLaunch.bookmarks
                RecipeScreen(
                    state = state,
                    bookmarks = bookmarks,
                    reduceMotion = true,
                    onIntent = { intent -> RecipeScreenLaunch.intents.add(intent) },
                    onBookmark = { intent -> RecipeScreenLaunch.bookmarkIntents.add(intent) },
                )
            }
        }
    }
}

object RecipeScreenLaunch {
    val state = mutableStateOf(RecipeState())
    val bookmarks = mutableStateOf(
        BookmarkState(
            opened = null,
            bookmarks = emptyList(),
            bookmarkedIds = emptySet(),
            error = null,
        ),
    )
    val intents: MutableList<RecipeIntent> = Collections.synchronizedList(mutableListOf())
    val bookmarkIntents: MutableList<BookmarkIntent> = Collections.synchronizedList(mutableListOf())
}
