package com.sarmad.mealin

// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md

import com.sarmad.mealin.seam.AppLocale
import com.sarmad.mealin.seam.IdGenerator
import com.sarmad.mealin.seam.IncrementingIdGenerator
import com.sarmad.mealin.seam.SharedGraph
import com.sarmad.mealin.seam.androidDefaultDispatcher
import com.sarmad.mealin.seam.androidHttpEngine
import com.sarmad.mealin.seam.androidIoDispatcher
import com.sarmad.mealin.seam.androidMainDispatcher
import com.sarmad.mealin.seam.firstCustomFoodId
import java.util.Locale
import kotlin.time.Clock

class AppGraph(
    clock: Clock = Clock.System,
    ids: IdGenerator = IncrementingIdGenerator(start = firstCustomFoodId),
    locale: AppLocale = AppLocale(
        languageTag = Locale.getDefault().toLanguageTag(),
    ),
) {
    val shared: SharedGraph = SharedGraph(
        clock = clock,
        ids = ids,
        locale = locale,
        engine = androidHttpEngine(),
        defaultDispatcher = androidDefaultDispatcher(),
        ioDispatcher = androidIoDispatcher(),
        mainDispatcher = androidMainDispatcher(),
    )
}
