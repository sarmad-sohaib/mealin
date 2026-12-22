package com.sarmad.mealin.hold

// Holder: docs/decisions/2026-12-19-platform-holders-keep-the-store.md
// The store stays the rules. This object only keeps that store and launches apply.

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class StoreBinding<T, S, I>(
    val model: T,
    val state: StateFlow<S>,
    val applyIntent: suspend (I) -> Unit,
)

class StoreHolder<T, S, I>(
    val model: T,
    val state: StateFlow<S>,
    private val applyIntent: suspend (I) -> Unit,
    initial: I? = null,
) : ViewModel() {
    private val gate = Mutex()

    init {
        if (initial != null) {
            apply(initial)
        }
    }

    fun apply(intent: I) {
        viewModelScope.launch {
            gate.withLock {
                applyIntent(intent)
            }
        }
    }

    suspend fun applyJoin(intent: I) {
        val job = viewModelScope.launch {
            gate.withLock {
                applyIntent(intent)
            }
        }
        job.join()
    }
}

@Composable
fun <T, S, I> storeHolder(
    key: String,
    initial: I? = null,
    factory: () -> StoreBinding<T, S, I>,
): StoreHolder<T, S, I> {
    return viewModel(key = key) {
        val binding = factory()
        StoreHolder(
            model = binding.model,
            state = binding.state,
            applyIntent = binding.applyIntent,
            initial = initial,
        )
    }
}

@Composable
fun <T : Any> heldEntryDecorators(): List<NavEntryDecorator<T>> {
    return listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
    )
}
