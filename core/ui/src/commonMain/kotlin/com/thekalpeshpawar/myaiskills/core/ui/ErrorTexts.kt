package com.thekalpeshpawar.myaiskills.core.ui

import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.scan.DirectoryError
import com.thekalpeshpawar.myaiskills.core.scan.ReadFailure
import com.thekalpeshpawar.myaiskills.core.ui.resources.Res
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_directory_no_permission
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_directory_not_found
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_disk_full
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_file_missing
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_file_no_permission
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_file_unreadable
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_no_permission
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_not_a_directory
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_not_found
import com.thekalpeshpawar.myaiskills.core.ui.resources.error_storage

fun DirectoryError.toUiText(): UiText = UiText(
    when (this) {
        DirectoryError.NOT_FOUND -> Res.string.error_directory_not_found
        DirectoryError.NOT_A_DIRECTORY -> Res.string.error_not_a_directory
        DirectoryError.NO_PERMISSION -> Res.string.error_directory_no_permission
    },
)

fun ReadFailure.toUiText(): UiText = UiText(
    when (this) {
        ReadFailure.BROKEN_LINK -> Res.string.error_file_missing
        ReadFailure.NO_PERMISSION -> Res.string.error_file_no_permission
        ReadFailure.UNREADABLE -> Res.string.error_file_unreadable
    },
)

fun DataError.Local.toUiText(): UiText = UiText(
    when (this) {
        DataError.Local.DISK_FULL -> Res.string.error_disk_full
        DataError.Local.NOT_FOUND -> Res.string.error_not_found
        DataError.Local.NO_PERMISSION -> Res.string.error_no_permission
        DataError.Local.UNKNOWN -> Res.string.error_storage
    },
)
