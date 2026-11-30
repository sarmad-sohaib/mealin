package com.sarmad.mealin.water

// User database: docs/decisions/2026-11-27-sqldelight-for-both-databases.md

import com.sarmad.mealin.db.WaterDatabase

class SqlDelightWaterRepository(
    private val database: WaterDatabase,
) : WaterRepository {
    override fun containers(): List<WaterContainer> {
        return database.waterContainerQueries.containersInIdOrder().executeAsList().map { row ->
            WaterContainer(
                id = row.id,
                name = row.name,
                millilitres = row.containerSize.toInt(),
            )
        }
    }

    override fun consumedMillilitres(date: Int): Int {
        return database.waterLogQueries
            .consumedMillilitresOnDate(date = date.toLong())
            .executeAsOne()
            .toInt()
    }

    override fun logWater(
        containerId: Long,
        date: Int,
        atEpochMillis: Long,
    ) {
        database.waterLogQueries.logWater(
            userId = defaultWaterLogUserId,
            containerId = containerId,
            createdAt = atEpochMillis,
            updatedAt = atEpochMillis,
            date = date.toLong(),
        )
    }

    override fun goalMillilitres(): Int = 0
}

private const val defaultWaterLogUserId = 1L
