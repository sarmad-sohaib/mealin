package com.sarmad.mealin.recipes

// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md

import com.sarmad.mealin.seam.RemoteBody
import com.sarmad.mealin.seam.SeamError
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RecipeStore(
    private val baseUrl: String,
    private val http: HttpClient,
) {
    private val recipeState = MutableStateFlow(RecipeState())
    val state: StateFlow<RecipeState> = recipeState.asStateFlow()

    suspend fun apply(intent: RecipeIntent) {
        when (intent) {
            RecipeIntent.LoadList -> loadList()
            is RecipeIntent.LoadCard -> loadCard(intent.id)
        }
    }

    private suspend fun loadList() {
        when (val body = http.readForkue<ForkueIndexBody>(indexUrl())) {
            is RemoteBody.Decoded -> {
                recipeState.value = recipeState.value.copy(
                    recipes = body.value.toSummaries(),
                    error = null,
                )
            }
            is RemoteBody.Failed -> {
                recipeState.value = recipeState.value.copy(error = body.code)
            }
        }
    }

    private suspend fun loadCard(id: String) {
        when (val body = http.readForkue<ForkueCardBody>(cardUrl(id))) {
            is RemoteBody.Decoded -> {
                recipeState.value = recipeState.value.copy(
                    card = body.value.toRecipeCard(),
                    error = null,
                )
            }
            is RemoteBody.Failed -> {
                recipeState.value = recipeState.value.copy(error = body.code)
            }
        }
    }

    private fun indexUrl(): String {
        return forkueUrl("open", "v1", "index.json")
    }

    private fun cardUrl(id: String): String {
        return forkueUrl("open", "v1", "recipes", "$id.json")
    }

    private fun forkueUrl(vararg segments: String): String {
        val builder = URLBuilder(baseUrl.trimEnd('/'))
        builder.appendPathSegments(segments.toList())
        return builder.buildString()
    }
}

private suspend inline fun <reified T> HttpClient.readForkue(url: String): RemoteBody<T> {
    val response = try {
        get(url)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return RemoteBody.Failed(code = SeamError.Transport)
    }
    if (response.status.value !in 200..299) {
        try {
            response.bodyAsText()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return RemoteBody.Failed(code = SeamError.Transport)
        }
        return RemoteBody.Failed(code = SeamError.Transport)
    }
    val text = try {
        response.bodyAsText()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return RemoteBody.Failed(code = SeamError.Transport)
    }
    return try {
        RemoteBody.Decoded(value = forkueJson.decodeFromString(text))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        RemoteBody.Failed(code = SeamError.Unreadable)
    }
}
