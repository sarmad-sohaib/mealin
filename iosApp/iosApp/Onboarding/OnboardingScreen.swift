import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The budget on the last step is the calorieBudget already on OnboardingState.

struct OnboardingScreen: View {
    private let keepsFedBudget: Bool
    @State private var held: HeldStore<OnboardingStore, OnboardingState>
    @State private var recordedIntent = ""
    @State private var tail: Task<Void, Never>?

    private var store: OnboardingStore { held.store }
    private var state: OnboardingState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(store: OnboardingStore) {
        if let budget = onboardingFixtureBudget() {
            keepsFedBudget = true
            _held = State(initialValue: HeldStore(
                store: store,
                state: fedOnboardingState(store: store, budget: budget),
            ))
        } else {
            keepsFedBudget = false
            _held = State(initialValue: HeldStore(store: store, state: store.state.value))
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
                valueControls
                Button {
                    let intent: OnboardingIntent = state.step.name == "Weeks"
                        ? OnboardingIntentFinish()
                        : OnboardingIntentNext()
                    enqueue(intent)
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
            held.collect(store.state)
        }
    }

    @ViewBuilder
    private var valueControls: some View {
        switch state.step.name {
        case "Gender":
            valueButton("MALE", OnboardingIntentSetGender(gender: "MALE"))
        case "Age":
            valueButton("30", OnboardingIntentSetAge(ageYears: 30))
        case "Height":
            valueButton("180", OnboardingIntentSetHeight(heightCm: 180))
        case "Weight":
            Button {
                enqueue(OnboardingIntentSetWeightLb(weightLb: KotlinInt(int: 180)))
                enqueue(OnboardingIntentSetWeightKg(weightKg: 70))
            } label: {
                Text("70 kg")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.bordered)
        case "Goal":
            valueButton("LooseWeight", OnboardingIntentSetGoal(goal: "LooseWeight"))
        case "Activity":
            valueButton("MOSTLY_SEATED", OnboardingIntentSetActivity(activityLevel: "MOSTLY_SEATED"))
        case "Units":
            valueButton(
                "lb ml cm",
                OnboardingIntentSetUnits(weightUnit: "lb", waterUnit: "ml", heightUnit: "cm"),
            )
        case "Weeks":
            valueButton("12", OnboardingIntentSetWeeks(weeks: 12))
        default:
            EmptyView()
        }
    }

    private func valueButton(_ title: String, _ intent: OnboardingIntent) -> some View {
        Button {
            enqueue(intent)
        } label: {
            Text(title)
                .frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
    }

    private func enqueue(_ intent: OnboardingIntent) {
        recordedIntent = recorded(intent)
        let previous = tail
        tail = Task {
            await previous?.value
            await send(intent)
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
        case .setTargetDisplay(_):
            return "SetTargetDisplay"
        case .setPaceHundredths(_):
            return "SetPaceHundredths"
        case .showGoals(_):
            return "ShowGoals"
        case .setMealStop(_):
            return "SetMealStop"
        case .setDietQuality(_):
            return "SetDietQuality"
        case .showDiet(_):
            return "ShowDiet"
        case .showPlan(_):
            return "ShowPlan"
        case .advancePlan(_):
            return "AdvancePlan"
        case .openToday(_):
            return "OpenToday"
        case .back(_):
            return "Back"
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
