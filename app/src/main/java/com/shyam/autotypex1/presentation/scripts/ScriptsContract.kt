package com.shyam.autotypex1.presentation.scripts

import com.shyam.autotypex1.domain.model.Script

data class ScriptsUiState(
    val scripts: List<Script> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

sealed interface ScriptsUiEvent {
    data class OnSelect(val scriptId: Long) : ScriptsUiEvent
    data class OnDelete(val scriptId: Long) : ScriptsUiEvent
    data class OnImportTxt(val lines: List<String>) : ScriptsUiEvent
    data object OnDismissError : ScriptsUiEvent
    data object OnCreateNew : ScriptsUiEvent
    data class OnEdit(val scriptId: Long) : ScriptsUiEvent
}   
