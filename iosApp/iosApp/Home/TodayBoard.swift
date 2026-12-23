import SwiftUI
import SharedLogic

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The numbers on screen are already on HomeDayState and TodayWeight.
// This file does not subtract calories and does not convert pounds.
// Settings: docs/decisions/2026-12-15-today-opens-the-settings-destinations.md

private let todayGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)
private let todayBright = Color(red: 0x22 / 255.0, green: 0xC5 / 255.0, blue: 0x5E / 255.0)

private enum TodayRoute: Hashable {
    case water
    case meal(String)
    case settings
    case weighIn
}

struct TodayBoard: View {
    let state: HomeDayState
    let weight: TodayWeight
    let mealState: MealDetailState
    let reduceMotion: Bool
    let onShowDay: (Int32) -> Void
    let onOpenAdd: () -> Void
    let onMealIntent: (MealDetailIntent) async -> Void
    let onMealClosed: () -> Void
    let waterStore: WaterStore
    let onWaterClosed: () -> Void
    let databases: InstalledDatabases
    let clock: KotlinClock
    @State private var path = NavigationPath()
    @State private var openRoute: TodayRoute?
    @State private var theme = readSettingsTheme()
    @Environment(\.homeTabReset) private var tabReset

    var body: some View {
        NavigationStack(path: $path) {
            day
                .navigationDestination(for: TodayRoute.self) { route in
                    switch route {
                    case .water:
                        WaterScreen(
                            store: waterStore,
                            path: $path,
                            onClosed: onWaterClosed,
                            reduceMotion: reduceMotion,
                        )
                    case .meal(let type):
                        mealDetail(type: type)
                            .onDisappear(perform: onMealClosed)
                            .task(id: "\(type)-\(state.date)") {
                                await onMealIntent(MealDetailIntentShow(mealType: type, date: state.date))
                            }
                    case .settings:
                        InstalledSettings(
                            databases: databases,
                            clock: clock,
                            theme: theme,
                            path: $path,
                            onTheme: { next in
                                writeSettingsTheme(next)
                                theme = next
                            },
                        )
                    case .weighIn:
                        storedPlace(
                            title: "home_weigh_in",
                            titleIdentifier: "todayPageWeighIn",
                            value: weight.currentLb,
                            valueIdentifier: "todayPageWeight",
                        )
                    }
                }
        }
        .transaction { transaction in
            if reduceMotion {
                transaction.animation = .easeOut(duration: 0.01)
            }
        }
        .preferredColorScheme(theme == installedDarkTheme ? .dark : .light)
        .mealPageBackground()
        .onChange(of: path.count) { _, count in
            if count == 0 {
                openRoute = nil
            }
        }
        .onChange(of: tabReset) { _, _ in
            closeOpenPlace()
            path = NavigationPath()
            openRoute = nil
        }
    }

    private func placedTheme(_ code: String) -> String {
        String(
            format: String(localized: "settings_value"),
            locale: Locale(identifier: "en_US_POSIX"),
            code,
        )
    }

