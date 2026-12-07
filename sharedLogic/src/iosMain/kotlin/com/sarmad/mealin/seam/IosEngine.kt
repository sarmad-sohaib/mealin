package com.sarmad.mealin.seam

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay

fun iosHttpEngine(): HttpClientEngine = Darwin.create()

private const val oatDetailJson =
    """{"status_code":true,"message":"listed","response":{"id":42,"title":"Oat bowl","category":"Breakfast","time":15,"procedures":["Boil","Stir"],"notes":["Serve warm"],"dietType":["Vegetarian"],"ingredients":["Oats","Milk"],"serving_size":"1 bowl","servings_per_recipe":"2","calories":320,"calories_from_fat":40,"total_fat":6,"saturated_fat":1,"cholesterol":5,"sodium":80,"total_carbohydrates":54,"dietary_fiber":8,"sugars":12,"protein":14,"vitamin_a":2,"vitamin_c":0,"calcium":110,"iron":3,"countries":["Pakistan"],"difficulty":1,"image_url":"https://example.test/oat.jpg"}}"""

fun localRecipeEngine(): HttpClientEngine = MockEngine {
    delay(1_500)
    respond(
        content = oatDetailJson,
        status = HttpStatusCode.OK,
        headers = headersOf(
            HttpHeaders.ContentType,
            ContentType.Application.Json.toString(),
        ),
    )
}

fun iosDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

fun iosIoDispatcher(): CoroutineDispatcher = Dispatchers.Default.limitedParallelism(parallelism = 64)

fun iosMainDispatcher(): CoroutineDispatcher = Dispatchers.Main
