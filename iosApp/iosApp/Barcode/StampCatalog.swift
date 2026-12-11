import Foundation
import SQLite3

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// The committed catalog has no codes. The journey writes one onto the installed copy.

private let sqliteTransient = unsafeBitCast(-1, to: sqlite3_destructor_type.self)

func stampCatalogUpc(code: String, foodId: Int64) {
    let directory = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first
    let path = directory?.appendingPathComponent("catalog.db").path
    guard let path else {
        preconditionFailure("Catalog copy is missing")
    }
    var database: OpaquePointer?
    guard sqlite3_open_v2(path, &database, SQLITE_OPEN_READWRITE, nil) == SQLITE_OK, let database else {
        preconditionFailure("Catalog copy did not open")
    }
    defer { sqlite3_close(database) }
    var statement: OpaquePointer?
    let sql = "UPDATE Food SET upcCode = ? WHERE id = ?"
    guard sqlite3_prepare_v2(database, sql, -1, &statement, nil) == SQLITE_OK, let statement else {
        preconditionFailure("Catalog stamp did not prepare")
    }
    defer { sqlite3_finalize(statement) }
    sqlite3_bind_text(statement, 1, code, -1, sqliteTransient)
    sqlite3_bind_int64(statement, 2, foodId)
    guard sqlite3_step(statement) == SQLITE_DONE else {
        preconditionFailure("Catalog stamp did not finish")
    }
    guard sqlite3_changes(database) == 1 else {
        preconditionFailure("Catalog stamp updated \(sqlite3_changes(database)) rows")
    }
    sqlite3_exec(database, "PRAGMA wal_checkpoint(FULL)", nil, nil, nil)
}
