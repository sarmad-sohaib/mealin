import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The budget on the last step is the calorieBudget already on OnboardingState.

struct OnboardingScreen: View {
    private let store: OnboardingStore
    private let keepsFedBudget: Bool
    @State private var state: OnboardingState
    @State private var recordedIntent = ""

    init(store: OnboardingStore) {
        self.store = store
        if let budget = onboardingFixtureBudget() {
            keepsFedBudget = true
            _state = State(initialValue: fedOnboardingState(store: store, budget: budget))
        } else {
            keepsFedBudget = false
            _state = State(initialValue: store.state.value)
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(LocalizedStringKey(stepKey(state.step)))
                    .font(.title2)
                    .accessibilityIdentifier("onboardingStep")
                Text(budgetText(state.calorieBudget))
                    .font(.title)
                    .accessibilityIdentifier("onboardingBudget")
                Button {
                    let intent = OnboardingIntentNext()
                    recordedIntent = recorded(intent)
                    Task {
                        await send(intent)
                    }
                } label: {
                    Text("onboarding_next")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("onboardingNext")
                Text(recordedIntent)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("onboardingRecordedIntent")
            }
            .padding()
            .accessibilityElement(children: .contain)
        }
        .navigationTitle("onboarding_title")
        .task {
            if keepsFedBudget {
                return
            }
            for await next in store.state {
                state = next
            }
        }
    }

    private func send(_ intent: OnboardingIntent) async {
        recordedIntent = recorded(intent)
        do {
            try await store.apply(intent: intent)
        } catch {
            recordedIntent = recorded(intent)
        }
    }

    private func recorded(_ intent: OnboardingIntent) -> String {
        switch onEnum(of: intent) {
        case .setGender(_):
            return "SetGender"
        case .setAge(_):
            return "SetAge"
        case .setHeight(_):
            return "SetHeight"
        case .setWeightLb(_):
            return "SetWeightLb"
        case .setWeightKg(_):
            return "SetWeightKg"
        case .setGoal(_):
            return "SetGoal"
        case .setActivity(_):
            return "SetActivity"
        case .setUnits(_):
            return "SetUnits"
        case .setWeeks(_):
            return "SetWeeks"
        case .next(_):
            return "Next"
        case .finish(_):
            return "Finish"
        }
    }

    private func stepKey(_ step: OnboardingStep) -> String {
        switch step.name {
        case "Gender":
            return "onboarding_step_gender"
        case "Age":
            return "onboarding_step_age"
        case "Height":
            return "onboarding_step_height"
        case "Weight":
            return "onboarding_step_weight"
        case "Goal":
            return "onboarding_step_goal"
        case "Activity":
            return "onboarding_step_activity"
        case "Units":
            return "onboarding_step_units"
        case "Weeks":
            return "onboarding_step_weeks"
        case "Finished":
            return "onboarding_step_finished"
        default:
            return step.name
        }
    }

    private func budgetText(_ value: Int32) -> String {
        String(
            format: String(localized: "onboarding_budget"),
            locale: Locale(identifier: "en_US_POSIX"),
            value,
        )
    }
}
