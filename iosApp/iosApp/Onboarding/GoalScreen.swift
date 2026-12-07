import SwiftUI
import SharedLogic

// Goal: docs/decisions/2026-12-07-goal-pages-stay-on-the-onboarding-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The numbers on screen are already on OnboardingState. This screen does not convert them.

private let goalDeepGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)
private let goalBrightGreen = Color(red: 0x22 / 255.0, green: 0xC5 / 255.0, blue: 0x5E / 255.0)

struct GoalScreen: View {
    let state: OnboardingState
    let send: (OnboardingIntent) -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            ProgressView(value: progress)
                .tint(goalBrightGreen)
                .accessibilityIdentifier("goalProgress")
            Button {
                send(OnboardingIntentBack())
            } label: {
                Text(String(localized: "goal_back"))
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.bordered)
            .tint(goalDeepGreen)
            .accessibilityIdentifier("goalBack")
            page
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            if state.step.name != "MainGoal" || !state.goal.isEmpty {
                nextButton
            }
        }
        .padding(24)
        .animation(reduceMotion ? .easeOut(duration: 0.01) : .smooth(duration: 0.35), value: state.step.name)
    }

    @ViewBuilder
    private var page: some View {
        switch state.step.name {
        case "MainGoal":
            cards
        case "TargetWeight":
            targetPage
        case "Pace":
            pacePage
        default:
            achievablePage
        }
    }

    private var cards: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(String(localized: "goal_title"))
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("goalTitle")
                card(
                    titleKey: "goal_lose",
                    code: "LooseWeight",
                    insight: state.loseInsight,
                    identifier: "goalLose",
                    insightIdentifier: "goalLoseInsight",
                )
                card(
                    titleKey: "goal_gain",
                    code: "GainWeight",
                    insight: state.gainInsight,
                    identifier: "goalGain",
                    insightIdentifier: "goalGainInsight",
                )
                card(
                    titleKey: "goal_shape",
                    code: "MaintainWeight",
                    insight: state.shapeInsight,
                    identifier: "goalShape",
                    insightIdentifier: "goalShapeInsight",
                )
            }
        }
    }

    private func card(
        titleKey: String,
        code: String,
        insight: String,
        identifier: String,
        insightIdentifier: String,
    ) -> some View {
        Button {
            send(OnboardingIntentSetGoal(goal: code))
        } label: {
            HStack(alignment: .center, spacing: 12) {
                figure(selected: state.goal == code)
                VStack(alignment: .leading, spacing: 6) {
                    Text(String(localized: String.LocalizationValue(titleKey)))
                        .font(.headline)
                        .foregroundStyle(.primary)
                    Text(insightLine(insight))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.leading)
                        .accessibilityIdentifier(insightIdentifier)
                }
                Spacer(minLength: 0)
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(identifier)
        .accessibilityElement(children: .contain)
        .goalCard(selected: state.goal == code)
    }

    private func figure(selected: Bool) -> some View {
        let color = selected ? goalBrightGreen : goalDeepGreen
        let female = state.gender == "FEMALE"
        return VStack(spacing: 4) {
            Circle()
                .fill(color)
                .frame(width: 22, height: 22)
            Capsule()
                .fill(color.opacity(0.85))
                .frame(width: female ? 28 : 36, height: 52)
        }
    }

    private var targetPage: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                (
                    Text(String(localized: "goal_target_before"))
                        + Text(String(localized: "goal_target_word")).foregroundStyle(goalBrightGreen)
                        + Text(String(localized: "goal_target_after"))
                )
                .font(.title.weight(.semibold))
                .accessibilityIdentifier("goalTargetTitle")
                unitSwitch
                Text(String(Int(state.displayedTargetWeight)))
                    .font(.largeTitle.weight(.semibold))
                    .foregroundStyle(goalDeepGreen)
                    .accessibilityIdentifier("goalTargetValue")
                HStack(spacing: 8) {
                    Text("↔")
                    Text(currentWeightText)
                        .accessibilityIdentifier("goalCurrentWeight")
                }
                ruler
                stepper(minus: "goalTargetMinus", plus: "goalTargetPlus") { delta in
                    send(OnboardingIntentSetTargetDisplay(amount: state.displayedTargetWeight + delta))
                }
            }
        }
    }

    private var pacePage: some View {
        let current = state.paceWhole * Int32(100) + state.paceFraction
        return ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(String(localized: "goal_pace_title"))
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("goalPaceTitle")
                unitSwitch
                Text(text(state.goal == "GainWeight" ? "goal_pace_gain" : "goal_pace_lose"))
                    .foregroundStyle(.secondary)
                Text(paceText(state.paceWhole, state.paceFraction))
                    .font(.largeTitle.weight(.semibold))
                    .foregroundStyle(goalDeepGreen)
                    .accessibilityIdentifier("goalPaceValue")
                HStack {
                    Text(String(localized: "goal_turtle") + " " + paceText(state.paceMinWhole, state.paceMinFraction))
                        .accessibilityIdentifier("goalTurtle")
                    Spacer()
                    Text(String(localized: "goal_rabbit") + " " + paceText(state.paceMaxWhole, state.paceMaxFraction))
                        .accessibilityIdentifier("goalRabbit")
                }
                Slider(
                    value: Binding(
                        get: { Double(current) },
                        set: { value in
                            send(OnboardingIntentSetPaceHundredths(hundredths: Int32(value.rounded())))
                        },
                    ),
                    in: paceRange,
                )
                .accessibilityIdentifier("goalPaceSlider")
                stepper(minus: "goalPaceMinus", plus: "goalPacePlus") { delta in
                    send(OnboardingIntentSetPaceHundredths(hundredths: current + delta))
                }
            }
        }
    }

    private var achievablePage: some View {
        let today = state.weightUnit == "kg" ? Int(state.displayedWeightKg) : Int(state.weightLb)
        let target = Int(state.displayedTargetWeight)
        return ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(String(localized: "goal_achievable"))
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("goalAchievable")
                Text(reachLine)
                    .font(.title3.weight(.semibold))
                    .accessibilityIdentifier("goalReach")
                chart(today: today, target: target)
                Text(String(format: String(localized: "goal_budget"), Int(state.calorieBudget)))
                    .font(.largeTitle.weight(.semibold))
                    .foregroundStyle(goalDeepGreen)
                    .accessibilityIdentifier("goalBudget")
            }
        }
    }

    private func chart(today: Int, target: Int) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            GeometryReader { geo in
                let startY = today >= target ? geo.size.height * 0.28 : geo.size.height * 0.72
                let endY = today >= target ? geo.size.height * 0.72 : geo.size.height * 0.28
                ZStack(alignment: .topLeading) {
                    Path { path in
                        path.move(to: CGPoint(x: 16, y: startY))
                        path.addLine(to: CGPoint(x: geo.size.width - 16, y: endY))
                    }
                    .stroke(goalDeepGreen, style: StrokeStyle(lineWidth: 4, lineCap: .round))
                    Circle()
                        .fill(goalBrightGreen)
                        .frame(width: 16, height: 16)
                        .position(x: 16, y: startY)
                    Circle()
                        .fill(goalDeepGreen)
                        .frame(width: 16, height: 16)
                        .position(x: geo.size.width - 16, y: endY)
                }
            }
            .frame(height: 160)
            .accessibilityElement(children: .ignore)
            .accessibilityIdentifier("goalChart")
            HStack {
                Text(String(localized: "goal_today") + " " + String(today))
                Spacer()
                Text(String(target))
            }
        }
    }

    private var ruler: some View {
        VStack(spacing: 4) {
            Slider(
                value: Binding(
                    get: { Double(state.displayedTargetWeight) },
                    set: { value in
                        send(OnboardingIntentSetTargetDisplay(amount: Int32(value.rounded())))
                    },
                ),
                in: rulerRange,
            )
            .accessibilityIdentifier("goalRuler")
            HStack(spacing: 0) {
                ForEach(0..<21, id: \.self) { index in
                    Rectangle()
                        .fill(goalDeepGreen)
                        .frame(width: index.isMultiple(of: 5) ? 2 : 1, height: index.isMultiple(of: 5) ? 18 : 10)
                    if index < 20 {
                        Spacer(minLength: 0)
                    }
                }
            }
            .frame(height: 18)
        }
    }

    private var unitSwitch: some View {
        HStack(spacing: 8) {
            unitButton("goal_unit_lb", "goalUnitLb", selected: state.weightUnit != "kg") {
                setWeightUnit("lb")
            }
            unitButton("goal_unit_kg", "goalUnitKg", selected: state.weightUnit == "kg") {
                setWeightUnit("kg")
            }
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
                .tint(goalDeepGreen)
                .accessibilityIdentifier(identifier)
            } else {
                Button(action: action) {
                    Text(String(localized: String.LocalizationValue(key)))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .tint(goalDeepGreen)
                .accessibilityIdentifier(identifier)
            }
        }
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
                Text(String(localized: "goal_minus")).frame(maxWidth: .infinity)
            }
            .buttonStyle(.bordered)
            .tint(goalDeepGreen)
            .accessibilityIdentifier(minus)
            Button {
                change(1)
            } label: {
                Text(String(localized: "goal_plus")).frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(goalDeepGreen)
            .accessibilityIdentifier(plus)
        }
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
            .tint(goalDeepGreen)
            .accessibilityIdentifier("goalNext")
        } else {
            Button {
                send(OnboardingIntentNext())
            } label: {
                Text(String(localized: "onboarding_next")).frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(goalDeepGreen)
            .accessibilityIdentifier("goalNext")
        }
    }

    private var progress: Double {
        switch state.step.name {
        case "MainGoal":
            return 0.25
        case "TargetWeight":
            return 0.5
        case "Pace":
            return 0.75
        default:
            return 1
        }
    }

    private var currentWeightText: String {
        if state.weightUnit == "kg" {
            return String(Int(state.displayedWeightKg))
        }
        return String(Int(state.weightLb))
    }

    private var rulerRange: ClosedRange<Double> {
        let start = Double(state.rulerMinimum)
        let end = Double(max(state.rulerMaximum, state.rulerMinimum + Int32(1)))
        return start...end
    }

    private var paceRange: ClosedRange<Double> {
        let start = Double(state.paceMinWhole * Int32(100) + state.paceMinFraction)
        let end = Double(
            max(
                state.paceMaxWhole * Int32(100) + state.paceMaxFraction,
                state.paceMinWhole * Int32(100) + state.paceMinFraction + Int32(1),
            ),
        )
        return start...end
    }

    private var reachLine: String {
        let key = state.goal == "GainWeight" ? "goal_gain_by" : "goal_lose_by"
        let unit = state.weightUnit == "kg" ? text("goal_unit_kg") : text("goal_unit_lb")
        let month = text("goal_month_\(state.reachMonth)")
        return String(
            format: text(key),
            Int(state.deltaWeight),
            unit,
            month,
            Int(state.reachDay),
        )
    }

    private func insightLine(_ code: String) -> String {
        String(
            format: text("goal_insight"),
            Int(state.ageYears),
            Int(state.bmiWhole),
            Int(state.bmiTenth),
            text("goal_bmi_\(state.bmiCategory)"),
            text("goal_\(code)"),
        )
    }

    private func paceText(_ whole: Int32, _ fraction: Int32) -> String {
        String(format: text("goal_pace_value"), Int(whole), Int(fraction))
    }

    private func text(_ key: String) -> String {
        String(localized: String.LocalizationValue(key))
    }

    private func setWeightUnit(_ unit: String) {
        let height = state.heightUnit.isEmpty ? "cm" : state.heightUnit
        send(
            OnboardingIntentSetUnits(
                weightUnit: unit,
                waterUnit: "ml",
                heightUnit: height,
            ),
        )
    }
}

private extension View {
    @ViewBuilder
    func goalCard(selected: Bool) -> some View {
        let shape = RoundedRectangle(cornerRadius: 24, style: .continuous)
        if #available(iOS 26, *) {
            self
                .glassEffect(.regular, in: shape)
                .overlay(shape.stroke(selected ? goalBrightGreen : .clear, lineWidth: 2))
        } else {
            self
                .background(.white, in: shape)
                .overlay(shape.stroke(selected ? goalBrightGreen : .clear, lineWidth: 2))
        }
    }
}
