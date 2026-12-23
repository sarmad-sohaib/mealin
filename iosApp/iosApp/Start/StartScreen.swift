import SwiftUI
import UIKit
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md
// The number on screen is calorieTarget. This file does not add or clamp it.
// Profile: docs/decisions/2026-12-07-profile-is-one-onboarding-step.md
// Plan: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md
// Five places: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Today shows the stored day. This file does not subtract calories.

private let deepGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)
private let brightGreen = Color(red: 0x22 / 255.0, green: 0xC5 / 255.0, blue: 0x5E / 255.0)
private let splashBeatNanoseconds: UInt64 = 1_600_000_000

struct StartScreen: View {
    private let databases: InstalledDatabases
    private let clock: KotlinClock
    @State private var started: HeldStore<StartStore, StartState>
    @State private var profile: HeldStore<OnboardingStore, OnboardingState>
    @State private var home: HeldStore<HomeDayStore, HomeDayState>
    @State private var meal: HeldStore<MealDetailStore, MealDetailState>
    @State private var water: HeldStore<WaterStore, WaterState>
    @State private var weight: TodayWeight
    @State private var splashBeatArmed = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var store: StartStore { started.store }
    private var profileStore: OnboardingStore { profile.store }
    private var state: StartState {
        get { started.state }
        nonmutating set { started.state = newValue }
    }
    private var homeStore: HomeDayStore { home.store }
    private var homeState: HomeDayState {
        get { home.state }
        nonmutating set { home.state = newValue }
    }
    private var mealStore: MealDetailStore { meal.store }
    private var mealState: MealDetailState {
        get { meal.state }
        nonmutating set { meal.state = newValue }
    }
    private var waterStore: WaterStore { water.store }

    init(
        store: StartStore,
        profileStore: OnboardingStore,
        databases: InstalledDatabases,
        clock: KotlinClock,
    ) {
        self.databases = databases
        self.clock = clock
        let today = makeTodayStore(databases: databases, clock: clock)
        let meals = makeMealDetailStore(databases: databases, clock: clock)
        let waterStore = WaterStore(
            repository: SqlDelightWaterRepository(
                database: databases.water,
                userDatabase: databases.user,
            ),
            clock: clock,
        )
        _started = State(initialValue: HeldStore(store: store, state: store.state.value))
        _profile = State(initialValue: HeldStore(store: profileStore, state: profileStore.state.value))
        _home = State(initialValue: HeldStore(store: today, state: today.state.value))
        _meal = State(initialValue: HeldStore(store: meals, state: meals.state.value))
        _water = State(initialValue: HeldStore(store: waterStore, state: waterStore.state.value))
        _weight = State(initialValue: readTodayWeight(user: databases.user))
    }

    var body: some View {
        step
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .animation(stepAnimation, value: state.step.name)
            .task {
                started.collect(store.state)
            }
            .task {
                profile.collect(profileStore.state)
            }
            .onChange(of: profile.state.openToday, initial: true) { _, openToday in
                guard openToday else { return }
                Task { await send(StartIntentOpenSaved()) }
            }
            .task(id: state.step.name) {
                guard state.step.name == "Today" else { return }
                weight = readTodayWeight(user: databases.user)
                try? await homeStore.apply(intent: HomeDayIntentShowDay(date: homeStore.state.value.date))
                homeState = homeStore.state.value
            }
            .task {
                home.collect(homeStore.state)
            }
            .task {
                meal.collect(mealStore.state)
            }
            .task(id: splashTaskId) {
                guard state.step.name == "Splash" else { return }
                if uiTestLaunch && !splashBeatArmed {
                    return
                }
                try? await Task.sleep(nanoseconds: splashBeatNanoseconds)
                await send(StartIntentContinueFromSplash())
            }
    }

