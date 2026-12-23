import Foundation
import SharedLogic

// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// The journey passes a fixed recognizer. A normal launch does not call Gemini.

func cameraUsesFixedRecognizer() -> Bool {
    ProcessInfo.processInfo.arguments.contains("-CameraFixed")
}

@MainActor
func makeAddCameraStore(
    databases: InstalledDatabases,
    clock: KotlinClock,
) -> CameraStore {
    let recognizer: any FoodRecognizer = if cameraUsesFixedRecognizer() {
        FixedFoodRecognizer()
    } else {
        ClosedFoodRecognizer()
    }
    return CameraStore(
        recognizer: recognizer,
        storedLog: SqlDelightStoredFoodLog(user: databases.user),
        clock: clock,
    )
}

final class ClosedFoodRecognizer: FoodRecognizer {
    func __describe(prompt: String) async throws -> any RecognizerResult {
        RecognizerResultFailed(code: RecognizerErrorTransport())
    }

    func __scan(photo: KotlinByteArray) async throws -> any RecognizerResult {
        RecognizerResultFailed(code: RecognizerErrorTransport())
    }
}
