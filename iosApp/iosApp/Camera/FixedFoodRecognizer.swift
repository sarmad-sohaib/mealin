import SharedLogic

// Recognizer: docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md
// Screen: docs/decisions/2026-12-06-ios-camera-shows-the-recognizer-food-name.md
// The camera route passes this recognizer into CameraStore.
// This returns the foods result FoodRecognizerTest builds.
// It does not parse recorded.json and it does not recompute calories.
// SKIE names the suspend witnesses __describe and __scan.
// The view calls describe and scan.

final class FixedFoodRecognizer: FoodRecognizer {
    func __describe(prompt: String) async throws -> any RecognizerResult {
        recordedFoods()
    }

    func __scan(photo: KotlinByteArray) async throws -> any RecognizerResult {
        recordedFoods()
    }
}

func makeCameraStore() -> CameraStore {
    CameraStore(recognizer: FixedFoodRecognizer())
}

func fixturePhoto() -> KotlinByteArray {
    let photo = KotlinByteArray(size: 3)
    photo.set(index: 0, value: 1)
    photo.set(index: 1, value: 2)
    photo.set(index: 2, value: 3)
    return photo
}

func recordedPhoto(_ photo: KotlinByteArray) -> String {
    var parts: [String] = []
    var index: Int32 = 0
    while index < photo.size {
        parts.append(String(photo.get(index: index)))
        index += 1
    }
    return "Scan " + parts.joined(separator: " ")
}

private func recordedFoods() -> RecognizerResultFoods {
    RecognizerResultFoods(
        combinedName: "Oats and milk",
        rows: [
            RecognizedFood(
                name: "Oats",
                caloriesPer100g: 100,
                proteinPer100g: 17,
                fatPer100g: 7,
                carbsPer100g: 66,
                grams: 40,
            ),
        ],
    )
}
