import SwiftUI
import SharedLogic

// Plan: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The numbers on screen are already on OnboardingState. This screen does not convert them.

private let planBrightGreen = Color(red: 0x22 / 255.0, green: 0xC5 / 255.0, blue: 0x5E / 255.0)
private let planDeepGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)
private let dietStart = Color(red: 0x9A / 255.0, green: 0xED / 255.0, blue: 0xEA / 255.0)
private let dietEnd = Color(red: 0x01 / 255.0, green: 0xE7 / 255.0, blue: 0x85 / 255.0)
private let maleWash = Color(red: 0xF5 / 255.0, green: 0xFA / 255.0, blue: 0xFE / 255.0)
private let femaleWash = Color(red: 0xFF / 255.0, green: 0xF5 / 255.0, blue: 0xF8 / 255.0)
private let planBeatNanoseconds: UInt64 = 2_000_000_000

struct PlanScreen: View {
    let state: OnboardingState
    let send: (OnboardingIntent) -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            if state.step.name != "PlanProgress" && state.step.name != "PlanResult" {
                ProgressView(value: planProgress)
                    .tint(planBrightGreen)
                Button(String(localized: "goal_back")) {
                    send(OnboardingIntentBack())
                }
                .accessibilityIdentifier("planBack")
            }
            page
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                .animation(reduceMotion ? .easeOut(duration: 0.01) : .smooth(duration: 0.35), value: state.step.name)
            if state.step.name != "PlanProgress" && state.step.name != "PlanResult" {
                Button(String(localized: "onboarding_next")) {
                    send(OnboardingIntentNext())
                }
                .buttonStyle(.borderedProminent)
                .tint(planDeepGreen)
                .frame(maxWidth: .infinity)
                .accessibilityIdentifier("planNext")
            }
        }
        .padding(.horizontal, 24)
        .padding(.vertical, 16)
        .task(id: state.planBeat) {
            guard state.step.name == "PlanProgress" else { return }
            try? await Task.sleep(nanoseconds: planBeatNanoseconds)
            if !Task.isCancelled {
                send(OnboardingIntentAdvancePlan())
            }
        }
    }

    @ViewBuilder
    private var page: some View {
        switch state.step.name {
        case "ActivityLevel":
            activityPage
        case "Meals":
            mealsPage
        case "MealQuality":
            dietPage
        case "PredictedWeight":
            predictedPage
        case "PlanProgress":
            beatPage
        case "PlanResult":
            resultPage
        default:
            EmptyView()
        }
    }

    private var activityPage: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(activityTitle)
                .font(.title.weight(.semibold))
                .accessibilityIdentifier("planActivityTitle")
            Text(activityDetail)
                .accessibilityIdentifier("planActivityDetail")
            Slider(
                value: Binding(
                    get: { Double(max(state.activityStop, 1)) },
                    set: { newValue in
                        let stop = Int(newValue.rounded())
                        let code = activityCode(stop)
                        if code != state.activityLevel {
                            send(OnboardingIntentSetActivity(activityLevel: code))
                        }
                    },
                ),
                in: 1...4,
                step: 1,
            )
            .accessibilityIdentifier("planActivitySlider")
            HStack {
                Text(String(localized: "plan_sedentary"))
                Spacer()
                Text(String(localized: "plan_highly"))
            }
        }
    }

    private var mealsPage: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(String(localized: "plan_meals_title"))
                .font(.title.weight(.semibold))
                .accessibilityIdentifier("planMealsTitle")
            Text(formatted("plan_meals_count", Int(state.mealCount)))
                .font(.largeTitle.weight(.bold))
                .foregroundStyle(planDeepGreen)
                .accessibilityIdentifier("planMealCount")
            Text(mealDetail)
                .accessibilityIdentifier("planMealDetail")
            HStack(spacing: 8) {
                ForEach(0..<Int(max(state.mealCount, 0)), id: \.self) { _ in
                    Circle()
                        .fill(planBrightGreen.opacity(0.35))
                        .frame(width: 36, height: 36)
                }
            }
            Slider(
                value: Binding(
                    get: { Double(max(state.mealStop, 1)) },
                    set: { newValue in
                        let stop = Int32(newValue.rounded())
                        if stop != state.mealStop {
                            send(OnboardingIntentSetMealStop(stop: stop))
                        }
                    },
                ),
                in: 1...4,
                step: 1,
            )
            HStack {
                Text(String(localized: "plan_less"))
                Spacer()
                Text(String(localized: "plan_more"))
            }
        }
    }

    private var dietPage: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(String(localized: "plan_diet_title"))
                .font(.title.weight(.semibold))
                .accessibilityIdentifier("planDietQuestion")
            DietRing(stop: Int(state.dietStop))
            Text(dietTitle)
                .font(.title2.weight(.semibold))
                .accessibilityIdentifier("planDietTitle")
            Text(dietDetail)
                .accessibilityIdentifier("planDietDetail")
            Slider(
                value: Binding(
                    get: { Double(max(state.dietStop, 1)) },
                    set: { newValue in
                        let stop = Int(newValue.rounded())
                        let code = dietCode(stop)
                        if code != state.dietQuality {
                            send(OnboardingIntentSetDietQuality(quality: code))
                        }
                    },
                ),
                in: 1...5,
                step: 1,
            )
        }
    }

    private var predictedPage: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(String(localized: "plan_predict"))
                .font(.title.weight(.semibold))
                .accessibilityIdentifier("planPredict")
            Text(formatted("plan_early", Int(state.daysEarly)))
                .font(.largeTitle.weight(.bold))
                .foregroundStyle(planBrightGreen)
                .accessibilityIdentifier("planEarly")
            Text(String(localized: "plan_early_tail"))
                .font(.title2)
            chart
            Text("\(monthName(Int(state.reachMonth))) \(state.reachDay)")
        }
    }

    private var beatPage: some View {
        VStack(spacing: 12) {
            Text(beatHeadline)
                .font(.largeTitle.weight(.bold))
                .foregroundStyle(planDeepGreen)
                .accessibilityIdentifier("planBeat")
            Text(beatCaption)
                .font(.title2)
            if state.planBeat == 2 {
                Text(String(localized: "plan_support"))
            }
            if state.planBeat != 2 && state.planBeat != 3 {
                Text(String(localized: "plan_generating"))
            }
        }
        .frame(maxWidth: .infinity)
    }

    private var resultPage: some View {
        let maintain = state.goal == "MaintainWeight"
        return VStack(alignment: .leading, spacing: 16) {
            Text(maintain ? String(localized: "plan_shape") : String(localized: "plan_reach"))
                .font(.title.weight(.semibold))
                .accessibilityIdentifier(maintain ? "planShape" : "planReach")
            chart
            RoundedRectangle(cornerRadius: 24)
                .fill(state.gender == "FEMALE" ? femaleWash : maleWash)
                .frame(height: 96)
                .overlay {
                    Circle()
                        .fill(planDeepGreen)
                        .frame(width: 56, height: 56)
                }
                .accessibilityIdentifier("planPerson")
            fact(
                label: String(localized: "plan_goal"),
                value: goalName,
                identifier: "planGoal",
                unit: nil,
            )
            fact(
                label: String(localized: "plan_budget_label"),
                value: String(state.calorieBudget),
                identifier: "planBudget",
                unit: String(localized: "plan_kcal"),
            )
            fact(
                label: String(localized: "plan_duration_label"),
                value: String(state.durationWeeks),
                identifier: "planDuration",
                unit: String(localized: "plan_weeks"),
            )
            fact(
                label: String(localized: "plan_water_label"),
                value: String(state.waterTargetMillilitres),
                identifier: "planWater",
                unit: String(localized: "plan_ml"),
            )
            Text(String(state.displayedTargetWeight))
                .accessibilityIdentifier("planTarget")
            Button(String(localized: "plan_open")) {
                send(OnboardingIntentOpenToday())
            }
            .buttonStyle(.borderedProminent)
            .tint(planDeepGreen)
            .frame(maxWidth: .infinity)
            .accessibilityIdentifier("planOpen")
        }
    }

    private var chart: some View {
        VStack {
            Canvas { context, size in
                let falling = state.goal != "GainWeight"
                let startY = falling ? size.height * 0.28 : size.height * 0.72
                let endY = falling ? size.height * 0.72 : size.height * 0.28
                var path = Path()
                path.move(to: CGPoint(x: 16, y: startY))
                path.addLine(to: CGPoint(x: size.width - 16, y: endY))
                context.stroke(path, with: .color(planDeepGreen), lineWidth: 8)
                context.fill(
                    Path(ellipseIn: CGRect(x: 8, y: startY - 8, width: 16, height: 16)),
                    with: .color(planBrightGreen),
                )
                context.fill(
                    Path(ellipseIn: CGRect(x: size.width - 24, y: endY - 8, width: 16, height: 16)),
                    with: .color(planDeepGreen),
                )
            }
            .frame(height: 160)
            .accessibilityIdentifier("planChart")
            HStack {
                Text("\(String(localized: "goal_today")) \(shownWeight)")
                Spacer()
                Text(String(state.displayedTargetWeight))
            }
        }
    }

    private func fact(
        label: String,
        value: String,
        identifier: String,
        unit: String?,
    ) -> some View {
        HStack {
            Text(label)
            Spacer()
            VStack(alignment: .trailing) {
                Text(value)
                    .font(.title2.weight(.semibold))
                    .foregroundStyle(planDeepGreen)
                    .accessibilityIdentifier(identifier)
                if let unit {
                    Text(unit)
                        .foregroundStyle(.secondary)
                }
            }
        }
    }

    private var planProgress: Double {
        switch state.step.name {
        case "ActivityLevel":
            return 0.25
        case "Meals":
            return 0.5
        case "MealQuality":
            return 0.75
        default:
            return 1
        }
    }

    private var activityTitle: String {
        switch state.activityStop {
        case 1:
            return String(localized: "plan_sedentary")
        case 2:
            return String(localized: "plan_lightly")
        case 4:
            return String(localized: "plan_highly")
        default:
            return String(localized: "plan_moderate")
        }
    }

    private var activityDetail: String {
        switch state.activityStop {
        case 1:
            return String(localized: "plan_sedentary_detail")
        case 2:
            return String(localized: "plan_lightly_detail")
        case 4:
            return String(localized: "plan_highly_detail")
        default:
            return String(localized: "plan_moderate_detail")
        }
    }

    private var mealDetail: String {
        switch state.mealCount {
        case 2:
            return String(localized: "plan_meals_2")
        case 4:
            return String(localized: "plan_meals_4")
        case 5:
            return String(localized: "plan_meals_5")
        default:
            return String(localized: "plan_meals_3")
        }
    }

    private var dietTitle: String {
        switch state.dietQuality {
        case "HIGHLY_PROCESSED":
            return String(localized: "plan_processed")
        case "MOSTLY_UNHEALTHY":
            return String(localized: "plan_unhealthy")
        case "CLEAN_EATING":
            return String(localized: "plan_clean")
        case "OPTIMIZE":
            return String(localized: "plan_optimized")
        default:
            return String(localized: "plan_balanced")
        }
    }

    private var dietDetail: String {
        switch state.dietQuality {
        case "HIGHLY_PROCESSED":
            return String(localized: "plan_processed_detail")
        case "MOSTLY_UNHEALTHY":
            return String(localized: "plan_unhealthy_detail")
        case "CLEAN_EATING":
            return String(localized: "plan_clean_detail")
        case "OPTIMIZE":
            return String(localized: "plan_optimized_detail")
        default:
            return String(localized: "plan_balanced_detail")
        }
    }

    private var beatHeadline: String {
        switch state.planBeat {
        case 2:
            return String(localized: "plan_always")
        case 3:
            return String(localized: "plan_rating")
        default:
            return String(localized: "plan_users")
        }
    }

    private var beatCaption: String {
        switch state.planBeat {
        case 2:
            return String(localized: "plan_ai")
        case 3:
            return String(localized: "plan_rated")
        default:
            return String(localized: "plan_users_choice")
        }
    }

    private var goalName: String {
        switch state.goal {
        case "GainWeight":
            return String(localized: "goal_gain")
        case "MaintainWeight":
            return String(localized: "goal_shape")
        default:
            return String(localized: "goal_lose")
        }
    }

    private var shownWeight: Int32 {
        state.weightUnit == "kg" ? state.displayedWeightKg : state.weightLb
    }

    private func formatted(_ key: String, _ value: Int) -> String {
        String(
            format: String(localized: String.LocalizationValue(key)),
            locale: Locale(identifier: "en_US_POSIX"),
            value,
        )
    }

    private func activityCode(_ stop: Int) -> String {
        switch stop {
        case 1:
            return "MOSTLY_SEATED"
        case 2:
            return "LIGHTLY_ACTIVE"
        case 4:
            return "MOSTLY_WALKING"
        default:
            return "MODERATE_ACTIVE"
        }
    }

    private func dietCode(_ stop: Int) -> String {
        switch stop {
        case 1:
            return "HIGHLY_PROCESSED"
        case 2:
            return "MOSTLY_UNHEALTHY"
        case 4:
            return "CLEAN_EATING"
        case 5:
            return "OPTIMIZE"
        default:
            return "BALANCED_ISH"
        }
    }

    private func monthName(_ month: Int) -> String {
        let key = month >= 1 && month <= 12 ? "goal_month_\(month)" : "goal_month_12"
        return String(localized: String.LocalizationValue(key))
    }
}

private struct DietRing: View {
    let stop: Int

    var body: some View {
        ZStack {
            Circle()
                .stroke(Color(red: 0xE5 / 255.0, green: 0xF6 / 255.0, blue: 0xF1 / 255.0), lineWidth: 16)
            Circle()
                .trim(from: 0, to: CGFloat(max(stop, 0)) / 5)
                .stroke(
                    AngularGradient(colors: [dietStart, dietEnd], center: .center),
                    style: StrokeStyle(lineWidth: 16, lineCap: .round),
                )
                .rotationEffect(.degrees(-90))
        }
        .frame(width: 120, height: 120)
        .accessibilityIdentifier("planDietRing")
    }
}