    @ViewBuilder
    private var step: some View {
        switch state.step.name {
        case "Splash":
            splash
        case "Intro":
            intro
        case "PartOne":
            ProfileScreen(store: profileStore)
        case "Guest":
            guest
        default:
            HomePlaces(
                today: { openAdd in
                    todayBoard(openAdd: openAdd)
                },
                activities: {
                    ActivityScreen(databases: databases, clock: clock)
                },
                add: {
                    AddFoodScreen(databases: databases, clock: clock) {
                        Task { await reloadToday() }
                    }
                },
                recipes: {
                    RecipesTab(databases: databases, clock: clock)
                },
                progress: {
                    ProgressScreen(databases: databases, clock: clock)
                },
                onToday: {
                    Task { await reloadToday() }
                },
            )
        }
    }

    private var stepAnimation: Animation {
        if uiTestLaunch || reduceMotion {
            return .easeOut(duration: 0.01)
        }
        return .smooth(duration: 0.45)
    }

    private var splash: some View {
        ZStack {
            deepGreen.ignoresSafeArea()
            VStack(spacing: 20) {
                ZStack {
                    Circle()
                        .fill(Color.white.opacity(0.16))
                        .frame(width: 112, height: 112)
                    Circle()
                        .fill(brightGreen)
                        .frame(width: 56, height: 56)
                }
                splashLogo
            }
        }
    }

    @ViewBuilder
    private var splashLogo: some View {
        let title = String(localized: "start_logo")
        if uiTestLaunch {
            SplashLogoLabel(
                title: title,
                onQuery: { splashBeatArmed = true },
            )
            .frame(height: 40)
        } else {
            Text(title)
                .font(.largeTitle.weight(.semibold))
                .foregroundStyle(.white)
                .accessibilityIdentifier("startSplash")
        }
    }

    private var uiTestLaunch: Bool {
        ProcessInfo.processInfo.environment["MEALIN_UI_TEST"] == "1"
    }

    private var splashTaskId: String {
        let armed = !uiTestLaunch || splashBeatArmed
        return "\(state.step.name)-\(armed)"
    }

    private var intro: some View {
        VStack(alignment: .leading, spacing: 16) {
            Spacer()
            Text(String(localized: "start_welcome"))
                .font(.largeTitle.weight(.semibold))
                .accessibilityIdentifier("startWelcome")
            (
                Text(String(localized: "start_subtitle_lead"))
                    + Text(String(localized: "start_personalized"))
                    .foregroundStyle(brightGreen)
                    .fontWeight(.semibold)
                    + Text(String(localized: "start_subtitle_tail"))
            )
            .font(.body)
            .foregroundStyle(.secondary)
            .accessibilityIdentifier("startPersonalized")
            Spacer()
            primaryButton(
                title: String(localized: "start_start_now"),
                identifier: "startStartNow",
            ) {
                Task { await send(StartIntentStartNow()) }
            }
            secondaryButton(
                title: String(localized: "start_guest"),
                identifier: "startGuest",
            ) {
                Task { await send(StartIntentContinueAsGuest()) }
            }
        }
        .padding(24)
    }

    private var guest: some View {
        VStack(spacing: 16) {
            ScrollView {
                VStack(spacing: 28) {
                    Text(String(localized: "start_guest_title"))
                        .font(.title2.weight(.semibold))
                        .multilineTextAlignment(.center)
                        .accessibilityIdentifier("startGuestTitle")
                    Text(String(localized: "start_guest_body"))
                        .font(.body)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                    presetRow
                    calorieRow
                    Text(bandSentence)
                        .font(.body)
                        .multilineTextAlignment(.center)
                        .accessibilityIdentifier("startBand")
                }
                .padding(.vertical, 8)
            }
            primaryButton(
                title: String(localized: "start_lets_go"),
                identifier: "startLetsGo",
            ) {
                Task { await send(StartIntentConfirmGuest()) }
            }
        }
        .padding(24)
    }

    private var presetRow: some View {
        HStack(spacing: 0) {
            presetButton(title: String(localized: "start_low"), identifier: "startLow", preset: "Low", edge: .leading)
            presetButton(title: String(localized: "start_medium"), identifier: "startMedium", preset: "Medium", edge: nil)
            presetButton(title: String(localized: "start_high"), identifier: "startHigh", preset: "High", edge: .trailing)
        }
    }

