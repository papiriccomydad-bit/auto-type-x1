package com.shyam.autotypex1.domain.typing

import com.shyam.autotypex1.domain.repository.BluetoothRepository
import com.shyam.autotypex1.domain.repository.ScriptRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class TypingController(
    private val engine: HumanTypingEngine,
    private val bluetoothRepository: BluetoothRepository,
    private val scriptRepository: ScriptRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    private val _typingState =
        MutableStateFlow<TypingState>(TypingState.Idle)
    val typingState: StateFlow<TypingState> =
        _typingState.asStateFlow()

    private val _progress =
        MutableStateFlow(TypingProgress())
    val progress: StateFlow<TypingProgress> =
        _progress.asStateFlow()

    private val mutex = Mutex()
    private var activeJob: Job? = null
    private val heldKeys = mutableSetOf<Char>()
    @Volatile
    private var isPaused = false
    @Volatile
    private var pauseStartTimestamp = 0L
    @Volatile
    private var totalPausedMs = 0L

    fun isCurrentlyPaused(): Boolean =
        isPaused ||
        _typingState.value is TypingState.Paused

    suspend fun startTyping(
        script: String,
        profile: TypingProfile = TypingProfile.NORMAL,
        seed: Long? = null,
        scope: CoroutineScope,
        nextScriptId: Long? = null
    ): Result<Unit> = mutex.withLock {
        when (_typingState.value) {
            is TypingState.Typing,
            is TypingState.Preparing,
            is TypingState.Paused -> {
                return Result.failure(
                    IllegalStateException(
                        "A typing session is already active"
                    )
                )
            }
            else -> Unit
        }

        if (!bluetoothRepository.isConnected()) {
            _typingState.value =
                TypingState.Failed(
                    TypingFailure.NoHidConnection
                )
            return Result.failure(
                IllegalStateException(
                    "No active HID connection"
                )
            )
        }

        val validation =
            CharacterValidator.validate(script)
        if (validation.sanitizedScript.isEmpty()) {
            _typingState.value =
                TypingState.Failed(
                    TypingFailure.ScriptEmpty
                )
            return Result.failure(
                IllegalArgumentException(
                    "Script contains no supported characters"
                )
            )
        }

        isPaused = false
        pauseStartTimestamp = 0L
        totalPausedMs = 0L
        _typingState.value = TypingState.Preparing
        _progress.value =
            TypingProgress(
                totalChars =
                    validation.sanitizedScript.length
            )

        activeJob = scope.launch(dispatcher) {
            val random = seed?.let {
                SeededTypingRandom(it)
            } ?: DefaultTypingRandom()
            val events =
                engine.generate(script, profile, random)
            val totalEvents = events.size
            val totalChars =
                validation.sanitizedScript.length
            val startTime =
                System.currentTimeMillis()

            var currentEventIdx = 0
            var currentCharIdx = 0

            try {
                for (event in events) {
                    ensureActive()

                    while (isPaused ||
                        _typingState.value
                            is TypingState.Paused
                    ) {
                        heldKeys.clear()
                        bluetoothRepository
                            .releaseAllKeys()
                        delay(50)
                        ensureActive()
                    }

                    if (!bluetoothRepository
                            .isConnected()
                    ) {
                        _typingState.value =
                            TypingState.Failed(
                                TypingFailure
                                    .BluetoothDisconnected,
                                _progress.value
                            )
                        return@launch
                    }

                    if (event.delayMs > 0) {
                        delay(event.delayMs)
                    }
                    ensureActive()

                    while (isPaused ||
                        _typingState.value
                            is TypingState.Paused
                    ) {
                        heldKeys.clear()
                        bluetoothRepository
                            .releaseAllKeys()
                        delay(50)
                        ensureActive()
                    }

                    val sendResult = when (
                        val action = event.action
                    ) {
                        is KeyAction.KeyDown -> {
                            heldKeys.add(action.char)
                            currentCharIdx++
                            bluetoothRepository
                                .sendKeyDown(action.char)
                        }
                        is KeyAction.KeyUp -> {
                            heldKeys.remove(
                                action.char
                            )
                            bluetoothRepository
                                .sendKeyUp()
                        }
                        is KeyAction
                            .ModifierDown -> {
                            Result.success(true)
                        }
                        is KeyAction
                            .ModifierUp -> {
                            bluetoothRepository
                                .sendKeyUp()
                        }
                        is KeyAction
                            .Backspace -> {
                            val down =
                                bluetoothRepository
                                    .sendKeyDown('\b')
                            delay(20)
                            val up =
                                bluetoothRepository
                                    .sendKeyUp()
                            if (down.isSuccess &&
                                up.isSuccess
                            ) {
                                Result.success(true)
                            } else {
                                Result.failure(
                                    down
                                        .exceptionOrNull()
                                        ?: up
                                            .exceptionOrNull()
                                        ?: Exception(
                                            "Backspace send failed"
                                        )
                                )
                            }
                        }
                    }

                    if (sendResult.isFailure) {
                        val failureReason =
                            if (!bluetoothRepository
                                    .isConnected()
                            ) {
                                TypingFailure
                                    .BluetoothDisconnected
                            } else {
                                TypingFailure
                                    .HidSendFailed
                            }
                        _typingState.value =
                            TypingState.Failed(
                                failureReason,
                                _progress.value
                            )
                        return@launch
                    }

                    currentEventIdx++
                    val elapsed =
                        (System.currentTimeMillis()
                                - startTime
                                - totalPausedMs)
                            .coerceAtLeast(0L)
                    val percentage =
                        if (totalEvents > 0) {
                            (currentEventIdx.toFloat()
                                    / totalEvents) * 100f
                        } else {
                            100f
                        }

                    val currentProg =
                        TypingProgress(
                            currentEvent =
                                currentEventIdx,
                            totalEvents =
                                totalEvents,
                            currentCharIndex =
                                currentCharIdx
                                    .coerceAtMost(
                                        totalChars
                                    ),
                            totalChars = totalChars,
                            percentage =
                                percentage
                                    .coerceIn(0f, 100f),
                            elapsedMs = elapsed
                        )
                    _progress.value = currentProg
                    if (!isPaused &&
                        _typingState.value
                            !is TypingState.Paused
                    ) {
                        _typingState.value =
                            TypingState
                                .Typing(currentProg)
                    }
                }

                val totalElapsed =
                    (System.currentTimeMillis()
                            - startTime
                            - totalPausedMs)
                        .coerceAtLeast(0L)
                _typingState.value =
                    TypingState.Completed(
                        totalChars,
                        totalElapsed
                    )

                if (nextScriptId != null) {
                    delay(2000)
                    scriptRepository
                        .selectScript(
                            nextScriptId
                        )
                }

            } catch (e: CancellationException) {
                _typingState.value =
                    TypingState.Idle
                _progress.value =
                    TypingProgress()
                throw e
            } catch (e: Exception) {
                _typingState.value =
                    TypingState.Failed(
                        TypingFailure
                            .InvalidState(
                                e.message
                                    ?: "Unexpected error"
                            ),
                        _progress.value
                    )
            } finally {
                withContext(NonCancellable) {
                    heldKeys.clear()
                    bluetoothRepository
                        .releaseAllKeys()
                }
            }
        }

        return Result.success(Unit)
    }

    suspend fun pauseTyping() =
        mutex.withLock {
            if (_typingState.value
                    is TypingState.Typing ||
                _typingState.value
                    is TypingState.Preparing
            ) {
                isPaused = true
                pauseStartTimestamp =
                    System.currentTimeMillis()
                heldKeys.clear()
                bluetoothRepository
                    .releaseAllKeys()
                _typingState.value =
                    TypingState.Paused(
                        _progress.value
                    )
            }
        }

    suspend fun resumeTyping() =
        mutex.withLock {
            if (isPaused ||
                _typingState.value
                    is TypingState.Paused
            ) {
                isPaused = false
                if (pauseStartTimestamp > 0L) {
                    totalPausedMs +=
                        (System.currentTimeMillis()
                                - pauseStartTimestamp)
                    pauseStartTimestamp = 0L
                }
                _typingState.value =
                    TypingState.Typing(
                        _progress.value
                    )
            }
        }

    suspend fun stopTyping() =
        mutex.withLock {
            isPaused = false
            pauseStartTimestamp = 0L
            totalPausedMs = 0L
            val job = activeJob
            activeJob = null
            if (job != null &&
                job.isActive
            ) {
                _typingState.value =
                    TypingState.Cancelling
                job.cancel()
                try {
                    job.join()
                } catch (_: Exception) {
                }
            }
            heldKeys.clear()
            bluetoothRepository
                .releaseAllKeys()
            _progress.value =
                TypingProgress()
            _typingState.value =
                TypingState.Idle
        }

    fun reset() {
        _typingState.value =
            TypingState.Idle
        _progress.value =
            TypingProgress()
    }
}   
