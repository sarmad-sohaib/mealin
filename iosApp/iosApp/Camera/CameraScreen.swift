import SwiftUI
import SharedLogic

// Suspend call: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// No store: docs/decisions/2026-12-06-ios-camera-shows-the-recognizer-food-name.md
// No expect/actual: docs/decisions/2026-11-27-expect-actual-catalog-copy.md
// Pattern: docs/examples/ios-log-water.md
// The food name is Foods.combinedName.
// The view does not parse JSON and does not recompute calories.

struct CameraScreen: View {
    private let recognizer: FoodRecognizer
    @State private var prompt = ""
    @State private var foodName = ""
    @State private var recordedIntent = ""

    init(recognizer: FoodRecognizer) {
        self.recognizer = recognizer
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
                        await describe(text)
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
                        await scan(photo)
                    }
                } label: {
                    Text("camera_scan")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .accessibilityIdentifier("cameraScan")
                Text(verbatim: placed(foodName))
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
    }

    private func describe(_ prompt: String) async {
        do {
            let result = try await recognizer.describe(prompt: prompt)
            foodName = combinedName(result)
        } catch {
            foodName = ""
        }
    }

    private func scan(_ photo: KotlinByteArray) async {
        do {
            let result = try await recognizer.scan(photo: photo)
            foodName = combinedName(result)
        } catch {
            foodName = ""
        }
    }

    private func combinedName(_ result: RecognizerResult) -> String {
        switch onEnum(of: result) {
        case .foods(let foods):
            return foods.combinedName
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