    private func presetButton(
        title: String,
        identifier: String,
        preset: String,
        edge: Edge?,
    ) -> some View {
        let selected = state.preset?.name == preset
        return Button {
            Task { await send(presetIntent(preset)) }
        } label: {
            Text(title)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
        }
        .buttonStyle(.plain)
        .foregroundStyle(selected ? Color.white : deepGreen)
        .background(selected ? deepGreen : Color.clear)
        .overlay {
            RoundedCornerShape(edge: edge)
                .stroke(deepGreen, lineWidth: 1)
        }
        .clipShape(RoundedCornerShape(edge: edge))
        .accessibilityIdentifier(identifier)
    }

    private var calorieRow: some View {
        HStack(spacing: 20) {
            stepButton(title: "−", label: String(localized: "start_minus"), identifier: "startMinus", delta: -100)
            VStack(spacing: 0) {
                Text(String(state.calorieTarget))
                    .font(.system(size: 56, weight: .semibold, design: .rounded))
                    .foregroundStyle(brightGreen)
                    .accessibilityIdentifier("startCalories")
                Text(String(localized: "start_kcal_day"))
                    .foregroundStyle(.secondary)
            }
            stepButton(title: "+", label: String(localized: "start_plus"), identifier: "startPlus", delta: 100)
        }
    }

    private func stepButton(
        title: String,
        label: String,
        identifier: String,
        delta: Int32,
    ) -> some View {
        Button {
            Task { await send(StartIntentAdjustCalories(delta: delta)) }
        } label: {
            Text(title)
                .font(.title2.weight(.semibold))
                .frame(width: 56, height: 56)
        }
        .foregroundStyle(.white)
        .background(deepGreen)
        .clipShape(Circle())
        .accessibilityIdentifier(identifier)
        .accessibilityLabel(label)
    }

    private func todayBoard(openAdd: @escaping () -> Void) -> some View {
        TodayBoard(
            state: homeState,
            weight: weight,
            mealState: mealState,
            reduceMotion: uiTestLaunch || reduceMotion,
            onShowDay: { date in
                Task {
                    try? await homeStore.apply(intent: HomeDayIntentShowDay(date: date))
                    homeState = homeStore.state.value
                }
            },
            onOpenAdd: openAdd,
            onMealIntent: { intent in
                try? await mealStore.apply(intent: intent)
                mealState = mealStore.state.value
            },
            onMealClosed: {
                Task { await reloadToday() }
            },
            waterStore: waterStore,
            onWaterClosed: {
                Task { await reloadToday() }
            },
            databases: databases,
            clock: clock,
        )
    }

    private func reloadToday() async {
        try? await homeStore.apply(intent: HomeDayIntentShowDay(date: homeStore.state.value.date))
        homeState = homeStore.state.value
    }

    private var bandSentence: String {
        let format: String
        switch state.band.name {
        case "Losing":
            format = String(localized: "start_losing")
        case "Maintaining":
            format = String(localized: "start_maintaining")
        default:
            format = String(localized: "start_gaining")
        }
        return String(
            format: format,
            locale: Locale(identifier: "en_US_POSIX"),
            state.calorieTarget,
        )
    }

    private func presetIntent(_ name: String) -> StartIntent {
        switch name {
        case "Low":
            return StartIntentSelectPreset(preset: .low)
        case "Medium":
            return StartIntentSelectPreset(preset: .medium)
        default:
            return StartIntentSelectPreset(preset: .high)
        }
    }