    private func mealDetail(type: String) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(mealCaption(type))
                    .font(.title.weight(.semibold))
                Text(verbatim: String(mealState.calories))
                    .font(.system(size: 44, weight: .semibold, design: .rounded))
                    .foregroundStyle(todayBright)
                    .accessibilityIdentifier("todayPageMeal")
                ForEach(Array(mealState.foods), id: \.foodLogId) { food in
                    mealFood(food)
                }
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func mealFood(_ food: MealFoodLine) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(verbatim: food.name)
                .font(.body.weight(.semibold))
                .accessibilityIdentifier("mealFoodName")
            Text(verbatim: food.quantityText)
                .font(.title2.weight(.semibold))
                .accessibilityIdentifier("mealFoodQuantity")
            Text(verbatim: caloriesText(food.calories))
                .font(.body.weight(.semibold))
                .foregroundStyle(todayGreen)
                .accessibilityIdentifier("mealFoodCalories")
            HStack(spacing: 8) {
                mealAction(title: "food_less", identifier: "mealFoodLess") {
                    await onMealIntent(MealDetailIntentDecrease(foodLogId: food.foodLogId))
                }
                mealAction(title: "food_more", identifier: "mealFoodMore") {
                    await onMealIntent(MealDetailIntentIncrease(foodLogId: food.foodLogId))
                }
                mealAction(title: "food_remove", identifier: "mealFoodRemove") {
                    await onMealIntent(MealDetailIntentRemove(foodLogId: food.foodLogId))
                }
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 20))
    }

    private func mealAction(
        title: LocalizedStringKey,
        identifier: String,
        action: @escaping () async -> Void,
    ) -> some View {
        Button {
            Task { await action() }
        } label: {
            Text(title)
        }
        .buttonStyle(.borderedProminent)
        .tint(todayGreen)
        .accessibilityIdentifier(identifier)
    }

    private func caloriesText(_ calories: Float) -> String {
        String(
            format: String(localized: "food_kcal"),
            locale: Locale(identifier: "en_US_POSIX"),
            Int(calories.rounded()),
        )
    }

    private var day: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack(alignment: .center) {
                    Text("start_today")
                        .font(.title.weight(.semibold))
                        .accessibilityIdentifier("startToday")
                    Spacer()
                    placeButton(title: "home_place_add", identifier: "todayOpenAdd") {
                        onOpenAdd()
                    }
                    placeButton(title: "home_settings", identifier: "todaySettings") {
                        open(.settings)
                    }
                }
                Text(verbatim: placedTheme(theme))
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("todayTheme")
                dayStrip
                calorieCard
                mealButton(
                    title: "home_caption_breakfast",
                    calories: state.breakfast,
                    button: "todayMealBreakfast",
                    value: "todayBreakfast",
                    type: "breakfast",
                )
                mealButton(
                    title: "home_caption_lunch",
                    calories: state.lunch,
                    button: "todayMealLunch",
                    value: "todayLunch",
                    type: "lunch",
                )
                mealButton(
                    title: "home_caption_dinner",
                    calories: state.dinner,
                    button: "todayMealDinner",
                    value: "todayDinner",
                    type: "dinner",
                )
                mealButton(
                    title: "home_caption_snacks",
                    calories: state.snacks,
                    button: "todayMealSnacks",
                    value: "todaySnacks",
                    type: "snack",
                )
                Button {
                    open(.water)
                } label: {
                    HStack {
                        Text("home_caption_water")
                            .font(.body.weight(.semibold))
                        Spacer()
                        Text(verbatim: String(state.waterMillilitres))
                            .font(.body.weight(.semibold))
                            .foregroundStyle(todayGreen)
                            .accessibilityIdentifier("todayWater")
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity)
                    .background(Color.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 20))
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("todayOpenWater")
                weightCard
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
        }
    }

    private var dayStrip: some View {
        ZStack {
            Color.clear
                .frame(height: 52)
                .allowsHitTesting(false)
                .accessibilityIdentifier("todayDayStrip")
            HStack(spacing: 6) {
                ForEach(stripDates(selected: state.date), id: \.self) { date in
                    let selected = date == state.date
                    Button(dayLabel(date)) {
                        onShowDay(date)
                    }
                    .buttonStyle(.plain)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(selected ? Color.white : todayGreen)
                    .frame(maxWidth: .infinity)
                    .frame(height: 48)
                    .background(selected ? todayGreen : Color.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 16))
                    .accessibilityIdentifier(selected ? "todayDaySelected" : "todayDay")
                }
            }
        }
    }

    private var calorieCard: some View {
        HStack(alignment: .top, spacing: 8) {
            count(caption: "home_caption_eaten", value: state.eaten, identifier: "todayEaten", emphasize: false)
            count(caption: "home_caption_burned", value: state.burned, identifier: "todayBurned", emphasize: false)
            count(caption: "home_caption_remaining", value: state.remaining, identifier: "startTodayCalories", emphasize: true)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 20)
        .frame(maxWidth: .infinity)
        .background(todayBright.opacity(0.16), in: RoundedRectangle(cornerRadius: 28))
    }

    private func count(
        caption: LocalizedStringKey,
        value: Int32,
        identifier: String,
        emphasize: Bool,
    ) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(caption)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
                .lineLimit(1)
            Text(verbatim: String(value))
                .font(emphasize ? .title.weight(.semibold) : .title2.weight(.semibold))
                .foregroundStyle(emphasize ? todayBright : Color.primary)
                .lineLimit(1)
                .minimumScaleFactor(0.6)
                .accessibilityIdentifier(identifier)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func mealButton(
        title: LocalizedStringKey,
        calories: Int32,
        button: String,
        value: String,
        type: String,
    ) -> some View {
        Button {
            open(.meal(type))
        } label: {
            HStack {
                Text(title)
                    .font(.body.weight(.semibold))
                Spacer()
                Text(verbatim: String(calories))
                    .font(.body.weight(.semibold))
                    .foregroundStyle(todayGreen)
                    .accessibilityIdentifier(value)
            }
            .padding(16)
            .frame(maxWidth: .infinity)
            .background(Color.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 20))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(button)
    }

    private var weightCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("home_weight")
                .font(.body.weight(.semibold))
            WeightLine(current: weight.currentLb, target: weight.targetLb)
                .frame(height: 140)
                .frame(maxWidth: .infinity)
                .allowsHitTesting(false)
                .accessibilityElement(children: .ignore)
                .accessibilityIdentifier("todayWeightChart")
            HStack {
                Text(verbatim: String(weight.currentLb))
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("todayCurrentWeight")
                Spacer()
                placeButton(title: "home_weigh_in", identifier: "todayWeighIn") {
                    open(.weighIn)
                }
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 28))
    }

    private func storedPlace(
        title: LocalizedStringKey,
        titleIdentifier: String?,
        value: Int32?,
        valueIdentifier: String?,
    ) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(title)
                .font(.title.weight(.semibold))
                .modifier(OptionalIdentifier(identifier: titleIdentifier))
            if let value, let valueIdentifier {
                Text(verbatim: String(value))
                    .font(.system(size: 44, weight: .semibold, design: .rounded))
                    .foregroundStyle(todayBright)
                    .accessibilityIdentifier(valueIdentifier)
            }
            Spacer()
        }
        .padding(20)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }

    @ViewBuilder
    private func placeButton(
        title: LocalizedStringKey,
        identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        if #available(iOS 26, *) {
            Button(action: action) {
                Text(title)
            }
            .buttonStyle(.glassProminent)
            .tint(todayGreen)
            .accessibilityIdentifier(identifier)
        } else {
            Button(action: action) {
                Text(title)
            }
            .buttonStyle(.borderedProminent)
            .tint(todayGreen)
            .accessibilityIdentifier(identifier)
        }
    }

    private func open(_ route: TodayRoute) {
        openRoute = route
        path.append(route)
    }

    private func closeOpenPlace() {
        switch openRoute {
        case .water:
            onWaterClosed()
        case .meal:
            onMealClosed()
        default:
            break
        }
    }

    private func mealCaption(_ type: String) -> LocalizedStringKey {
        switch type {
        case "lunch":
            return "home_caption_lunch"
        case "dinner":
            return "home_caption_dinner"
        case "snack":
            return "home_caption_snacks"
        default:
            return "home_caption_breakfast"
        }
    }

}

