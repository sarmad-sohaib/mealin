import SwiftUI
import SharedLogic

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The fields are the numbers the person typed. This file does not calculate calories.

private let createGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)

struct CreateFoodScreen: View {
    let databases: InstalledDatabases
    let onBack: () -> Void
    let onSaved: () -> Void
    @State private var held: HeldStore<CreateFoodStore, CreateFoodState>
    @State private var name = ""
    @State private var calories = ""
    @State private var protein = ""
    @State private var carbs = ""
    @State private var fat = ""
    @State private var serving = ""

    init(
        databases: InstalledDatabases,
        onBack: @escaping () -> Void,
        onSaved: @escaping () -> Void,
    ) {
        self.databases = databases
        self.onBack = onBack
        self.onSaved = onSaved
        let store = createFoodStore(databases: databases)
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    private var store: CreateFoodStore { held.store }
    private var foodState: CreateFoodState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("create_food")
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("createFoodTitle")
                backButton(identifier: "createFoodBack", action: onBack)
                field(title: "create_name", text: $name, identifier: "createFoodName")
                field(title: "create_calories", text: $calories, identifier: "createFoodCalories")
                field(title: "create_protein", text: $protein, identifier: "createFoodProtein")
                field(title: "create_carbs", text: $carbs, identifier: "createFoodCarbs")
                field(title: "create_fat", text: $fat, identifier: "createFoodFat")
                field(title: "create_serving", text: $serving, identifier: "createFoodServing")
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
        .onChange(of: foodState.savedName) { _, saved in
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
                Text("create_save_food").frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(createGreen)
            .accessibilityIdentifier("createFoodSave")
        } else {
            Button {
                Task { await save() }
            } label: {
                Text("create_save_food").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(createGreen)
            .accessibilityIdentifier("createFoodSave")
        }
    }

    private func field(
        title: LocalizedStringKey,
        text: Binding<String>,
        identifier: String,
    ) -> some View {
        TextField(title, text: text)
            .textFieldStyle(.roundedBorder)
            .accessibilityIdentifier(identifier)
    }

    private func backButton(identifier: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text("home_back").frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
        .tint(createGreen)
        .accessibilityIdentifier(identifier)
    }

    private func save() async {
        try? await store.apply(
            intent: CreateFoodIntentSave(
                name: name,
                calories: Float(calories) ?? Float(-1),
                protein: Float(protein) ?? Float(-1),
                carbs: Float(carbs) ?? Float(-1),
                fat: Float(fat) ?? Float(-1),
                servingQuantity: Float(serving) ?? Float(-1),
            ),
        )
        foodState = store.state.value
    }
}

private func createFoodStore(databases: InstalledDatabases) -> CreateFoodStore {
    CreateFoodStore(
        foods: SqlDelightCustomFoodRepository(user: databases.user),
        clock: SystemClockKt.systemClock(),
        userId: 1,
    )
}
