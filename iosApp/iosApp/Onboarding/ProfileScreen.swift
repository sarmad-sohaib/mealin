import SwiftUI
import SharedLogic

// Profile: docs/decisions/2026-12-07-profile-is-one-onboarding-step.md
// Goal: docs/decisions/2026-12-07-goal-pages-stay-on-the-onboarding-store.md
// Plan: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The numbers and unit codes are already on OnboardingState. This screen does not convert them.

private let profileDeepGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)
private let profileBrightGreen = Color(red: 0x22 / 255.0, green: 0xC5 / 255.0, blue: 0x5E / 255.0)
private let profileBackground = Color(red: 0xF4 / 255.0, green: 0xFB / 255.0, blue: 0xF7 / 255.0)
private let profilePartBeatNanoseconds: UInt64 = 3_200_000_000

private enum ProfileSheet: String, Identifiable {
    case gender
    case age
    case height
    case weight

    var id: String { rawValue }
}

struct ProfileScreen: View {
    @State private var held: HeldStore<OnboardingStore, OnboardingState>
    @State private var showBody = false
    @State private var sheet: ProfileSheet?
    @State private var tail: Task<Void, Never>?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var store: OnboardingStore { held.store }
    private var state: OnboardingState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(store: OnboardingStore) {
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        content
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(profileBackground)
            .task {
                held.collect(store.state)
            }
            .task {
                try? await Task.sleep(nanoseconds: profilePartBeatNanoseconds)
                if !Task.isCancelled {
                    showBody = true
                }
            }
            .task(id: state.step.name) {
                let intent: OnboardingIntent?
                switch state.step.name {
                case "PartTwo":
                    intent = OnboardingIntentShowGoals()
                case "PartThree":
                    intent = OnboardingIntentShowDiet()
                case "PartFour":
                    intent = OnboardingIntentShowPlan()
                default:
                    intent = nil
                }
                guard let intent else { return }
                try? await Task.sleep(nanoseconds: profilePartBeatNanoseconds)
                if !Task.isCancelled {
                    send(intent)
                }
            }
    }

    @ViewBuilder
    private var content: some View {
        if state.step.name == "PartTwo" {
            partHeading(
                label: String(localized: "profile_part"),
                title: String(localized: "profile_part_title"),
                labelIdentifier: "profilePart",
                titleIdentifier: "profilePartTitle",
            )
        } else if state.step.name == "PartThree" {
            partHeading(
                label: String(localized: "goal_part"),
                title: String(localized: "goal_part_title"),
                labelIdentifier: "goalPart",
                titleIdentifier: "goalPartTitle",
            )
        } else if state.step.name == "PartFour" {
            partHeading(
                label: state.goal == "MaintainWeight"
                    ? String(localized: "goal_part")
                    : String(localized: "plan_part"),
                title: String(localized: "plan_part_title"),
                labelIdentifier: "planPart",
                titleIdentifier: "planPartTitle",
            )
        } else if planStep(state.step.name) {
            PlanScreen(state: state) { intent in
                send(intent)
            }
        } else if goalStep(state.step.name) {
            GoalScreen(state: state) { intent in
                send(intent)
            }
        } else if !showBody {
            partHeading(
                label: String(localized: "start_part"),
                title: String(localized: "start_part_title"),
                labelIdentifier: "startPart",
                titleIdentifier: "startPartTitle",
            )
        } else {
            form
        }
    }

