package com.thekalpeshpawar.myaiskills.core.model

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class AppScaleTest {
    @Test
    fun `the size moves in steps and stops at its limits`() {
        assertThat(AppScale.Normal.bigger().percent).isEqualTo(110)
        assertThat(AppScale.Normal.smaller().percent).isEqualTo(90)
        assertThat(AppScale.Biggest.bigger()).isEqualTo(AppScale.Biggest)
        assertThat(AppScale.Smallest.smaller()).isEqualTo(AppScale.Smallest)
    }

    @Test
    fun `any number becomes an allowed size`() {
        listOf(Int.MIN_VALUE to 80, 0 to 80, 119 to 110, 200 to 200, Int.MAX_VALUE to 200).forEach { (raw, expected) ->
            assertThat(AppScale.of(raw).percent, name = "$raw").isEqualTo(expected)
        }
    }
}
