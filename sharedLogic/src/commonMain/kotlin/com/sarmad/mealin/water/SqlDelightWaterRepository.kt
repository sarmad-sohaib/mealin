package com.sarmad.mealin.water

// User database: docs/decisions/2026-11-27-sqldelight-for-both-databases.md
// Water goal: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md
// Edit: docs/decisions/2026-12-10-water-tracker-edits-a-container.md

import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.WaterDatabase

class SqlDelightWaterRepository(
    private val database: WaterDatabase,
    private val userDatabase: UserDatabase? = null,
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

    override fun updateContainer(
        containerId: Long,
        name: String,
        millilitres: Int,
        atEpochMillis: Long,
    ) {
        database.waterContainerQueries.updateContainer(
            name = name,
            containerSize = millilitres.toDouble(),
            updatedAt = atEpochMillis,
            id = containerId,
        )
    }

    override fun goalMillilitres(): Int {
        val stored = userDatabase
            ?.userPreferenceQueries
            ?.storedWaterTarget()
            ?.executeAsOneOrNull()
            ?: return 0
        return stored.toInt()
    }
}

private const val defaultWaterLogUserId = 1L
