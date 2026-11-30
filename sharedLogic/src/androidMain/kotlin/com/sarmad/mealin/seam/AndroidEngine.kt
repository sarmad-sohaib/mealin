package com.sarmad.mealin.seam

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

fun androidHttpEngine(): HttpClientEngine = OkHttp.create()

fun androidDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

fun androidIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

fun androidMainDispatcher(): CoroutineDispatcher = Dispatchers.Main
