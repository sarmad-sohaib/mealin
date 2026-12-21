package com.sarmad.mealin.hold

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// The instrumented test runs in the app process. This host lives in the debug
// app so ActivityScenario can open it there. It is not in the release app.
// Holder: docs/decisions/2026-12-19-platform-holders-keep-the-store.md
// This host still launches apply with rememberCoroutineScope. A rotation
// cancels that scope and builds a new store, so the parked apply never finishes.

object RotationGate {
    @Volatile
    var entered: Boolean = false
        private set

    private var parked = CompletableDeferred<Unit>()

    fun reset() {
        entered = false
        parked = CompletableDeferred()
    }

    suspend fun park() {
        entered = true
        parked.await()
    }

    fun release() {
        parked.complete(Unit)
    }
}

class PausingStore {
    private val phases = MutableStateFlow("idle")
    val state: StateFlow<String> = phases.asStateFlow()

    suspend fun apply() {
        phases.value = "running"
        RotationGate.park()
        phases.value = "finished"
    }
}

class StoreRotationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val store = remember { PausingStore() }
            val phase by store.state.collectAsState()
            val scope = rememberCoroutineScope()
            Column {
                Text(
                    text = phase,
                    modifier = Modifier.testTag("rotation-phase"),
                )
                Button(
                    onClick = {
                        scope.launch {
                            store.apply()
                        }
                    },
                    modifier = Modifier.testTag("rotation-start"),
                ) {
                    Text(text = "Start")
                }
            }
        }
    }
}
