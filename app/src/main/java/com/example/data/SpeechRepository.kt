package com.example.data

import com.example.model.SpeechBranch
import com.example.model.SpeechLibraryBackup
import com.example.model.SpeechTalk
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class SpeechRepository(private val speechDao: SpeechDao) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val branchListType = Types.newParameterizedType(
        List::class.java,
        SpeechBranch::class.java
    )
    private val branchesAdapter = moshi.adapter<List<SpeechBranch>>(branchListType)
    private val backupAdapter = moshi.adapter(SpeechLibraryBackup::class.java).indent("  ")
    private val talkListType = Types.newParameterizedType(List::class.java, SpeechTalk::class.java)
    private val talkListAdapter = moshi.adapter<List<SpeechTalk>>(talkListType)

    val talks: Flow<List<SpeechTalk>> = speechDao.getAllSpeeches().map { entities ->
        entities.map { entity -> entity.toDomain() }
    }

    suspend fun ensureDemoSeeded() {
        if (speechDao.getSpeechCount() == 0) {
            saveTalk(DemoTalkProvider.createDemoTalk())
        }
    }

    suspend fun saveTalk(talk: SpeechTalk) {
        val updated = talk.copy(updatedAt = System.currentTimeMillis())
        speechDao.upsertSpeech(updated.toEntity())
    }

    suspend fun duplicateTalk(talk: SpeechTalk): SpeechTalk {
        val copy = talk.copy(
            id = UUID.randomUUID().toString(),
            title = "${talk.title} (Copie)",
            updatedAt = System.currentTimeMillis(),
            branches = talk.branches.map { branch ->
                branch.copy(
                    id = UUID.randomUUID().toString(),
                    subNodes = branch.subNodes.map { node ->
                        node.copy(id = UUID.randomUUID().toString())
                    }
                )
            }
        )
        speechDao.upsertSpeech(copy.toEntity())
        return copy
    }

    suspend fun deleteTalk(id: String) {
        speechDao.deleteById(id)
    }

    suspend fun importTalks(importedTalks: List<SpeechTalk>): Int {
        if (importedTalks.isEmpty()) return 0
        val sanitized = importedTalks.map { talk ->
            talk.copy(
                id = talk.id.ifBlank { UUID.randomUUID().toString() },
                updatedAt = System.currentTimeMillis()
            ).toEntity()
        }
        speechDao.upsertAll(sanitized)
        return sanitized.size
    }

    fun exportLibraryJson(talks: List<SpeechTalk>): String {
        val backup = SpeechLibraryBackup(
            version = 1,
            exportedAt = System.currentTimeMillis(),
            talks = talks
        )
        return backupAdapter.toJson(backup)
    }

    fun parseLibraryJson(rawJson: String): List<SpeechTalk> {
        val trimmed = rawJson.trim()
        if (trimmed.startsWith("[")) {
            return talkListAdapter.fromJson(trimmed).orEmpty()
        }
        val backup = backupAdapter.fromJson(trimmed)
        if (backup != null && backup.talks.isNotEmpty()) {
            return backup.talks
        }
        val singleTalkAdapter = moshi.adapter(SpeechTalk::class.java)
        val single = runCatching { singleTalkAdapter.fromJson(trimmed) }.getOrNull()
        return listOfNotNull(single)
    }

    private fun SpeechEntity.toDomain(): SpeechTalk {
        val parsedBranches = runCatching {
            branchesAdapter.fromJson(branchesJson)
        }.getOrNull().orEmpty()
        return SpeechTalk(
            id = id,
            talkNumber = talkNumber,
            title = title,
            objective = objective,
            targetDurationMinutes = targetDurationMinutes,
            updatedAt = updatedAt,
            branches = parsedBranches
        )
    }

    private fun SpeechTalk.toEntity(): SpeechEntity {
        return SpeechEntity(
            id = id,
            talkNumber = talkNumber,
            title = title,
            objective = objective,
            targetDurationMinutes = targetDurationMinutes,
            updatedAt = updatedAt,
            branchesJson = branchesAdapter.toJson(branches)
        )
    }
}
