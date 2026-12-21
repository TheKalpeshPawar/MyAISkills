package com.thekalpeshpawar.myaiskills.core.common

/** A failure that the app expects and can explain to the user. */
interface Error

/** The outcome of an operation that can fail in an expected way. */
sealed interface Result<out D, out E : Error> {
    data class Success<out D>(val data: D) : Result<D, Nothing>

    data class Error<out E : com.thekalpeshpawar.myaiskills.core.common.Error>(val error: E) : Result<Nothing, E>
}

/** The outcome of an operation that returns no data. */
typealias EmptyResult<E> = Result<Unit, E>

inline fun <T, E : Error, R> Result<T, E>.map(transform: (T) -> R): Result<R, E> = when (this) {
    is Result.Error -> this
    is Result.Success -> Result.Success(transform(data))
}

inline fun <T, E : Error> Result<T, E>.onSuccess(action: (T) -> Unit): Result<T, E> {
    if (this is Result.Success) action(data)
    return this
}

inline fun <T, E : Error> Result<T, E>.onFailure(action: (E) -> Unit): Result<T, E> {
    if (this is Result.Error) action(error)
    return this
}

fun <T, E : Error> Result<T, E>.asEmptyResult(): EmptyResult<E> = map { }
