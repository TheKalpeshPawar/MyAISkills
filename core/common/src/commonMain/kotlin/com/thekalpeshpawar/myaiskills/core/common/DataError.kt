package com.thekalpeshpawar.myaiskills.core.common

/** A failure while reading or saving data. */
sealed interface DataError : Error {
    /** A failure of the local disk or database. */
    enum class Local : DataError {
        DISK_FULL,
        NOT_FOUND,
        NO_PERMISSION,
        UNKNOWN,
    }
}
