package com.sarmad.mealin.customfood

// Custom food rows: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md
// Ids: docs/decisions/2026-11-30-locale-tag-and-long-ids.md
// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md

data class NewCustomFood(
    val userId: Long,
    val name: String,
    val imageId: Long?,
    val brand: String?,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val category: String?,
    val upcCode: String?,
)

data class CustomFood(
    val id: Long,
    val userId: Long,
    val name: String,
    val imageId: Long?,
    val brand: String?,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val category: String?,
    val upcCode: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class NewCustomServing(
    val foodId: Long,
    val unitName: String,
    val unitNamePlural: String?,
    val quantity: Float?,
    val gramWeight: Float?,
    val abbreviation: String?,
)

data class CustomServing(
    val id: Long,
    val foodId: Long,
    val unitName: String,
    val unitNamePlural: String?,
    val quantity: Float?,
    val gramWeight: Float?,
    val abbreviation: String?,
)

data class CustomNutrientMacros(
    val calories: Float = 0f,
    val protein: Float = 0f,
    val carbs: Float = 0f,
    val fat: Float = 0f,
    val fiber: Float? = 0f,
    val starch: Float? = 0f,
    val cholesterol: Float? = 0f,
    val sugars: Float? = 0f,
)

data class CustomNutrientMinerals(
    val calcium: Float? = 0f,
    val iron: Float? = 0f,
    val magnesium: Float? = 0f,
    val potassium: Float? = 0f,
    val zinc: Float? = 0f,
)

data class CustomNutrientVitamins(
    val vitaminA: Float? = 0f,
    val vitaminB12: Float? = 0f,
    val vitaminB6: Float? = 0f,
    val vitaminC: Float? = 0f,
    val vitaminD: Float? = 0f,
    val vitaminE: Float? = 0f,
    val vitaminK: Float? = 0f,
)

data class CustomNutrientFattyAcids(
    val omega3: Float? = 0f,
    val omega6: Float? = 0f,
    val saturatedFats: Float? = 0f,
    val monounsaturatedFats: Float? = 0f,
    val polyunsaturatedFats: Float? = 0f,
)

data class CustomNutrientInput(
    val macros: CustomNutrientMacros = CustomNutrientMacros(),
    val minerals: CustomNutrientMinerals = CustomNutrientMinerals(),
    val vitamins: CustomNutrientVitamins = CustomNutrientVitamins(),
    val fattyAcids: CustomNutrientFattyAcids = CustomNutrientFattyAcids(),
)

data class StoredNutrientMacros(
    val id: Long,
    val foodId: Long,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val fiber: Float?,
    val starch: Float?,
    val cholesterol: Float?,
    val sugars: Float?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class StoredNutrientMinerals(
    val id: Long,
    val foodId: Long,
    val calcium: Float?,
    val iron: Float?,
    val magnesium: Float?,
    val potassium: Float?,
    val zinc: Float?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class StoredNutrientVitamins(
    val id: Long,
    val foodId: Long,
    val vitaminA: Float?,
    val vitaminB12: Float?,
    val vitaminB6: Float?,
    val vitaminC: Float?,
    val vitaminD: Float?,
    val vitaminE: Float?,
    val vitaminK: Float?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class StoredNutrientFattyAcids(
    val id: Long,
    val foodId: Long,
    val omega3: Float?,
    val omega6: Float?,
    val saturatedFats: Float?,
    val monounsaturatedFats: Float?,
    val polyunsaturatedFats: Float?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class CustomNutrientDetails(
    val macros: StoredNutrientMacros,
    val minerals: StoredNutrientMinerals,
    val vitamins: StoredNutrientVitamins,
    val fattyAcids: StoredNutrientFattyAcids,
)

interface CustomFoodRepository {
    fun insert(
        id: Long,
        food: NewCustomFood,
        createdAt: Long,
        updatedAt: Long,
    )

    fun food(id: Long): CustomFood?

    fun allFoods(): List<CustomFood>

    fun insertServing(serving: NewCustomServing): CustomServing

    fun servings(foodId: Long): List<CustomServing>

    fun insertNutrients(
        foodId: Long,
        details: CustomNutrientInput,
        atEpochMillis: Long,
    ): Boolean

    fun nutrients(foodId: Long): CustomNutrientDetails?
}
