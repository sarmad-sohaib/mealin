import Foundation
import SharedLogic

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Screen: docs/decisions/2026-12-06-ios-bookmark-shows-the-stub-then-the-detail.md
// The screen shows BookmarkState. Nothing here parses recipe JSON.
// 2026-12-06T12:00:00Z is the instant BookmarkStoreTest uses.

private let bookmarkInstant: Int64 = 1_796_558_400_000

func makeBookmarkStore() -> BookmarkStore {
    BookmarkStore(
        bookmarks: FixedBookmarkRepository(),
        recipes: RecipeStore(
            baseUrl: "https://example.test",
            http: MealHttpClientKt.mealHttpClient(engine: IosEngineKt.localRecipeEngine()),
        ),
        clock: SystemClockKt.systemClock(),
    )
}

func stubBookmarkState() -> BookmarkState {
    let stub = stubBookmark()
    return BookmarkState(
        opened: stub,
        bookmarks: [stub],
        bookmarkedIds: fixtureIds(),
        error: nil,
    )
}

func detailBookmarkState() -> BookmarkState {
    let detail = detailBookmark()
    return BookmarkState(
        opened: detail,
        bookmarks: [detail],
        bookmarkedIds: fixtureIds(),
        error: nil,
    )
}

final class FixedBookmarkRepository: NSObject, BookmarkRepository {
    private var rows: [Int32: Bookmark] = [:]

    func bookmark(id: Int32) -> Bookmark? {
        rows[id]
    }

    func bookmarks() -> [Bookmark] {
        rows.values.filter(\.isBookmarked)
    }

    func bookmarkedIds() -> Set<KotlinInt> {
        Set(rows.values.compactMap { row in
            row.isBookmarked ? KotlinInt(int: row.id) : nil
        })
    }

    func setBookmarked(id: Int32, isBookmarked: Bool) {
        guard let current = rows[id] else {
            return
        }
        rows[id] = withBookmarkedFlag(current, isBookmarked: isBookmarked)
    }

    func upsert(bookmark: Bookmark) {
        rows[bookmark.id] = bookmark
    }
}

private func fixtureIds() -> Set<KotlinInt> {
    Set([KotlinInt(int: 42)])
}

private func stubBookmark() -> Bookmark {
    Bookmark(
        id: 42,
        isBookmarked: true,
        title: "Listed oats",
        imageUrl: nil,
        category: nil,
        time: nil,
        procedures: [],
        notes: [],
        dietType: [],
        servingSize: nil,
        servingsPerRecipe: nil,
        calories: nil,
        caloriesFromFat: nil,
        totalFat: nil,
        saturatedFat: nil,
        cholesterol: nil,
        sodium: nil,
        totalCarbohydrates: nil,
        dietaryFiber: nil,
        sugars: nil,
        protein: nil,
        vitaminA: nil,
        vitaminC: nil,
        calcium: nil,
        iron: nil,
        ingredients: [],
        countries: [],
        categories: nil,
        difficulty: nil,
        createdAt: bookmarkInstant,
        updatedAt: bookmarkInstant,
    )
}

private func detailBookmark() -> Bookmark {
    Bookmark(
        id: 42,
        isBookmarked: true,
        title: "Oat bowl",
        imageUrl: "https://example.test/oat.jpg",
        category: "Breakfast",
        time: KotlinInt(int: 15),
        procedures: ["Boil", "Stir"],
        notes: ["Serve warm"],
        dietType: ["Vegetarian"],
        servingSize: "1 bowl",
        servingsPerRecipe: "2",
        calories: KotlinInt(int: 320),
        caloriesFromFat: KotlinInt(int: 40),
        totalFat: KotlinInt(int: 6),
        saturatedFat: KotlinInt(int: 1),
        cholesterol: KotlinInt(int: 5),
        sodium: KotlinInt(int: 80),
        totalCarbohydrates: KotlinInt(int: 54),
        dietaryFiber: KotlinInt(int: 8),
        sugars: KotlinInt(int: 12),
        protein: KotlinInt(int: 14),
        vitaminA: KotlinInt(int: 2),
        vitaminC: KotlinInt(int: 0),
        calcium: KotlinInt(int: 110),
        iron: KotlinInt(int: 3),
        ingredients: ["Oats", "Milk"],
        countries: ["Pakistan"],
        categories: nil,
        difficulty: KotlinInt(int: 1),
        createdAt: bookmarkInstant,
        updatedAt: bookmarkInstant,
    )
}

private func withBookmarkedFlag(_ bookmark: Bookmark, isBookmarked: Bool) -> Bookmark {
    Bookmark(
        id: bookmark.id,
        isBookmarked: isBookmarked,
        title: bookmark.title,
        imageUrl: bookmark.imageUrl,
        category: bookmark.category,
        time: bookmark.time,
        procedures: bookmark.procedures,
        notes: bookmark.notes,
        dietType: bookmark.dietType,
        servingSize: bookmark.servingSize,
        servingsPerRecipe: bookmark.servingsPerRecipe,
        calories: bookmark.calories,
        caloriesFromFat: bookmark.caloriesFromFat,
        totalFat: bookmark.totalFat,
        saturatedFat: bookmark.saturatedFat,
        cholesterol: bookmark.cholesterol,
        sodium: bookmark.sodium,
        totalCarbohydrates: bookmark.totalCarbohydrates,
        dietaryFiber: bookmark.dietaryFiber,
        sugars: bookmark.sugars,
        protein: bookmark.protein,
        vitaminA: bookmark.vitaminA,
        vitaminC: bookmark.vitaminC,
        calcium: bookmark.calcium,
        iron: bookmark.iron,
        ingredients: bookmark.ingredients,
        countries: bookmark.countries,
        categories: bookmark.categories,
        difficulty: bookmark.difficulty,
        createdAt: bookmark.createdAt,
        updatedAt: bookmark.updatedAt,
    )
}
