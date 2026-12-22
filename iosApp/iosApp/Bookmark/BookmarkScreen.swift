import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Pattern: docs/examples/ios-log-water.md
// Fields: docs/decisions/2026-12-06-ios-bookmark-shows-the-stub-then-the-detail.md
// The lines are the values already on BookmarkState.
// The view does not parse recipe JSON and does not recompute calories.

struct BookmarkScreen: View {
    private let keepsFedState: Bool
    @State private var held: HeldStore<BookmarkStore, BookmarkState>
    @State private var recordedIntent = ""

    private var store: BookmarkStore { held.store }
    private var state: BookmarkState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(store: BookmarkStore) {
        if ProcessInfo.processInfo.arguments.contains("-BookmarkFixture") {
            keepsFedState = true
            _held = State(initialValue: HeldStore(store: store, state: stubBookmarkState()))
        } else {
            keepsFedState = false
            _held = State(initialValue: HeldStore(store: store, state: store.state.value))
        }
    }

    var body: some View {
        let row = state.opened
        ScrollView {
            VStack(alignment: .leading, spacing: 2) {
                textLine("bookmarkId", String(localized: "bookmark_id"), row?.id)
                textLine(
                    "bookmarkBookmarked",
                    String(localized: "bookmark_bookmarked"),
                    row.map { bookmark in bookmark.isBookmarked ? "true" : "false" },
                )
                textLine("bookmarkTitle", String(localized: "bookmark_name"), row?.title)
                textLine("bookmarkImage", String(localized: "bookmark_image"), row?.imageUrl)
                textLine("bookmarkCategory", String(localized: "bookmark_category"), row?.category)
                boxedLine("bookmarkTime", String(localized: "bookmark_time"), row?.time)
                listLines("bookmarkProcedure", String(localized: "bookmark_procedure"), row?.procedures ?? [])
                listLines("bookmarkNote", String(localized: "bookmark_note"), row?.notes ?? [])
                listLines("bookmarkDiet", String(localized: "bookmark_diet"), row?.dietType ?? [])
                textLine("bookmarkServingSize", String(localized: "bookmark_serving_size"), row?.servingSize)
                textLine("bookmarkServings", String(localized: "bookmark_servings"), row?.servingsPerRecipe)
                boxedLine("bookmarkCalories", String(localized: "bookmark_calories"), row?.calories)
                boxedLine("bookmarkCaloriesFromFat", String(localized: "bookmark_calories_from_fat"), row?.caloriesFromFat)
                boxedLine("bookmarkTotalFat", String(localized: "bookmark_total_fat"), row?.totalFat)
                boxedLine("bookmarkSaturatedFat", String(localized: "bookmark_saturated_fat"), row?.saturatedFat)
                boxedLine("bookmarkCholesterol", String(localized: "bookmark_cholesterol"), row?.cholesterol)
                boxedLine("bookmarkSodium", String(localized: "bookmark_sodium"), row?.sodium)
                boxedLine(
                    "bookmarkTotalCarbohydrates",
                    String(localized: "bookmark_total_carbohydrates"),
                    row?.totalCarbohydrates,
                )
                boxedLine("bookmarkDietaryFiber", String(localized: "bookmark_dietary_fiber"), row?.dietaryFiber)
                boxedLine("bookmarkSugars", String(localized: "bookmark_sugars"), row?.sugars)
                boxedLine("bookmarkProtein", String(localized: "bookmark_protein"), row?.protein)
                boxedLine("bookmarkVitaminA", String(localized: "bookmark_vitamin_a"), row?.vitaminA)
                boxedLine("bookmarkVitaminC", String(localized: "bookmark_vitamin_c"), row?.vitaminC)
                boxedLine("bookmarkCalcium", String(localized: "bookmark_calcium"), row?.calcium)
                boxedLine("bookmarkIron", String(localized: "bookmark_iron"), row?.iron)
                listLines("bookmarkIngredient", String(localized: "bookmark_ingredient"), row?.ingredients ?? [])
                listLines("bookmarkCountry", String(localized: "bookmark_country"), row?.countries ?? [])
                textLine("bookmarkCategories", String(localized: "bookmark_categories"), row?.categories)
                boxedLine("bookmarkDifficulty", String(localized: "bookmark_difficulty"), row?.difficulty)
                longLine("bookmarkCreatedAt", String(localized: "bookmark_created"), row.map(\.createdAt))
                longLine("bookmarkUpdatedAt", String(localized: "bookmark_updated"), row.map(\.updatedAt))
                if row == nil {
                    Button {
                        let intent = BookmarkIntentBookmark(id: "42", title: "Listed oats")
                        recordedIntent = recorded(intent)
                        Task {
                            await send(intent)
                        }
                    } label: {
                        Text("Listed oats")
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                    .accessibilityIdentifier("bookmarkOpen")
                }
                Button {
                    guard let opened = state.opened else {
                        return
                    }
                    let intent = BookmarkIntentBookmark(id: opened.id, title: opened.title)
                    recordedIntent = recorded(intent)
                    if keepsFedState {
                        state = detailBookmarkState()
                    }
                    Task {
                        await send(intent)
                    }
                } label: {
                    Text("bookmark_bookmark")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("bookmarkBookmark")
                Text(recordedIntent)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("bookmarkRecordedIntent")
            }
            .padding()
            .accessibilityElement(children: .contain)
        }
        .navigationTitle("bookmark_title")
        .task {
            if keepsFedState {
                return
            }
            held.collect(store.state)
        }
    }

    private func textLine(_ identifier: String, _ format: String, _ value: String?) -> some View {
        line(identifier, placed(format, value))
    }

    private func intLine(_ identifier: String, _ format: String, _ value: Int32?) -> some View {
        let text: String
        if let value {
            text = String(format: format, locale: posix, value)
        } else {
            text = ""
        }
        return line(identifier, text)
    }

    private func boxedLine(_ identifier: String, _ format: String, _ value: KotlinInt?) -> some View {
        intLine(identifier, format, value?.int32Value)
    }

    private func longLine(_ identifier: String, _ format: String, _ value: Int64?) -> some View {
        let text: String
        if let value {
            text = String(format: format, locale: posix, value)
        } else {
            text = ""
        }
        return line(identifier, text)
    }

    private func listLines(_ identifier: String, _ format: String, _ values: [String]) -> some View {
        let items = Array(values)
        return ForEach(Array(items.enumerated()), id: \.offset) { index, item in
            line(index == 0 ? identifier : "\(identifier).\(index)", placed(format, item))
        }
    }

    private func line(_ identifier: String, _ text: String) -> some View {
        Text(verbatim: text)
            .font(.footnote)
            .frame(maxWidth: .infinity, minHeight: 18, alignment: .leading)
            .accessibilityIdentifier(identifier)
    }

    private func send(_ intent: BookmarkIntent) async {
        recordedIntent = recorded(intent)
        do {
            try await store.apply(intent: intent)
        } catch {
            recordedIntent = recorded(intent)
        }
    }

    private func recorded(_ intent: BookmarkIntent) -> String {
        switch onEnum(of: intent) {
        case .bookmark(let bookmark):
            if let title = bookmark.title {
                return "Bookmark \(bookmark.id) \(title)"
            }
            return "Bookmark \(bookmark.id)"
        case .`open`(let open):
            return "Open \(open.id)"
        case .setBookmarked(let set):
            return "SetBookmarked \(set.id) \(set.isBookmarked)"
        }
    }

    private func placed(_ format: String, _ value: String?) -> String {
        guard let value else {
            return ""
        }
        return String(format: format, locale: posix, value)
    }

    private var posix: Locale {
        Locale(identifier: "en_US_POSIX")
    }
}
