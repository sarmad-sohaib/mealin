import SwiftUI
import SharedLogic

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The calorie line is logged.calories. This file does not calculate it.

private let cameraGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)
private let cameraBright = Color(red: 0x22 / 255.0, green: 0xC5 / 255.0, blue: 0x5E / 255.0)

struct AddCameraScreen: View {
    let databases: InstalledDatabases
    let mealType: String
    let onBack: () -> Void
    let onLogged: () -> Void
    @State private var held: HeldStore<CameraStore, CameraState>
    @State private var prompt = ""
    @FocusState private var promptFocused: Bool

    @MainActor
    init(
        databases: InstalledDatabases,
        mealType: String,
        onBack: @escaping () -> Void,
        onLogged: @escaping () -> Void,
    ) {
        self.databases = databases
        self.mealType = mealType
        self.onBack = onBack
        self.onLogged = onLogged
        let store = makeAddCameraStore(databases: databases)
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    private var store: CameraStore { held.store }
    private var cameraState: CameraState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("camera_heading")
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("cameraHeading")
                backButton
                TextField("camera_describe", text: $prompt)
                    .textFieldStyle(.roundedBorder)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .submitLabel(.done)
                    .focused($promptFocused)
                    .accessibilityIdentifier("cameraPrompt")
                analyzeButton
                scanButton
                let name = foodName(cameraState)
                if !name.isEmpty {
                    Text(name)
                        .font(.title2.weight(.semibold))
                        .accessibilityIdentifier("cameraFoodName")
                    logButton
                }
                if let failure = failureTitle(cameraState) {
                    Text(failure)
                        .foregroundStyle(.red)
                        .accessibilityIdentifier("cameraFailure")
                }
                if let logged = cameraState.logged {
                    Text(verbatim: caloriesText(logged.calories))
                        .font(.largeTitle.weight(.semibold))
                        .foregroundStyle(cameraBright)
                        .accessibilityIdentifier("cameraLoggedCalories")
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scrollDismissesKeyboard(.immediately)
        .background(Color(red: 0xF4 / 255.0, green: 0xFB / 255.0, blue: 0xF7 / 255.0))
        .task {
            held.collect(store.state)
        }
    }

    @ViewBuilder
    private var backButton: some View {
        Button(action: onBack) {
            Text("home_back").frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
        .tint(cameraGreen)
        .accessibilityIdentifier("cameraBack")
    }

    @ViewBuilder
    private var analyzeButton: some View {
        if #available(iOS 26, *) {
            Button {
                Task { await describe() }
            } label: {
                Text("camera_analyze").frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(cameraGreen)
            .accessibilityIdentifier("cameraAnalyze")
        } else {
            Button {
                Task { await describe() }
            } label: {
                Text("camera_analyze").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(cameraGreen)
            .accessibilityIdentifier("cameraAnalyze")
        }
    }

    @ViewBuilder
    private var scanButton: some View {
        Button {
            Task { await scan() }
        } label: {
            Text("camera_scan").frame(maxWidth: .infinity)
        }
        .buttonStyle(.borderedProminent)
        .tint(cameraGreen)
        .accessibilityIdentifier("cameraScan")
    }

    @ViewBuilder
    private var logButton: some View {
        if #available(iOS 26, *) {
            Button {
                Task { await logFood() }
            } label: {
                Text("food_log").frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(cameraGreen)
            .accessibilityIdentifier("cameraLog")
        } else {
            Button {
                Task { await logFood() }
            } label: {
                Text("food_log").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(cameraGreen)
            .accessibilityIdentifier("cameraLog")
        }
    }

    private func describe() async {
        promptFocused = false
        try? await store.apply(intent: CameraIntentDescribe(prompt: prompt))
        cameraState = store.state.value
    }

    private func scan() async {
        try? await store.apply(intent: CameraIntentScan(photo: fixturePhoto()))
        cameraState = store.state.value
    }

    private func logFood() async {
        try? await store.apply(intent: CameraIntentLog(mealType: mealType))
        cameraState = store.state.value
        if cameraState.logged != nil {
            onLogged()
        }
    }

    private func caloriesText(_ calories: Float) -> String {
        String(
            format: String(localized: "food_kcal"),
            locale: Locale(identifier: "en_US_POSIX"),
            Int(calories.rounded()),
        )
    }
}

private func foodName(_ state: CameraState) -> String {
    guard let result = state.result else {
        return ""
    }
    switch onEnum(of: result) {
    case .foods(let foods):
        return foods.combinedName
    case .failed:
        return ""
    }
}

private func failureTitle(_ state: CameraState) -> LocalizedStringKey? {
    guard let result = state.result else {
        return nil
    }
    switch onEnum(of: result) {
    case .foods:
        return nil
    case .failed(let failed):
        switch onEnum(of: failed.code) {
        case .noFood:
            return "camera_no_food"
        case .invalidNutrition:
            return "camera_invalid"
        case .unreadable:
            return "camera_unreadable"
        case .transport:
            return "camera_transport"
        }
    }
}
