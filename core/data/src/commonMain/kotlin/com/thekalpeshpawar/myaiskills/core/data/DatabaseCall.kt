package com.thekalpeshpawar.myaiskills.core.data

import androidx.sqlite.SQLiteException
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.Result

private val diskFullCode = Regex("""\bcode: 13\b""")

/** Runs a database call and turns its failure into a [DataError.Local]. */
internal suspend fun <T> databaseCall(call: suspend () -> T): Result<T, DataError.Local> = try {
    Result.Success(call())
} catch (e: SQLiteException) {
    Result.Error(e.toDataError())
}

internal fun SQLiteException.toDataError(): DataError.Local =
    if (diskFullCode.containsMatchIn(message.orEmpty())) DataError.Local.DISK_FULL else DataError.Local.UNKNOWN
