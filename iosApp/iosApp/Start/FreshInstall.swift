import Foundation

// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md

func clearInstalledUserDatabases() {
    guard let documents = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first else {
        return
    }
    let names = [
        "user.db",
        "water.db",
        "user.db-wal",
        "user.db-shm",
        "water.db-wal",
        "water.db-shm",
    ]
    for name in names {
        try? FileManager.default.removeItem(at: documents.appendingPathComponent(name))
    }
}
