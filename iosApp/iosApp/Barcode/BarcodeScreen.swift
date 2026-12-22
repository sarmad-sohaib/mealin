import SwiftUI
import SharedLogic

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The calorie line is logged.calories. This file does not calculate it.

private let barcodeGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)
private let barcodeBright = Color(red: 0x22 / 255.0, green: 0xC5 / 255.0, blue: 0x5E / 255.0)

struct BarcodeScreen: View {
    let databases: InstalledDatabases
    let mealType: String
    let onBack: () -> Void
    let onLogged: () -> Void
    @State private var held: HeldStore<BarcodeStore, BarcodeState>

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
        let store = makeBarcodeStore(databases: databases)
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    private var store: BarcodeStore { held.store }
    private var barcodeState: BarcodeState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("barcode_title")
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("barcodeTitle")
                backButton
                scanButton
                if !barcodeState.name.isEmpty {
                    Text(barcodeState.name)
                        .font(.title2.weight(.semibold))
                        .accessibilityIdentifier("barcodeFoodName")
                    logButton
                }
                if let failure = barcodeState.failure {
                    Text(failureTitle(failure))
                        .foregroundStyle(.red)
                        .accessibilityIdentifier("barcodeFailure")
                }
                if let logged = barcodeState.logged, logged.foodId == barcodeState.foodId, barcodeState.foodId != 0 {
                    Text(verbatim: caloriesText(logged.calories))
                        .font(.largeTitle.weight(.semibold))
                        .foregroundStyle(barcodeBright)
                        .accessibilityIdentifier("barcodeLoggedCalories")
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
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
        .tint(barcodeGreen)
        .accessibilityIdentifier("barcodeBack")
    }

    @ViewBuilder
    private var scanButton: some View {
        if #available(iOS 26, *) {
            Button {
                Task { await scan() }
            } label: {
                Text("barcode_scan").frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(barcodeGreen)
            .accessibilityIdentifier("barcodeScan")
        } else {
            Button {
                Task { await scan() }
            } label: {
                Text("barcode_scan").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(barcodeGreen)
            .accessibilityIdentifier("barcodeScan")
        }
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
            .tint(barcodeGreen)
            .accessibilityIdentifier("barcodeLog")
        } else {
            Button {
                Task { await logFood() }
            } label: {
                Text("food_log").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(barcodeGreen)
            .accessibilityIdentifier("barcodeLog")
        }
    }

    private func scan() async {
        try? await store.apply(intent: BarcodeIntentScan())
        barcodeState = store.state.value
    }

    private func logFood() async {
        try? await store.apply(intent: BarcodeIntentLog(mealType: mealType))
        barcodeState = store.state.value
        if barcodeState.logged != nil {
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

private func failureTitle(_ failure: BarcodeFailure) -> LocalizedStringKey {
    if failure is BarcodeFailureBarcodeNotFound {
        return "barcode_not_found"
    }
    if failure is BarcodeFailureUnreadable {
        return "barcode_unreadable"
    }
    return "barcode_transport"
}