private struct WeightLine: View {
    let current: Int32
    let target: Int32

    var body: some View {
        Canvas { context, size in
            let startY = chartY(value: current, current: current, target: target, height: size.height)
            let endY = chartY(value: target, current: current, target: target, height: size.height)
            var path = Path()
            path.move(to: CGPoint(x: 24, y: startY))
            path.addLine(to: CGPoint(x: size.width - 24, y: endY))
            context.stroke(path, with: .color(todayGreen), style: StrokeStyle(lineWidth: 8, lineCap: .round))
            let start = CGRect(x: 14, y: startY - 10, width: 20, height: 20)
            let end = CGRect(x: size.width - 34, y: endY - 10, width: 20, height: 20)
            context.fill(Path(ellipseIn: start), with: .color(todayBright))
            context.fill(Path(ellipseIn: end), with: .color(todayGreen))
        }
    }
}

private struct OptionalIdentifier: ViewModifier {
    let identifier: String?

    @ViewBuilder
    func body(content: Content) -> some View {
        if let identifier {
            content.accessibilityIdentifier(identifier)
        } else {
            content
        }
    }
}

private func stripDates(selected: Int32) -> [Int32] {
    let text = String(format: "%08d", selected)
    guard text.count == 8,
          let day = Int(text.prefix(2)),
          let month = Int(text.dropFirst(2).prefix(2)),
          let year = Int(text.suffix(4)) else {
        return [selected]
    }
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? .current
    var parts = DateComponents()
    parts.calendar = calendar
    parts.timeZone = calendar.timeZone
    parts.day = day
    parts.month = month
    parts.year = year
    guard let date = calendar.date(from: parts) else {
        return [selected]
    }
    return (-3...3).map { offset in
        guard let next = calendar.date(byAdding: .day, value: offset, to: date) else {
            return selected
        }
        let nextParts = calendar.dateComponents([.day, .month, .year], from: next)
        guard let nextDay = nextParts.day, let nextMonth = nextParts.month, let nextYear = nextParts.year else {
            return selected
        }
        return encodedDay(day: nextDay, month: nextMonth, year: nextYear)
    }
}

private func dayLabel(_ date: Int32) -> String {
    let text = String(format: "%08d", date)
    guard text.count == 8, let day = Int(text.prefix(2)) else {
        return String(date)
    }
    return String(day)
}

private func encodedDay(day: Int, month: Int, year: Int) -> Int32 {
    let text = String(format: "%02d%02d%04d", day, month, year)
    return Int32(text) ?? 0
}

private func chartY(value: Int32, current: Int32, target: Int32, height: CGFloat) -> CGFloat {
    if current == 0 && target == 0 {
        return height * 0.55
    }
    let high = CGFloat(max(max(current, target), 1))
    return height * (0.82 - 0.64 * (CGFloat(value) / high))
}
