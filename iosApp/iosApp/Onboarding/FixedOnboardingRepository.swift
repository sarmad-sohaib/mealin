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
        clock: SystemClockKt.systemClock(),
        opening: .gender,
        returnAfterGoal: false,
        startingWeightLb: 0,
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
        gender: current.gender,
        ageYears: current.ageYears,
        weightLb: current.weightLb,
        displayedWeightKg: current.displayedWeightKg,
        heightFeet: current.heightFeet,
        heightInches: current.heightInches,
        heightUnit: current.heightUnit,
        weightUnit: current.weightUnit,
        minimumAge: current.minimumAge,
        maximumAge: current.maximumAge,
        heightCmMinimum: current.heightCmMinimum,
        heightCmMaximum: current.heightCmMaximum,
        weightMinimum: current.weightMinimum,
        weightMaximum: current.weightMaximum,
        goal: current.goal,
        bmiWhole: current.bmiWhole,
        bmiTenth: current.bmiTenth,
        bmiCategory: current.bmiCategory,
        loseInsight: current.loseInsight,
        gainInsight: current.gainInsight,
        shapeInsight: current.shapeInsight,
        displayedTargetWeight: current.displayedTargetWeight,
        rulerMinimum: current.rulerMinimum,
        rulerMaximum: current.rulerMaximum,
        paceWhole: current.paceWhole,
        paceFraction: current.paceFraction,
        paceMinWhole: current.paceMinWhole,
        paceMinFraction: current.paceMinFraction,
        paceMaxWhole: current.paceMaxWhole,
        paceMaxFraction: current.paceMaxFraction,
        deltaWeight: current.deltaWeight,
        reachMonth: current.reachMonth,
        reachDay: current.reachDay,
        mealCount: current.mealCount,
        mealStop: current.mealStop,
        dietQuality: current.dietQuality,
        dietStop: current.dietStop,
        activityStop: current.activityStop,
        daysEarly: current.daysEarly,
        durationWeeks: current.durationWeeks,
        planBeat: current.planBeat,
        openToday: current.openToday,
        storedTargetLb: current.storedTargetLb,
        goalReturned: current.goalReturned,
    )
}
