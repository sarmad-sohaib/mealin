import SwiftUI
import SharedLogic

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The meal line is the selected type. This file does not calculate calories.

private let mealGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)

struct CreateMealScreen: View {
    let databases: InstalledDatabases
    let mealType: String
    let mealTitle: LocalizedStringKey
    let onBack: () -> Void
    let onSaved: () -> Void
    @State private var held: HeldStore<CreateMealStore, CreateMealState>
    @State private var name = ""
    @State private var query = ""

    init(
        databases: InstalledDatabases,
        mealType: String,
        mealTitle: LocalizedStringKey,
        onBack: @escaping () -> Void,
        onSaved: @escaping () -> Void,
    ) {
        self.databases = databases
        self.mealType = mealType
        self.mealTitle = mealTitle
        self.onBack = onBack
        self.onSaved = onSaved
        let store = createMealStore(databases: databases)
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    private var store: CreateMealStore { held.store }
    private var mealState: CreateMealState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("create_meal")
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("createMealTitle")
                Button(action: onBack) {
                    Text("home_back").frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .tint(mealGreen)
                .accessibilityIdentifier("createMealBack")
                Text(mealTitle)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("createMealType")
                TextField("create_name", text: $name)
                    .textFieldStyle(.roundedBorder)
                    .accessibilityIdentifier("createMealName")
                HStack(alignment: .center, spacing: 8) {
                    TextField("food_query", text: $query)
                        .textFieldStyle(.roundedBorder)
                        .accessibilityIdentifier("createMealQuery")
                    Button {
                        Task { await searchFoods() }
                    } label: {
                        Text("food_search")
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(mealGreen)
                    .accessibilityIdentifier("createMealSearch")
                }
                ForEach(Array(mealState.results), id: \.id) { hit in
                    Button {
                        Task { await add(foodId: hit.id) }
                    } label: {
                        Text(hit.name)
                            .font(.body.weight(.semibold))
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(16)
                            .background(Color.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 20))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(hit.name)
                    .accessibilityIdentifier("createMealResult")
                }
                ForEach(Array(mealState.foods), id: \.foodId) { food in
                    Text(food.name)
                        .font(.body.weight(.semibold))
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .accessibilityIdentifier("createMealFood")
                }
                saveButton
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(Color(red: 0xF4 / 255.0, green: 0xFB / 255.0, blue: 0xF7 / 255.0))
        .task {
            held.collect(store.state)
        }
        .onChange(of: mealState.savedName) { _, saved in
            if !saved.isEmpty {
                onSaved()
            }
        }
    }

    @ViewBuilder
    private var saveButton: some View {
        if #available(iOS 26, *) {
            Button {
                Task { await save() }
            } label: {
                Text("create_save_meal").frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(mealGreen)
            .accessibilityIdentifier("createMealSave")
        } else {
            Button {
                Task { await save() }
            } label: {
                Text("create_save_meal").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(mealGreen)
            .accessibilityIdentifier("createMealSave")
        }
    }

    private func searchFoods() async {
        try? await store.apply(
            intent: CreateMealIntentSearch(query: query, offset: 0, limit: 10),
        )
        mealState = store.state.value
    }

    private func add(foodId: Int64) async {
        try? await store.apply(intent: CreateMealIntentAddFood(foodId: foodId))
        mealState = store.state.value
    }

    private func save() async {
        try? await store.apply(
            intent: CreateMealIntentSave(name: name, mealType: mealType),
        )
        mealState = store.state.value
    }
}

private func createMealStore(databases: InstalledDatabases) -> CreateMealStore {
    CreateMealStore(
        search: SqlDelightFoodSearch(database: databases.catalog),
        meals: SqlDelightCustomMealRepository(
            catalog: databases.catalog,
            user: databases.user,
        ),
        clock: SystemClockKt.systemClock(),
    )
}
