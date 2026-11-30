package com.sarmad.mealin.seam

// Ids: docs/decisions/2026-11-30-locale-tag-and-long-ids.md
// First custom food id: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md

const val firstCustomFoodId: Long = 100_001L

fun interface IdGenerator {
    fun next(): Long
}

class IncrementingIdGenerator(
    start: Long,
) : IdGenerator {
    private var nextId: Long = start

    override fun next(): Long {
        val id = nextId
        nextId += 1
        return id
    }
}
