package com.example.model

import com.squareup.moshi.JsonClass
import kotlin.math.roundToInt

enum class SubNodeType {
    IDEA,
    VERSE_READ,
    VERSE_REF,
    MEDIA
}

@JsonClass(generateAdapter = true)
data class SubNode(
    val id: String,
    val type: SubNodeType,
    val text: String,
    val reference: String = "",
    val verseFullText: String = "",
    val imagePath: String = ""
)

@JsonClass(generateAdapter = true)
data class SpeechBranch(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    val colorIndex: Int,
    val isCollapsed: Boolean = false,
    val subNodes: List<SubNode> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SpeechTalk(
    val id: String,
    val talkNumber: String = "",
    val title: String,
    val objective: String = "",
    val targetDurationMinutes: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val branches: List<SpeechBranch> = emptyList()
) {
    val branchesTotalMinutes: Int
        get() = branches.sumOf { it.durationMinutes }

    val totalDurationMinutes: Int
        get() = if (targetDurationMinutes > 0) targetDurationMinutes else branchesTotalMinutes
}

@JsonClass(generateAdapter = true)
data class SpeechLibraryBackup(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val talks: List<SpeechTalk> = emptyList()
)

fun rescaleBranchesToTarget(
    branches: List<SpeechBranch>,
    targetMinutes: Int
): List<SpeechBranch> {
    if (branches.isEmpty() || targetMinutes <= 0) return branches
    val currentSum = branches.sumOf { it.durationMinutes }.coerceAtLeast(1)
    val minPerBranch = if (targetMinutes >= branches.size) 1 else 0

    val scaled = branches.map { branch ->
        val exact = branch.durationMinutes.toDouble() * targetMinutes / currentSum
        exact.roundToInt().coerceAtLeast(minPerBranch)
    }.toMutableList()

    var diff = targetMinutes - scaled.sum()
    if (diff != 0) {
        val anchorIndex = scaled.indices.maxByOrNull { scaled[it] } ?: 0
        scaled[anchorIndex] = (scaled[anchorIndex] + diff).coerceAtLeast(1)
        diff = targetMinutes - scaled.sum()
        // Fine adjust remaining difference across branches if needed
        var i = 0
        while (diff != 0 && i < scaled.size * 2) {
            val idx = i % scaled.size
            if (diff > 0) {
                scaled[idx] += 1
                diff--
            } else if (scaled[idx] > 1) {
                scaled[idx] -= 1
                diff++
            }
            i++
        }
    }

    return branches.mapIndexed { index, branch ->
        branch.copy(durationMinutes = scaled[index].coerceAtLeast(1))
    }
}
