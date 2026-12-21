import Observation
import SwiftUI

// Holder: docs/decisions/2026-12-19-platform-holders-keep-the-store.md
// The store stays the rules. This object keeps that store and collects its state.
// @State keeps this object across a rotation, so the view does not build a second store.

@MainActor
@Observable
final class HeldStore<Store, State> {
    private(set) var store: Store
    var state: State
    @ObservationIgnored private var collector: Task<Void, Never>?

    init(store: Store, state: State) {
        self.store = store
        self.state = state
    }

    func collect<States: AsyncSequence>(_ states: States) where States.Element == State {
        guard collector == nil else { return }
        collector = Task { @MainActor [weak self] in
            do {
                for try await next in states {
                    self?.state = next
                }
            } catch {
                return
            }
        }
    }

    func replace<States: AsyncSequence>(
        store: Store,
        state: State,
        states: States,
    ) where States.Element == State {
        collector?.cancel()
        collector = nil
        self.store = store
        self.state = state
        collect(states)
    }
}
