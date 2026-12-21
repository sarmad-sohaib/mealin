import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Store: docs/decisions/2026-12-07-ios-camera-collects-the-camera-store.md
// No expect/actual: docs/decisions/2026-11-27-expect-actual-catalog-copy.md
// Pattern: docs/examples/ios-log-water.md
// The food name is already on CameraState.

struct CameraScreen: View {
    @State private var held: HeldStore<CameraStore, CameraState>
    @State private var prompt: String
    @State private var recordedIntent = ""

    private var store: CameraStore { held.store }
    private var state: CameraState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(store: CameraStore) {
        let initial = store.state.value
        _held = State(initialValue: HeldStore(store: store, state: initial))
        _prompt = State(initialValue: initial.prompt)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                TextField("camera_describe", text: $prompt)
                    .textFieldStyle(.roundedBorder)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .accessibilityIdentifier("cameraDescribe")
                Button {
                    let text = prompt
                    recordedIntent = "Describe \(text)"
                    Task {
                        await send(CameraIntentDescribe(prompt: text))
                    }
                } label: {
                    Text("camera_analyze")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("cameraAnalyze")
                Button {
                    let photo = fixturePhoto()
                    recordedIntent = recordedPhoto(photo)
                    Task {
                        await send(CameraIntentScan(photo: photo))
                    }
                } label: {
                    Text("camera_scan")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .accessibilityIdentifier("cameraScan")
                Text(verbatim: foodName(state))
                    .font(.title2)
                    .frame(maxWidth: .infinity, minHeight: 18, alignment: .leading)
                    .accessibilityIdentifier("cameraFoodName")
                Text(recordedIntent)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("cameraRecordedIntent")
            }
            .padding()
            .accessibilityElement(children: .contain)
        }
        .navigationTitle("camera_title")
        .task {
            held.collect(store.state)
        }
    }

    private func send(_ intent: CameraIntent) async {
        do {
            try await store.apply(intent: intent)
        } catch {
            return
        }
    }

    private func foodName(_ state: CameraState) -> String {
        guard let result = state.result else {
            return ""
        }
        switch onEnum(of: result) {
        case .foods(let foods):
            return placed(foods.combinedName)
        case .failed:
            return ""
        }
    }

    private func placed(_ name: String) -> String {
        guard !name.isEmpty else {
            return ""
        }
        let format = String(localized: "camera_food_name")
        return String(format: format, locale: Locale(identifier: "en_US_POSIX"), name)
    }
}