    @ViewBuilder
    private func primaryButton(
        title: String,
        identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        if #available(iOS 26, *) {
            Button(action: action) {
                Text(title).frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(deepGreen)
            .accessibilityIdentifier(identifier)
        } else {
            Button(action: action) {
                Text(title).frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(deepGreen)
            .accessibilityIdentifier(identifier)
        }
    }

    @ViewBuilder
    private func secondaryButton(
        title: String,
        identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        if #available(iOS 26, *) {
            Button(action: action) {
                Text(title).frame(maxWidth: .infinity)
            }
            .buttonStyle(.glass)
            .tint(deepGreen)
            .accessibilityIdentifier(identifier)
        } else {
            Button(action: action) {
                Text(title).frame(maxWidth: .infinity)
            }
            .buttonStyle(.bordered)
            .tint(deepGreen)
            .accessibilityIdentifier(identifier)
        }
    }

    private func send(_ intent: StartIntent) async {
        try? await store.apply(intent: intent)
    }
}

private struct SplashLogoLabel: UIViewRepresentable {
    let title: String
    let onQuery: () -> Void

    func makeUIView(context: Context) -> QueryLabel {
        let label = QueryLabel()
        label.text = title
        label.textColor = .white
        label.font = .preferredFont(forTextStyle: .largeTitle)
        label.textAlignment = .center
        label.onQuery = onQuery
        return label
    }

    func updateUIView(_ label: QueryLabel, context: Context) {
        label.text = title
        label.onQuery = onQuery
    }

    final class QueryLabel: UILabel {
        var onQuery: () -> Void = {}
        private var started = false

        override var accessibilityIdentifier: String? {
            get {
                if !started {
                    started = true
                    let query = onQuery
                    DispatchQueue.main.async(execute: query)
                }
                return "startSplash"
            }
            set {}
        }
    }
}

private struct RoundedCornerShape: Shape {
    let edge: Edge?

    func path(in rect: CGRect) -> Path {
        let radius: CGFloat = edge == nil ? 0 : 24
        let corners: UIRectCorner
        switch edge {
        case .leading:
            corners = [.topLeft, .bottomLeft]
        case .trailing:
            corners = [.topRight, .bottomRight]
        default:
            corners = []
        }
        let path = UIBezierPath(
            roundedRect: rect,
            byRoundingCorners: corners,
            cornerRadii: CGSize(width: radius, height: radius),
        )
        return Path(path.cgPath)
    }
}

struct StartRoute: View {
    let databases: InstalledDatabases
    let io: Kotlinx_coroutines_coreCoroutineDispatcher
    let clock: KotlinClock
    @State private var started: HeldStore<StartStore, StartState>
    @State private var profile: HeldStore<OnboardingStore, OnboardingState>

    init(
        databases: InstalledDatabases,
        io: Kotlinx_coroutines_coreCoroutineDispatcher,
        clock: KotlinClock,
    ) {
        self.databases = databases
        self.io = io
        self.clock = clock
        let store = makeStartStore(databases: databases, io: io, clock: clock)
        let profileStore = makeProfileStore(databases: databases, clock: clock)
        _started = State(initialValue: HeldStore(store: store, state: store.state.value))
        _profile = State(initialValue: HeldStore(store: profileStore, state: profileStore.state.value))
    }

    var body: some View {
        StartScreen(
            store: started.store,
            profileStore: profile.store,
            databases: databases,
            clock: clock,
        )
    }
}

private func makeStartStore(
    databases: InstalledDatabases,
    io: Kotlinx_coroutines_coreCoroutineDispatcher,
    clock: KotlinClock,
) -> StartStore {
    StartStore(
        repository: SqlDelightOnboardingRepository(database: databases.user),
        guest: SqlDelightGuestCalorieWriter(database: databases.user),
        locale: AppLocale(languageTag: Locale.current.identifier(.bcp47)),
        clock: clock,
        io: io,
    )
}

private func makeProfileStore(
    databases: InstalledDatabases,
    clock: KotlinClock,
) -> OnboardingStore {
    OnboardingStore(
        repository: SqlDelightOnboardingRepository(database: databases.user),
        locale: AppLocale(languageTag: Locale.current.identifier(.bcp47)),
        clock: clock,
        opening: .body,
        returnAfterGoal: false,
        startingWeightLb: 0,
    )
}
