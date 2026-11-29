package com.sarmad.mealin.seam

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

fun iosHttpEngine(): HttpClientEngine = Darwin.create()

fun iosDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

fun iosIoDispatcher(): CoroutineDispatcher = Dispatchers.Default.limitedParallelism(parallelism = 64)

fun iosMainDispatcher(): CoroutineDispatcher = Dispatchers.Main
