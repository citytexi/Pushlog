package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.snackbar.PushlogSnackbarHost
import com.citytexi.pushlog.core.designsystem.component.snackbar.PushlogSnackbarHostState
import com.citytexi.pushlog.core.designsystem.component.snackbar.PushlogSnackbarResult
import com.citytexi.pushlog.core.designsystem.component.snackbar.PushlogSnackbarStrategy
import com.citytexi.pushlog.core.designsystem.component.snackbar.PushlogSnackbarVariant
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold
import kotlinx.coroutines.launch

private const val ACTION = "Undo"
private const val LONG_ACTION = "Open the archive to see it"
private const val LONG_MESSAGE = "Moved to the archive. You can open the archive at any time and take it out again."
private const val QUEUED_COUNT = 3

/** Registers the PushlogSnackbarHost screen for [PushlogSnackbarHostPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogSnackbarHostPreviewEntry(onBack: () -> Unit) {
    entry<PushlogSnackbarHostPreviewKey> {
        val state = remember { PushlogSnackbarHostState() }
        // The host sits over the scaffold because the scaffold scrolls its content.
        Box(Modifier.fillMaxSize()) {
            PreviewScaffold(title = "PushlogSnackbarHost", onBack = onBack) { PushlogSnackbarHostPreviewContent(state) }
            PushlogSnackbarHost(state, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** One button per snackbar case and the last result. The caller places the host for [state]. Draws no background of its own. */
@Composable
fun PushlogSnackbarHostPreviewContent(state: PushlogSnackbarHostState) {
    var lastResult by remember { mutableStateOf<PushlogSnackbarResult?>(null) }
    val scope = rememberCoroutineScope()
    // One coroutine per call, so a later call can replace or queue behind an earlier one.
    val launchShow: (suspend PushlogSnackbarHostState.() -> PushlogSnackbarResult) -> Unit = { call ->
        scope.launch { lastResult = state.call() }
    }
    PreviewBody {
        SheetText("Last result: ${lastResult ?: "none"}")
        // Pressed while a bar is up, so they stay at the top where the bar cannot cover them.
        StrategyButtons(launchShow)
        PushlogSnackbarVariant.entries.forEach { variant ->
            PushlogActionButton(variant.name, { launchShow { show("Saved", variant = variant) } })
        }
        PushlogActionButton("With action", { launchShow { show("Moved to the archive", ACTION) } })
        PushlogActionButton("Long message", { launchShow { show(LONG_MESSAGE, ACTION) } })
        PushlogActionButton("Long label", { launchShow { show(LONG_MESSAGE, LONG_ACTION) } })
    }
}

/** Messages are numbered so that replacing and queueing can be told apart. */
@Composable
private fun StrategyButtons(launchShow: (suspend PushlogSnackbarHostState.() -> PushlogSnackbarResult) -> Unit) {
    var replaceCount by remember { mutableIntStateOf(0) }
    PushlogActionButton(
        text = "Replace immediately",
        onClick = {
            val number = ++replaceCount
            launchShow { show("Replacement $number", ACTION, strategy = PushlogSnackbarStrategy.IMMEDIATE) }
        },
    )
    PushlogActionButton(
        text = "Queue $QUEUED_COUNT in a row",
        onClick = {
            repeat(QUEUED_COUNT) { index ->
                launchShow { show("Queued ${index + 1} of $QUEUED_COUNT", ACTION, strategy = PushlogSnackbarStrategy.QUEUED) }
            }
        },
    )
}
