import Foundation
import SharedLogic

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The screen shows OnboardingState.calorieBudget. Nothing here calls the budget function.

final class FixedOnboardingRepository: NSObject, OnboardingRepository {
    func profile() -> SavedProfile? {
        nil
    }

    func insertProfile(profile: SavedProfile?) {
    }
}

func makeOnboardingStore() -> OnboardingStore {
    OnboardingStore(
        repository: FixedOnboardingRepository(),
        locale: AppLocale(languageTag: Locale.current.identifier(.bcp47)),
    )
}

func onboardingFixtureBudget() -> Int32? {
    let arguments = ProcessInfo.processInfo.arguments
    guard let flag = arguments.firstIndex(of: "-OnboardingBudget") else {
        return nil
    }
    let valueIndex = arguments.index(after: flag)
    guard valueIndex < arguments.endIndex, let budget = Int32(arguments[valueIndex]) else {
        return nil
    }
    return budget
}

func fedOnboardingState(store: OnboardingStore, budget: Int32) -> OnboardingState {
    let current = store.state.value
    return OnboardingState(
        step: OnboardingStep.finished,
        heightCm: current.heightCm,
        activityLevel: current.activityLevel,
        waterTargetMillilitres: current.waterTargetMillilitres,
        targetWeightLb: current.targetWeightLb,
        calorieBudget: budget,
        languageCode: current.languageCode,
        saved: current.saved,
    )
}
