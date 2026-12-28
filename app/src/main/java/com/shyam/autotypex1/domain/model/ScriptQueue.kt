package com.shyam.autotypex1.domain.model

data class ScriptQueue(
    val scripts: List<String>,
    val currentIndex: Int = 0,
    val isAutoMode: Boolean = true,
    val isPaused: Boolean = false,
    val isRunning: Boolean = false
) {
    val total: Int get() = scripts.size
    val progress: String
        get() = "${currentIndex + 1}/$total"

    val currentScript: String?
        get() = scripts.getOrNull(currentIndex)

    val isComplete: Boolean
        get() = currentIndex >= total

    fun next(): ScriptQueue = copy(currentIndex = currentIndex + 1)
    fun pause(): ScriptQueue = copy(isPaused = true)
    fun resume(): ScriptQueue = copy(isPaused = false)
    fun stop(): ScriptQueue = copy(isRunning = false, isPaused = false)
    fun setAutoMode(auto: Boolean) = copy(isAutoMode = auto)
}   
