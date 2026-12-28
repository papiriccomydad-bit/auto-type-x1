package com.shyam.autotypex1.domain.repository

import com.shyam.autotypex1.domain.model.Script
import kotlinx.coroutines.flow.Flow

interface ScriptRepository {
    fun getAllScripts(): Flow<List<Script>>

    fun getSelectedScript(): Flow<Script?>

    fun observeScriptById(id: Long): Flow<Script?>

    suspend fun getScriptById(id: Long): Script?

    suspend fun insertScript(script: Script): Long

    suspend fun updateScript(script: Script)

    suspend fun deleteScript(id: Long)

    suspend fun selectScript(id: Long)

    suspend fun clearSelection()

    suspend fun importFromLines(lines: List<String>): Int

    suspend fun getScriptCount(): Int
}   