    private func partHeading(
        label: String,
        title: String,
        labelIdentifier: String,
        titleIdentifier: String,
    ) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(label)
                .font(.title2.weight(.semibold))
                .foregroundStyle(profileBrightGreen)
                .accessibilityIdentifier(labelIdentifier)
            Text(title)
                .font(.largeTitle.weight(.semibold))
                .accessibilityIdentifier(titleIdentifier)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .padding(32)
        .transition(reduceMotion ? .opacity : .move(edge: .bottom).combined(with: .opacity))
    }

    private var form: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 16) {
                ScrollView {
                    VStack(alignment: .leading, spacing: 12) {
                        Text(String(localized: "profile_title"))
                            .font(.title.weight(.semibold))
                            .accessibilityIdentifier("profileTitle")
                        Text(String(localized: "profile_subtitle"))
                            .font(.body)
                            .foregroundStyle(.secondary)
                            .accessibilityIdentifier("profileSubtitle")
                        card(
                            label: String(localized: "profile_gender"),
                            value: genderText,
                            identifier: "profileGender",
                            open: .gender,
                        )
                        card(
                            label: String(localized: "profile_age"),
                            value: formatted("profile_age_value", Int(state.ageYears)),
                            identifier: "profileAge",
                            open: .age,
                        )
                        card(
                            label: String(localized: "profile_height"),
                            value: heightText,
                            identifier: "profileHeight",
                            open: .height,
                        )
                        card(
                            label: String(localized: "profile_weight"),
                            value: weightText,
                            identifier: "profileWeight",
                            open: .weight,
                        )
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                nextButton
            }
            .padding(24)
            if let sheet {
                Color.black.opacity(0.32)
                    .ignoresSafeArea()
                    .onTapGesture { self.sheet = nil }
                picker(sheet)
            }
        }
    }

    private func card(
        label: String,
        value: String,
        identifier: String,
        open: ProfileSheet,
    ) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Text(label)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                Spacer()
                Text("✎")
                    .foregroundStyle(profileBrightGreen)
            }
            Text(value)
                .font(.title2.weight(.semibold))
                .accessibilityIdentifier(identifier)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .contentShape(Rectangle())
        .onTapGesture { sheet = open }
        .profileCard()
    }

    @ViewBuilder
    private var nextButton: some View {
        if #available(iOS 26, *) {
            Button {
                send(OnboardingIntentNext())
            } label: {
                Text(String(localized: "onboarding_next")).frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(profileDeepGreen)
            .accessibilityIdentifier("profileNext")
        } else {
            Button {
                send(OnboardingIntentNext())
            } label: {
                Text(String(localized: "onboarding_next")).frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(profileDeepGreen)
            .accessibilityIdentifier("profileNext")
        }
    }

    private func picker(_ sheet: ProfileSheet) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(sheetTitle(sheet))
                .font(.title2.weight(.semibold))
                .accessibilityIdentifier("profileSheetTitle")
            Text(sheetValue(sheet))
                .font(.largeTitle.weight(.semibold))
                .foregroundStyle(profileDeepGreen)
            switch sheet {
            case .gender:
                pickerButton("profile_male", "profilePickMale") {
                    self.sheet = nil
                    send(OnboardingIntentSetGender(gender: "MALE"))
                }
                pickerButton("profile_female", "profilePickFemale") {
                    self.sheet = nil
                    send(OnboardingIntentSetGender(gender: "FEMALE"))
                }
            case .age:
                stepper(minus: "profileAgeMinus", plus: "profileAgePlus") { delta in
                    send(OnboardingIntentSetAge(ageYears: state.ageYears + delta))
                }
            case .height:
                unitRow(
                    leftKey: "profile_unit_cm",
                    leftIdentifier: "profileUnitCm",
                    leftSelected: state.heightUnit != "ft",
                    rightKey: "profile_unit_ft",
                    rightIdentifier: "profileUnitFt",
                    rightSelected: state.heightUnit == "ft",
                    onLeft: { setUnits(weight: weightCode, height: "cm") },
                    onRight: { setUnits(weight: weightCode, height: "ft") },
                )
                stepper(minus: "profileHeightMinus", plus: "profileHeightPlus") { delta in
                    let next = OnboardingStoreKt.steppedProfileHeight(
                        currentCm: state.heightCm,
                        heightUnit: state.heightUnit,
                        delta: delta,
                    )
                    send(OnboardingIntentSetHeight(heightCm: next))
                }
            case .weight:
                unitRow(
                    leftKey: "profile_unit_lb",
                    leftIdentifier: "profileUnitLb",
                    leftSelected: state.weightUnit != "kg",
                    rightKey: "profile_unit_kg",
                    rightIdentifier: "profileUnitKg",
                    rightSelected: state.weightUnit == "kg",
                    onLeft: { setUnits(weight: "lb", height: heightCode) },
                    onRight: { setUnits(weight: "kg", height: heightCode) },
                )
                stepper(minus: "profileWeightMinus", plus: "profileWeightPlus") { delta in
                    if state.weightUnit == "kg" {
                        send(OnboardingIntentSetWeightKg(weightKg: Float(state.displayedWeightKg + delta)))
                    } else {
                        send(OnboardingIntentSetWeightLb(weightLb: KotlinInt(int: state.weightLb + delta)))
                    }
                }
            }
            pickerButton("profile_done", "profilePickerDone") {
                self.sheet = nil
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(.white, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
    }

    private func pickerButton(
        _ key: String,
        _ identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        Button(action: action) {
            Text(String(localized: String.LocalizationValue(key)))
                .frame(maxWidth: .infinity)
        }
        .buttonStyle(.borderedProminent)
        .tint(profileDeepGreen)
        .accessibilityIdentifier(identifier)
    }

    private func stepper(
        minus: String,
        plus: String,
        change: @escaping (Int32) -> Void,
    ) -> some View {
        HStack(spacing: 12) {
            Button {
                change(-1)
            } label: {
                Text(String(localized: "profile_minus")).frame(maxWidth: .infinity)
            }
            .buttonStyle(.bordered)
            .accessibilityIdentifier(minus)
            Button {
                change(1)
            } label: {
                Text(String(localized: "profile_plus")).frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(profileDeepGreen)
            .accessibilityIdentifier(plus)
        }
    }

    private func unitRow(
        leftKey: String,
        leftIdentifier: String,
        leftSelected: Bool,
        rightKey: String,
        rightIdentifier: String,
        rightSelected: Bool,
        onLeft: @escaping () -> Void,
        onRight: @escaping () -> Void,
    ) -> some View {
        HStack(spacing: 12) {
            unitButton(leftKey, leftIdentifier, selected: leftSelected, action: onLeft)
            unitButton(rightKey, rightIdentifier, selected: rightSelected, action: onRight)
        }
    }

    private func unitButton(
        _ key: String,
        _ identifier: String,
        selected: Bool,
        action: @escaping () -> Void,
    ) -> some View {
        Group {
            if selected {
                Button(action: action) {
                    Text(String(localized: String.LocalizationValue(key)))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .tint(profileDeepGreen)
            } else {
                Button(action: action) {
                    Text(String(localized: String.LocalizationValue(key)))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .tint(profileDeepGreen)
            }
        }
        .accessibilityIdentifier(identifier)
    }

    private var genderText: String {
        if state.gender == "FEMALE" {
            return String(localized: "profile_female")
        }
        return String(localized: "profile_male")
    }

    private var heightText: String {
        if state.heightUnit == "ft" {
            return String(
                format: String(localized: "profile_height_ft"),
                Int(state.heightFeet),
                Int(state.heightInches),
            )
        }
        return formatted("profile_height_cm", Int(state.heightCm))
    }

    private var weightText: String {
        if state.weightUnit == "kg" {
            return formatted("profile_weight_kg", Int(state.displayedWeightKg))
        }
        return formatted("profile_weight_lb", Int(state.weightLb))
    }

    private var weightCode: String {
        state.weightUnit.isEmpty ? "lb" : state.weightUnit
    }

    private var heightCode: String {
        state.heightUnit.isEmpty ? "cm" : state.heightUnit
    }

    private func sheetTitle(_ sheet: ProfileSheet) -> String {
        switch sheet {
        case .gender:
            return String(localized: "profile_gender_title")
        case .age:
            return String(localized: "profile_age_title")
        case .height:
            return String(localized: "profile_height_title")
        case .weight:
            return String(localized: "profile_weight_title")
        }
    }

    private func sheetValue(_ sheet: ProfileSheet) -> String {
        switch sheet {
        case .gender:
            return genderText
        case .age:
            return formatted("profile_age_value", Int(state.ageYears))
        case .height:
            return heightText
        case .weight:
            return weightText
        }
    }

    private func formatted(_ key: String, _ value: Int) -> String {
        String(format: String(localized: String.LocalizationValue(key)), value)
    }

    private func setUnits(weight: String, height: String) {
        send(
            OnboardingIntentSetUnits(
                weightUnit: weight,
                waterUnit: "ml",
                heightUnit: height,
            ),
        )
    }

    private func planStep(_ name: String) -> Bool {
        name == "ActivityLevel" ||
            name == "Meals" ||
            name == "MealQuality" ||
            name == "PredictedWeight" ||
            name == "PlanProgress" ||
            name == "PlanResult"
    }

    private func goalStep(_ name: String) -> Bool {
        name == "MainGoal" || name == "TargetWeight" || name == "Pace" || name == "Achievable"
    }

    private func send(_ intent: OnboardingIntent) {
        let previous = tail
        tail = Task {
            await previous?.value
            try? await store.apply(intent: intent)
        }
    }
}

private extension View {
    @ViewBuilder
    func profileCard() -> some View {
        if #available(iOS 26, *) {
            self.glassEffect(.regular, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        } else {
            self.background(.white, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        }
    }
}
