package com.thekalpeshpawar.myaiskills.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import kotlinx.serialization.Serializable

@Serializable
data object LibraryRoute

/** Shows the details of one item, with a way to close them and to open another item. */
typealias ItemPane = @Composable (
    id: ItemId,
    onClose: () -> Unit,
    onOpenItem: (ItemId) -> Unit,
    modifier: Modifier,
) -> Unit

/** @param itemPane The details beside the list, or instead of it in a narrow window. */
fun NavGraphBuilder.libraryGraph(itemPane: ItemPane, onOpenSources: () -> Unit) {
    composable<LibraryRoute> {
        LibraryRoot(itemPane, onOpenSources)
    }
}
