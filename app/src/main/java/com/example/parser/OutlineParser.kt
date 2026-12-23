package com.example.parser

import com.example.model.SpeechBranch
import com.example.model.SpeechTalk
import com.example.model.SubNode
import com.example.model.SubNodeType
import java.util.UUID

object OutlineParser {

    private val talkNumberPrefixRegex = Regex(
        pattern = """^(?:discours\s+)?(?:n[°oº]\.?\s*|#\s*)(\d+[a-zA-Z]?)\s*[:.\-–—]?\s*(.+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val durationRegex = Regex(
        pattern = """\(\s*(\d+)\s*(?:min(?:utes?)?|mn|m)\s*\)""",
        option = RegexOption.IGNORE_CASE
    )

    private val trailingBracketOrParenRegex = Regex(
        pattern = """^(.*?)\s*([(\[][^()\[\]]+[)\]])\s*[.;:]?\s*$"""
    )

    private val leadingListMarkerRegex = Regex(
        pattern = """^(?:[-•*▪◦]+|\d+[.)]|[A-Za-z][.)]|[IVXivx]+[.)])\s+"""
    )

    private val objectivePrefixRegex = Regex(
        pattern = """^(?:objectif|but|th[èe]me|note)\s*[:\-–—]\s*(.+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val readKeywordRegex = Regex(
        pattern = """\blire\b""",
        option = RegexOption.IGNORE_CASE
    )

    private val mediaKeywordRegex = Regex(
        pattern = """\b(?:image|photo|vid[ée]o|illustration|exemple|m[ée]dia|diapo|sch[ée]ma|tableau|anecdote)\b""",
        option = RegexOption.IGNORE_CASE
    )

    private val verseRefPatternRegex = Regex(
        pattern = """^(?:[1-3]\s+)?[A-Za-zÀ-ÖØ-öø-ÿ.]+\s+\d+\s*:\s*\d+(?:\s*[-–,]\s*\d+)*$"""
    )

    fun parse(rawText: String): SpeechTalk {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            return SpeechTalk(
                id = UUID.randomUUID().toString(),
                title = "Nouveau discours",
                branches = emptyList()
            )
        }

        var talkNumber = ""
        var title = "Nouveau discours"
        var objective = ""
        val branches = mutableListOf<SpeechBranch>()

        var startIndex = 0
        val firstLine = lines.first()
        if (!durationRegex.containsMatchIn(firstLine)) {
            val numberMatch = talkNumberPrefixRegex.find(firstLine)
            if (numberMatch != null) {
                talkNumber = "N° ${numberMatch.groupValues[1].trim()}"
                title = numberMatch.groupValues[2].trim().ifEmpty { firstLine }
            } else {
                title = firstLine
            }
            startIndex = 1
        }

        var currentBranchTitle: String? = null
        var currentBranchMinutes = 5
        var currentSubNodes = mutableListOf<SubNode>()

        fun flushCurrentBranch() {
            val branchTitle = currentBranchTitle ?: return
            branches.add(
                SpeechBranch(
                    id = UUID.randomUUID().toString(),
                    title = branchTitle,
                    durationMinutes = currentBranchMinutes.coerceAtLeast(1),
                    colorIndex = branches.size % 6,
                    isCollapsed = false,
                    subNodes = currentSubNodes.toList()
                )
            )
            currentSubNodes = mutableListOf()
        }

        for (i in startIndex until lines.size) {
            val line = lines[i]

            if (branches.isEmpty() && currentBranchTitle == null) {
                val objMatch = objectivePrefixRegex.find(line)
                if (objMatch != null) {
                    objective = objMatch.groupValues[1].trim()
                    continue
                }
            }

            val durMatch = durationRegex.find(line)
            if (durMatch != null) {
                flushCurrentBranch()
                val minutes = durMatch.groupValues[1].toIntOrNull() ?: 5
                val cleanBranchTitle = line
                    .replace(durationRegex, "")
                    .replace(leadingListMarkerRegex, "")
                    .trim()
                    .trimEnd(':', '-', '–', '—')
                    .trim()
                    .ifEmpty { "Partie ${branches.size + 1}" }
                currentBranchTitle = cleanBranchTitle
                currentBranchMinutes = minutes
            } else {
                if (currentBranchTitle == null) {
                    if (objective.isEmpty() && !line.startsWith("-") && !line.startsWith("•") && branches.isEmpty()) {
                        objective = line
                        continue
                    } else {
                        currentBranchTitle = "Introduction"
                        currentBranchMinutes = 5
                    }
                }
                val parsedNode = parseSubNode(line)
                currentSubNodes.add(parsedNode)
            }
        }

        flushCurrentBranch()

        return SpeechTalk(
            id = UUID.randomUUID().toString(),
            talkNumber = talkNumber,
            title = title,
            objective = objective,
            updatedAt = System.currentTimeMillis(),
            branches = branches
        )
    }

    internal fun parseSubNode(rawLine: String): SubNode {
        val cleaned = rawLine.replace(leadingListMarkerRegex, "").trim()
        val trailingMatch = trailingBracketOrParenRegex.find(cleaned)

        if (trailingMatch != null) {
            val mainText = trailingMatch.groupValues[1].trim()
            val bracketRaw = trailingMatch.groupValues[2].trim()
            val inner = bracketRaw.substring(1, bracketRaw.length - 1).trim()

            return when {
                readKeywordRegex.containsMatchIn(inner) -> {
                    val cleanRef = inner.replace(readKeywordRegex, "")
                        .trim()
                        .trimStart(':', '-', '–')
                        .trim()
                    val resolvedRef = cleanRef.ifEmpty { inner }
                    SubNode(
                        id = UUID.randomUUID().toString(),
                        type = SubNodeType.VERSE_READ,
                        text = mainText.ifEmpty { "Passage biblique à lire" },
                        reference = resolvedRef,
                        verseFullText = com.example.data.JwOrgVerseHelper.findLocalNwtVerse(resolvedRef).orEmpty()
                    )
                }

                mediaKeywordRegex.containsMatchIn(inner) || mediaKeywordRegex.containsMatchIn(mainText) -> {
                    SubNode(
                        id = UUID.randomUUID().toString(),
                        type = SubNodeType.MEDIA,
                        text = mainText.ifEmpty { inner },
                        reference = inner
                    )
                }

                com.example.data.JwOrgVerseHelper.isBibleReference(inner) ||
                    verseRefPatternRegex.matches(inner) ||
                    inner.contains(':') -> {
                    SubNode(
                        id = UUID.randomUUID().toString(),
                        type = SubNodeType.VERSE_REF,
                        text = mainText.ifEmpty { inner },
                        reference = inner,
                        verseFullText = com.example.data.JwOrgVerseHelper.findLocalNwtVerse(inner).orEmpty()
                    )
                }

                inner.matches(Regex("""^(?:w\d{2}|g\d{2}|mwb\d{2}|lff|it-\d|cl|cf|jy|rr|ijw[a-z]+|bt|kr|yp\d|bhs|bh|fy|hf|la|lc|lf|g\d{4}|w\d{4}).*""", RegexOption.IGNORE_CASE)) -> {
                    SubNode(
                        id = UUID.randomUUID().toString(),
                        type = SubNodeType.VERSE_REF,
                        text = mainText.ifEmpty { inner },
                        reference = inner
                    )
                }

                else -> {
                    SubNode(
                        id = UUID.randomUUID().toString(),
                        type = SubNodeType.IDEA,
                        text = cleaned
                    )
                }
            }
        }

        val inlineRead = readKeywordRegex.containsMatchIn(cleaned) && cleaned.contains(':')
        if (inlineRead) {
            return SubNode(
                id = UUID.randomUUID().toString(),
                type = SubNodeType.VERSE_READ,
                text = cleaned,
                reference = ""
            )
        }

        if (mediaKeywordRegex.containsMatchIn(cleaned)) {
            return SubNode(
                id = UUID.randomUUID().toString(),
                type = SubNodeType.MEDIA,
                text = cleaned
            )
        }

        return SubNode(
            id = UUID.randomUUID().toString(),
            type = SubNodeType.IDEA,
            text = cleaned
        )
    }
}
