package com.citytexi.pushlog.core.designsystem.component.snackbar

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PushlogSnackbarHostStateTest {
    private val state = PushlogSnackbarHostState(uptimeMillis = { 0L })

    @Test
    fun finishReturnsEachResult() =
        runTest {
            listOf(PushlogSnackbarResult.ACTION_PERFORMED, PushlogSnackbarResult.TIMED_OUT).forEach { expected ->
                val call = showAsync("가")

                assertTrue(finishCurrent(expected))

                assertEquals(expected, call.await())
                assertNull(state.current)
            }
        }

    @Test
    fun immediateReplacesCurrentAndDropsQueue() =
        runTest {
            val dropped =
                listOf(
                    showAsync("가"),
                    showAsync("나", PushlogSnackbarStrategy.QUEUED),
                    showAsync("다", PushlogSnackbarStrategy.QUEUED),
                )

            val last = showAsync("라", PushlogSnackbarStrategy.IMMEDIATE)

            assertEquals(List(3) { PushlogSnackbarResult.REPLACED }, dropped.awaitAll())
            assertEquals("라", state.current?.message)
            finishCurrent()
            assertEquals(PushlogSnackbarResult.TIMED_OUT, last.await())
            assertNull("queue was dropped", state.current)
        }

    // 버려진 호출의 디스패처가 밀려 아직 재개되지 않아도 버려진 항목이 다음 차례로 나오면 안 된다.
    @Test
    fun droppedItemsNeverShowBeforeTheirCallersResume() =
        runTest {
            launch { state.show("가") }
            launch { state.show("나", strategy = PushlogSnackbarStrategy.QUEUED) }
            runCurrent()

            showAsync("다", PushlogSnackbarStrategy.IMMEDIATE)
            finishCurrent()

            assertNull(state.current)
        }

    @Test
    fun queuedShowsInCallOrder() =
        runTest {
            showAsync("가")
            showAsync("나", PushlogSnackbarStrategy.QUEUED)
            showAsync("다", PushlogSnackbarStrategy.QUEUED)

            assertEquals("가", state.current?.message)
            finishCurrent()
            assertEquals("나", state.current?.message)
            finishCurrent()
            assertEquals("다", state.current?.message)
            finishCurrent()
            assertNull(state.current)
        }

    @Test
    fun defaultStrategyReplaces() =
        runTest {
            val first = async(UnconfinedTestDispatcher(testScheduler)) { state.show("가") }
            val second = async(UnconfinedTestDispatcher(testScheduler)) { state.show("나") }

            assertEquals(PushlogSnackbarResult.REPLACED, first.await())
            assertEquals("나", state.current?.message)
            second.cancel()
        }

    @Test
    fun cancellingShownItemMovesToNext() =
        runTest {
            val shown = showAsync("가")
            showAsync("나", PushlogSnackbarStrategy.QUEUED)

            shown.cancel()

            assertEquals("나", state.current?.message)
            finishCurrent()
        }

    @Test
    fun cancellingQueuedItemLeavesOthers() =
        runTest {
            showAsync("가")
            val queued = showAsync("나", PushlogSnackbarStrategy.QUEUED)
            showAsync("다", PushlogSnackbarStrategy.QUEUED)

            queued.cancel()

            assertEquals("가", state.current?.message)
            finishCurrent()
            assertEquals("다", state.current?.message)
            finishCurrent()
        }

    @Test
    fun alreadyCancelledCallDoesNotReplace() =
        runTest {
            val shown = showAsync("가")
            val item = state.current

            val cancelled =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    cancel()
                    state.show("나")
                }

            assertTrue(cancelled.isCancelled)
            assertTrue(state.current === item)
            assertTrue(shown.isActive)
            finishCurrent()
        }

    @Test
    fun onlyFirstFinishWins() =
        runTest {
            val first = showAsync("가")
            val second = showAsync("나", PushlogSnackbarStrategy.QUEUED)
            val item = checkNotNull(state.current)

            assertTrue(state.finish(item, PushlogSnackbarResult.ACTION_PERFORMED))
            assertFalse(state.finish(item, PushlogSnackbarResult.TIMED_OUT))

            assertEquals(PushlogSnackbarResult.ACTION_PERFORMED, first.await())
            assertEquals("나", state.current?.message)
            assertTrue(second.isActive)
            finishCurrent()
        }

    @Test
    fun callerMayShowAgainRightAfterResult() =
        runTest {
            val calls =
                async(UnconfinedTestDispatcher(testScheduler)) {
                    listOf(state.show("가"), state.show("나"))
                }

            finishCurrent(PushlogSnackbarResult.ACTION_PERFORMED)

            assertEquals("나", state.current?.message)
            finishCurrent()
            assertEquals(
                listOf(PushlogSnackbarResult.ACTION_PERFORMED, PushlogSnackbarResult.TIMED_OUT),
                calls.await(),
            )
        }

    // 교체된 쪽이 결과를 받은 자리에서 곧바로 다시 부르면, 교체한 쪽은 아직 기다리기도 전에 교체된다.
    @Test
    fun replacedCallerMayShowAgainRightAfterResult() =
        runTest {
            val replaced =
                async(UnconfinedTestDispatcher(testScheduler)) {
                    listOf(state.show("가"), state.show("다"))
                }

            val replacing = state.show("나")

            assertEquals(PushlogSnackbarResult.REPLACED, replacing)
            assertEquals("다", state.current?.message)
            finishCurrent()
            assertEquals(
                listOf(PushlogSnackbarResult.REPLACED, PushlogSnackbarResult.TIMED_OUT),
                replaced.await(),
            )
        }

    @Test
    fun concurrentCallsAllFinish() =
        runTest {
            // runTest의 가상 시간이 아니라 실제 시간으로 제한해야 멈춘 호출을 잡는다.
            withContext(Dispatchers.Default) {
                withTimeout(CONCURRENT_TIMEOUT_MILLIS) {
                    val calls = List(CONCURRENT_CALLS) { index -> async { state.show("$index", strategy = strategyOf(index)) } }

                    while (calls.any { it.isActive }) {
                        state.current?.let { state.finish(it, PushlogSnackbarResult.TIMED_OUT) }
                        yield()
                    }

                    val unexpected = calls.awaitAll() - setOf(PushlogSnackbarResult.TIMED_OUT, PushlogSnackbarResult.REPLACED)
                    assertEquals(emptyList<PushlogSnackbarResult>(), unexpected)
                }
            }
            assertNull(state.current)
        }

    // 모두 대기시키므로 취소하지 않은 호출은 하나도 빠짐없이 제 차례에 끝나야 한다.
    @Test
    fun concurrentCancellationsDropOnlyTheirOwnItems() =
        runTest {
            withContext(Dispatchers.Default) {
                withTimeout(CONCURRENT_TIMEOUT_MILLIS) {
                    repeat(CANCEL_ROUNDS) { round ->
                        val calls =
                            List(CANCEL_CALLS) { index ->
                                async(
                                    start = CoroutineStart.UNDISPATCHED,
                                ) { state.show("$index", strategy = PushlogSnackbarStrategy.QUEUED) }
                            }
                        val (cancelled, kept) = calls.withIndex().partition { it.index % 2 == 0 }
                        cancelled.forEach { launch { it.value.cancel() } }
                        while (calls.any { !it.isCompleted }) {
                            state.current?.let { state.finish(it, PushlogSnackbarResult.TIMED_OUT) }
                            yield()
                        }
                        assertEquals("round $round", List(kept.size) { PushlogSnackbarResult.TIMED_OUT }, kept.map { it.value.await() })
                        assertNull("round $round", state.current)
                    }
                }
            }
        }

    @Test
    fun currentCarriesActionLabelAndVariant() =
        runTest {
            async(UnconfinedTestDispatcher(testScheduler)) {
                state.show("가", actionLabel = "되돌리기", variant = PushlogSnackbarVariant.CRITICAL)
            }

            assertEquals("되돌리기", state.current?.actionLabel)
            assertEquals(PushlogSnackbarVariant.CRITICAL, state.current?.variant)
            finishCurrent()
        }

    @Test
    fun blankActionLabelIsNoAction() =
        runTest {
            listOf("", "  ").forEach { label ->
                async(UnconfinedTestDispatcher(testScheduler)) { state.show("가", actionLabel = label) }

                assertEquals("가", state.current?.message)
                assertNull(state.current?.actionLabel)
                finishCurrent()
            }
        }

    @Test
    fun itemToStringHidesMessage() {
        val item = SnackbarItem("숨길 메시지", "숨길 라벨", PushlogSnackbarVariant.DEFAULT)

        assertFalse(item.toString().contains("숨길"))
    }

    private fun TestScope.showAsync(
        message: String,
        strategy: PushlogSnackbarStrategy = PushlogSnackbarStrategy.IMMEDIATE,
    ): Deferred<PushlogSnackbarResult> =
        async(UnconfinedTestDispatcher(testScheduler)) {
            state.show(message, strategy = strategy)
        }

    private fun finishCurrent(result: PushlogSnackbarResult = PushlogSnackbarResult.TIMED_OUT): Boolean =
        state.finish(checkNotNull(state.current), result)

    private fun strategyOf(index: Int): PushlogSnackbarStrategy =
        if (index % IMMEDIATE_EVERY == 0) PushlogSnackbarStrategy.IMMEDIATE else PushlogSnackbarStrategy.QUEUED

    private companion object {
        const val CONCURRENT_CALLS = 200
        const val CONCURRENT_TIMEOUT_MILLIS = 30_000L
        const val CANCEL_ROUNDS = 200
        const val CANCEL_CALLS = 40

        // 즉시 교체가 드물어야 대기열이 쌓인 채로 경쟁한다.
        const val IMMEDIATE_EVERY = 5
    }
}
