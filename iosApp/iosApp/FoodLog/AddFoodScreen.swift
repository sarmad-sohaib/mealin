import SwiftUI
import SharedLogic

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Stored day: docs/decisions/2026-12-09-add-food-reads-the-stored-day.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The calorie line is logged.calories. This file does not calculate it.

private let addGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)
private let addBright = Color(red: 0x22 / 255.0, green: 0xC5 / 255.0, blue: 0x5E / 255.0)

private enum AddShelf: String, CaseIterable {
    case all
    case myFoods
    case myMeals
    case scanned
    case described

    var title: LocalizedStringKey {
        switch self {
        case .all:
            return "food_tab_all"
        case .myFoods:
            return "food_tab_my_foods"
        case .myMeals:
            return "food_tab_my_meals"
        case .scanned:
            return "food_tab_scanned"
        case .described:
            return "food_tab_described"
        }
    }

    var identifier: String {
        switch self {
        case .all:
            return "addTabAll"
        case .myFoods:
            return "addTabMyFoods"
        case .myMeals:
            return "addTabMyMeals"
        case .scanned:
            return "addTabScanned"
        case .described:
            return "addTabDescribed"
        }
    }
}

private struct AddMeal: Identifiable {
    let type: String
    let title: LocalizedStringKey
    let identifier: String
    var id: String { type }
}

private let addMeals = [
    AddMeal(type: "breakfast", title: "home_caption_breakfast", identifier: "addMealBreakfast"),
    AddMeal(type: "lunch", title: "home_caption_lunch", identifier: "addMealLunch"),
    AddMeal(type: "dinner", title: "home_caption_dinner", identifier: "addMealDinner"),
    AddMeal(type: "snack", title: "home_caption_snacks", identifier: "addMealSnacks"),
]

private enum AddPage: Hashable {
    case detail(Int64)
    case createFood
    case createMeal
    case barcode
    case camera
}

