package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.Res
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_add
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_block
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_check
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_check_circle
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_chevron_right
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_close
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_content_copy
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_create_new_folder
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_delete
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_error
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_expand_more
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_folder
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_folder_off
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_folder_open
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_folder_special
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_info
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_layers
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_lock
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_minus
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_play_arrow
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_public
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_restart_alt
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_search
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_sync
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_terminal
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.ic_warning
import org.jetbrains.compose.resources.painterResource

/** The app's icons. */
object AppIcons {
    val App: Painter @Composable get() = painterResource(Res.drawable.ic_terminal)
    val Search: Painter @Composable get() = painterResource(Res.drawable.ic_search)
    val Sync: Painter @Composable get() = painterResource(Res.drawable.ic_sync)
    val Lock: Painter @Composable get() = painterResource(Res.drawable.ic_lock)
    val Folder: Painter @Composable get() = painterResource(Res.drawable.ic_folder)
    val FolderOpen: Painter @Composable get() = painterResource(Res.drawable.ic_folder_open)
    val FolderMissing: Painter @Composable get() = painterResource(Res.drawable.ic_folder_off)
    val FolderCustom: Painter @Composable get() = painterResource(Res.drawable.ic_folder_special)
    val AddFolder: Painter @Composable get() = painterResource(Res.drawable.ic_create_new_folder)
    val Global: Painter @Composable get() = painterResource(Res.drawable.ic_public)
    val ExpandMore: Painter @Composable get() = painterResource(Res.drawable.ic_expand_more)
    val ChevronRight: Painter @Composable get() = painterResource(Res.drawable.ic_chevron_right)
    val Close: Painter @Composable get() = painterResource(Res.drawable.ic_close)
    val Check: Painter @Composable get() = painterResource(Res.drawable.ic_check)
    val CheckCircle: Painter @Composable get() = painterResource(Res.drawable.ic_check_circle)
    val Copy: Painter @Composable get() = painterResource(Res.drawable.ic_content_copy)
    val Overrides: Painter @Composable get() = painterResource(Res.drawable.ic_layers)
    val Plus: Painter @Composable get() = painterResource(Res.drawable.ic_add)
    val Minus: Painter @Composable get() = painterResource(Res.drawable.ic_minus)
    val Remove: Painter @Composable get() = painterResource(Res.drawable.ic_delete)
    val Reset: Painter @Composable get() = painterResource(Res.drawable.ic_restart_alt)
    val Run: Painter @Composable get() = painterResource(Res.drawable.ic_play_arrow)
    val Warning: Painter @Composable get() = painterResource(Res.drawable.ic_warning)
    val Info: Painter @Composable get() = painterResource(Res.drawable.ic_info)
    val Error: Painter @Composable get() = painterResource(Res.drawable.ic_error)
    val Unavailable: Painter @Composable get() = painterResource(Res.drawable.ic_block)
}
