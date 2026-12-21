package com.thekalpeshpawar.myaiskills.core.common

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import kotlin.test.Test

class ResultTest {
    private val success: Result<Int, DataError.Local> = Result.Success(2)
    private val failure: Result<Int, DataError.Local> = Result.Error(DataError.Local.DISK_FULL)

    @Test
    fun `map changes the data of a success and keeps the error of a failure`() {
        assertThat(success.map { it * 2 }).isEqualTo(Result.Success(4))
        assertThat(failure.map { it * 2 }).isEqualTo(failure)
    }

    @Test
    fun `only the matching action runs`() {
        val calls = mutableListOf<String>()

        success.onSuccess { calls += "success $it" }.onFailure { calls += "wrong" }
        failure.onSuccess { calls += "wrong" }.onFailure { calls += "failure $it" }

        assertThat(calls).containsExactly("success 2", "failure DISK_FULL")
    }

    @Test
    fun `an empty result drops the data and keeps the error`() {
        assertThat(success.asEmptyResult()).isEqualTo(Result.Success(Unit))
        assertThat(failure.asEmptyResult()).isEqualTo(failure)
    }
}