struct AddFoodScreen: View {
    let databases: InstalledDatabases
    let clock: KotlinClock
    let onLogged: () -> Void
    @State private var held: HeldStore<FoodLogStore, FoodLogState>
    @State private var shelf = AddShelf.all
    @State private var mealType = "breakfast"
    @State private var query = ""
    @State private var path = NavigationPath()
    @State private var myFoods: [String] = []
    @State private var myMeals: [String] = []
    @State private var scanned: [String] = []
    @State private var described: [String] = []
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.homeTabReset) private var tabReset

    private var store: FoodLogStore { held.store }
    private var state: FoodLogState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(
        databases: InstalledDatabases,
        clock: KotlinClock,
        onLogged: @escaping () -> Void,
    ) {
        self.databases = databases
        self.clock = clock
        self.onLogged = onLogged
        let store = addFoodStore(databases: databases, clock: clock)
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        NavigationStack(path: $path) {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Text("home_place_add")
                        .font(.title.weight(.semibold))
                        .accessibilityIdentifier("homePlacePageAdd")
                    search
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .navigationDestination(for: AddPage.self) { page in
                switch page {
                case .detail:
                    if let shown = state.shown {
                        detail(shown)
                    }
                case .createFood:
                    CreateFoodScreen(
                        databases: databases,
                        clock: clock,
                        onSaved: {
                            pop()
                            shelf = .myFoods
                            loadShelves()
                        },
                    )
                case .createMeal:
                    CreateMealScreen(
                        databases: databases,
                        clock: clock,
                        mealType: mealType,
                        mealTitle: mealTitle,
                        onSaved: {
                            pop()
                            shelf = .myMeals
                            loadShelves()
                        },
                    )
                case .barcode:
                    BarcodeScreen(
                        databases: databases,
                        clock: clock,
                        mealType: mealType,
                        onLogged: onLogged,
                    )
                    .onDisappear(perform: loadShelves)
                case .camera:
                    AddCameraScreen(
                        databases: databases,
                        clock: clock,
                        mealType: mealType,
                        onLogged: onLogged,
                    )
                }
            }
        }
        .mealPageBackground()
        .transaction { transaction in
            if reduceMotion {
                transaction.animation = .easeOut(duration: 0.01)
            }
        }
        .task {
            state = store.state.value
            loadShelves()
            held.collect(store.state)
        }
        .onChange(of: tabReset) { _, _ in
            path = NavigationPath()
        }
    }

    private var search: some View {
        VStack(alignment: .leading, spacing: 16) {
            chipGrid {
                ForEach(addMeals) { meal in
                    chip(
                        title: meal.title,
                        identifier: meal.identifier,
                        selected: mealType == meal.type,
                    ) {
                        mealType = meal.type
                    }
                }
            }
            HStack(alignment: .center, spacing: 8) {
                TextField("food_query", text: $query)
                    .textFieldStyle(.roundedBorder)
                    .accessibilityIdentifier("addQuery")
                Button {
                    shelf = .all
                    Task { await searchFoods() }
                } label: {
                    Text("food_search")
                }
                .buttonStyle(.borderedProminent)
                .tint(addGreen)
                .accessibilityIdentifier("addSearch")
            }
            entryButton(title: "food_off_search", identifier: "addOffSearch") {
                shelf = .all
                Task { await searchOpenFoodFacts() }
            }
            if state.remoteFailure != nil {
                Text(remoteFailureTitle)
                    .foregroundStyle(.red)
                    .accessibilityIdentifier("addOffOffline")
            }
            entryButton(title: "barcode_open", identifier: "barcodeOpen") {
                path.append(AddPage.barcode)
            }
            entryButton(title: "camera_open", identifier: "cameraOpen") {
                path.append(AddPage.camera)
            }
            entryButton(title: "describe_open", identifier: "describeOpen") {
                path.append(AddPage.camera)
            }
            chipGrid {
                ForEach(AddShelf.allCases, id: \.self) { item in
                    chip(
                        title: item.title,
                        identifier: item.identifier,
                        selected: shelf == item,
                    ) {
                        shelf = item
                    }
                }
            }
            Text(shelf.title)
                .font(.headline)
                .accessibilityIdentifier("addShelf")
            shelfBody
        }
    }

    @ViewBuilder
    private var shelfBody: some View {
        switch shelf {
        case .all:
            ForEach(Array(state.results), id: \.id) { hit in
                Button {
                    Task { await open(foodId: hit.id) }
                } label: {
                    Text(hit.name)
                        .font(.body.weight(.semibold))
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(16)
                        .background(Color.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 20))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(hit.name)
                .accessibilityIdentifier("addFood")
            }
            ForEach(Array(state.remoteResults), id: \.code) { hit in
                Button {
                    Task { await pickRemote(code: hit.code) }
                } label: {
                    Text(hit.name)
                        .font(.body.weight(.semibold))
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(16)
                        .background(Color.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 20))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(hit.name)
                .accessibilityIdentifier("addOffHit")
            }
        case .myFoods:
            entryButton(title: "create_food", identifier: "createFoodOpen") {
                path.append(AddPage.createFood)
            }
            shelfNames(myFoods, identifier: "myFoodName")
        case .myMeals:
            entryButton(title: "create_meal", identifier: "createMealOpen") {
                path.append(AddPage.createMeal)
            }
            shelfNames(myMeals, identifier: "myMealName")
        case .scanned:
            shelfNames(scanned, identifier: "shelfName")
        case .described:
            shelfNames(described, identifier: "shelfName")
        }
    }

    @ViewBuilder
    private func shelfNames(_ names: [String], identifier: String) -> some View {
        if names.isEmpty {
            Text("food_empty")
                .foregroundStyle(.secondary)
        } else {
            ForEach(Array(names.enumerated()), id: \.offset) { _, name in
                Text(name)
                    .font(.body.weight(.semibold))
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(16)
                    .background(Color.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 20))
                    .accessibilityIdentifier(identifier)
            }
        }
    }

    @ViewBuilder
    private func entryButton(
        title: LocalizedStringKey,
        identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        if #available(iOS 26, *) {
            Button(action: action) {
                Text(title).frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(addGreen)
            .accessibilityIdentifier(identifier)
        } else {
            Button(action: action) {
                Text(title).frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(addGreen)
            .accessibilityIdentifier(identifier)
        }
    }

    private func detail(_ shown: ShownFood) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(mealTitle)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(shown.name)
                .font(.title2.weight(.semibold))
                .accessibilityIdentifier("addFoodName")
            logButton
            if let logged = state.logged, logged.foodId == shown.id {
                Text(verbatim: caloriesText(logged.calories))
                    .font(.largeTitle.weight(.semibold))
                    .foregroundStyle(addBright)
                    .accessibilityIdentifier("addLoggedCalories")
            }
        }
    }

    @ViewBuilder
    private var logButton: some View {
        if #available(iOS 26, *) {
            Button {
                Task { await logShownFood() }
            } label: {
                Text("food_log").frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(addGreen)
            .accessibilityIdentifier("addLog")
        } else {
            Button {
                Task { await logShownFood() }
            } label: {
                Text("food_log").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(addGreen)
            .accessibilityIdentifier("addLog")
        }
    }

    private var mealTitle: LocalizedStringKey {
        addMeals.first { meal in meal.type == mealType }?.title ?? "home_caption_breakfast"
    }

    private func chipGrid<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        LazyVGrid(
            columns: [GridItem(.adaptive(minimum: 108), spacing: 8)],
            alignment: .leading,
            spacing: 8,
            content: content,
        )
    }

    private func chip(
        title: LocalizedStringKey,
        identifier: String,
        selected: Bool,
        action: @escaping () -> Void,
    ) -> some View {
        Button(action: action) {
            Text(title)
                .font(.subheadline.weight(.semibold))
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .foregroundStyle(selected ? Color.white : addGreen)
                .background(selected ? addGreen : Color.white.opacity(0.72), in: Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(identifier)
    }

    private func pop() {
        if !path.isEmpty {
            path.removeLast()
        }
    }

    private var remoteFailureTitle: LocalizedStringKey {
        switch onEnum(of: state.remoteFailure) {
        case .unreadable:
            return "food_off_unreadable"
        default:
            return "food_off_needs_connection"
        }
    }

    private func searchFoods() async {
        try? await store.apply(
            intent: FoodLogIntentSearch(query: query, offset: 0, limit: 10),
        )
        state = store.state.value
    }

    private func searchOpenFoodFacts() async {
        try? await store.apply(
            intent: FoodLogIntentSearchOpenFoodFacts(query: query),
        )
        state = store.state.value
    }

    private func pickRemote(code: String) async {
        try? await store.apply(intent: FoodLogIntentPickRemote(code: code))
        state = store.state.value
        if let shown = state.shown {
            path.append(AddPage.detail(shown.id))
        }
    }

    private func open(foodId: Int64) async {
        try? await store.apply(intent: FoodLogIntentShowFood(foodId: foodId))
        state = store.state.value
        if state.shown?.id == foodId {
            path.append(AddPage.detail(foodId))
        }
    }

    private func logShownFood() async {
        guard let shown = state.shown else { return }
        try? await store.apply(
            intent: FoodLogIntentLogMeal(
                mealType: mealType,
                foodId: shown.id,
                servingId: shown.servingId,
                quantity: 1,
            ),
        )
        state = store.state.value
        onLogged()
    }

    private func loadShelves() {
        let loaded = readFoodShelves(databases: databases, clock: clock)
        myFoods = swiftNames(loaded.myFoods)
        myMeals = swiftNames(loaded.myMeals)
        scanned = swiftNames(loaded.scanned)
        described = swiftNames(loaded.described)
    }

    private func caloriesText(_ calories: Float) -> String {
        String(
            format: String(localized: "food_kcal"),
            locale: Locale(identifier: "en_US_POSIX"),
            Int(calories.rounded()),
        )
    }
}

private func addFoodStore(
    databases: InstalledDatabases,
    clock: KotlinClock,
) -> FoodLogStore {
    let foods = SqlDelightCustomFoodRepository(user: databases.user)
    return FoodLogStore(
        search: SqlDelightFoodSearch(database: databases.catalog),
        meals: SqlDelightMealLogRepository(catalog: databases.catalog, user: databases.user),
        clock: clock,
        nameSearch: HttpOpenFoodFactsNameSearch(
            baseUrl: BarcodeStoreKt.openFoodFactsBaseUrl,
            http: nameSearchClient(),
        ),
        customFoods: CustomFoodStore(
            foods: foods,
            ids: IncrementingIdGenerator(start: BarcodeStoreKt.barcodeFoodIdStart(foods: foods)),
            clock: clock,
        ),
        storedLog: SqlDelightStoredFoodLog(user: databases.user),
        userId: 1,
        io: IosEngineKt.iosIoDispatcher(),
    )
}

private func nameSearchClient() -> Ktor_client_coreHttpClient {
    let args = ProcessInfo.processInfo.arguments
    if args.contains("-OpenFoodFactsLocal") {
        return OpenFoodFactsProbeClientKt.openFoodFactsProbeClient(
            body: argument(after: "-OpenFoodFactsBody", in: args),
        )
    }
    return MealHttpClientKt.mealHttpClient(engine: IosEngineKt.iosHttpEngine())
}

private func argument(after flag: String, in args: [String]) -> String? {
    guard let index = args.firstIndex(of: flag) else {
        return nil
    }
    let next = args.index(after: index)
    guard next < args.endIndex else {
        return nil
    }
    let value = args[next]
    if value.hasPrefix("-") {
        return nil
    }
    return value
}

private func readFoodShelves(
    databases: InstalledDatabases,
    clock: KotlinClock,
) -> FoodShelves {
    let foods = SqlDelightCustomFoodRepository(user: databases.user).allFoods()
    let meals = CustomMealStore(
        meals: SqlDelightCustomMealRepository(
            catalog: databases.catalog,
            user: databases.user,
        ),
        clock: clock,
    ).meals()
    return FoodShelvesKt.foodShelves(foods: foods, meals: meals)
}

private func swiftNames(_ names: Any) -> [String] {
    if let values = names as? [String] {
        return values
    }
    if let values = names as? NSArray {
        return values.compactMap { value in value as? String }
    }
    return []
}
