package com.sarmad.mealin.catalog

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement

internal interface CatalogConnection {
    fun prepare(sql: String): CatalogStatement

    fun close()
}

internal interface CatalogStatement : AutoCloseable {
    fun bindNull(index: Int)

    fun bindLong(index: Int, value: Long)

    fun bindDouble(index: Int, value: Double)

    fun bindText(index: Int, value: String)

    fun bindBlob(index: Int, value: ByteArray)

    fun step(): Boolean

    fun isNull(index: Int): Boolean

    fun getLong(index: Int): Long

    fun getDouble(index: Int): Double

    fun getText(index: Int): String

    fun getBlob(index: Int): ByteArray
}

internal class CatalogSqlDriver(
    private val connection: CatalogConnection,
) : SqlDriver {
    private var transaction: Transacter.Transaction? = null

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        connection.prepare(sql).use { statement ->
            if (binders != null) {
                Binder(statement).binders()
            }
            if (statement.step()) {
                return QueryResult.Value(0L)
            }
        }
        val changes = connection.prepare("SELECT changes()").use { statement ->
            check(statement.step())
            statement.getLong(0)
        }
        return QueryResult.Value(changes)
    }

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> {
        val statement = connection.prepare(sql)
        try {
            if (binders != null) {
                Binder(statement).binders()
            }
            return mapper(Cursor(statement))
        } finally {
            statement.close()
        }
    }

    override fun newTransaction(): QueryResult<Transacter.Transaction> {
        val enclosing = transaction
        if (enclosing == null) {
            exec("BEGIN")
        }
        val next = SqlTransaction(enclosing)
        transaction = next
        return QueryResult.Value(next)
    }

    override fun currentTransaction(): Transacter.Transaction? = transaction

    override fun addListener(vararg queryKeys: String, listener: Query.Listener) = Unit

    override fun removeListener(vararg queryKeys: String, listener: Query.Listener) = Unit

    override fun notifyListeners(vararg queryKeys: String) = Unit

    override fun close() {
        connection.close()
    }

    private fun exec(sql: String) {
        connection.prepare(sql).use { statement ->
            statement.step()
        }
    }

    private inner class SqlTransaction(
        override val enclosingTransaction: Transacter.Transaction?,
    ) : Transacter.Transaction() {
        override fun endTransaction(successful: Boolean): QueryResult<Unit> {
            if (enclosingTransaction == null) {
                exec(if (successful) "COMMIT" else "ROLLBACK")
            }
            transaction = enclosingTransaction
            return QueryResult.Unit
        }
    }
}

private class Binder(
    private val statement: CatalogStatement,
) : SqlPreparedStatement {
    override fun bindBytes(index: Int, bytes: ByteArray?) {
        if (bytes == null) {
            statement.bindNull(index + 1)
            return
        }
        statement.bindBlob(index + 1, bytes)
    }

    override fun bindLong(index: Int, long: Long?) {
        if (long == null) {
            statement.bindNull(index + 1)
            return
        }
        statement.bindLong(index + 1, long)
    }

    override fun bindDouble(index: Int, double: Double?) {
        if (double == null) {
            statement.bindNull(index + 1)
            return
        }
        statement.bindDouble(index + 1, double)
    }

    override fun bindString(index: Int, string: String?) {
        if (string == null) {
            statement.bindNull(index + 1)
            return
        }
        statement.bindText(index + 1, string)
    }

    override fun bindBoolean(index: Int, boolean: Boolean?) {
        if (boolean == null) {
            statement.bindNull(index + 1)
            return
        }
        statement.bindLong(index + 1, if (boolean) 1L else 0L)
    }
}

private class Cursor(
    private val statement: CatalogStatement,
) : SqlCursor {
    override fun next(): QueryResult<Boolean> = QueryResult.Value(statement.step())

    override fun getString(index: Int): String? {
        if (statement.isNull(index)) {
            return null
        }
        return statement.getText(index)
    }

    override fun getLong(index: Int): Long? {
        if (statement.isNull(index)) {
            return null
        }
        return statement.getLong(index)
    }

    override fun getBytes(index: Int): ByteArray? {
        if (statement.isNull(index)) {
            return null
        }
        return statement.getBlob(index)
    }

    override fun getDouble(index: Int): Double? {
        if (statement.isNull(index)) {
            return null
        }
        return statement.getDouble(index)
    }

    override fun getBoolean(index: Int): Boolean? {
        val value = getLong(index) ?: return null
        return value != 0L
    }
}
