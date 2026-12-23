package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Helper for resolving Bible verses and publication references exclusively against:
 * - https://www.jw.org/fr/
 * - https://wol.jw.org/fr/wol/h/r30/lp-f
 *
 * Uses "La Bible. Traduction du monde nouveau (édition d'étude)" (nwtsty) for all verses.
 */
object JwOrgVerseHelper {

    const val JW_ORG_FR_HOME = "https://www.jw.org/fr/"
    const val WOL_FR_HOME = "https://wol.jw.org/fr/wol/h/r30/lp-f"
    const val JW_STUDY_BIBLE_EDITION_LABEL = "La Bible. Traduction du monde nouveau (édition d’étude)"
    const val JW_STUDY_BIBLE_HOME = "https://www.jw.org/fr/bibliotheque/bible/bible-d-etude/livres/"
    const val WOL_STUDY_BIBLE_HOME = "https://wol.jw.org/fr/wol/b/r30/lp-f/nwtsty"

    data class BibleBookInfo(
        val number: Int,
        val slug: String,
        val aliases: List<String>
    )

    data class ParsedBibleRef(
        val bookNumber: Int,
        val bookSlug: String,
        val chapter: Int,
        val verseStart: Int,
        val verseEnd: Int
    )

    private val bibleBooks: List<BibleBookInfo> = listOf(
        BibleBookInfo(1, "genese", listOf("genese", "gen", "gn")),
        BibleBookInfo(2, "exode", listOf("exode", "ex", "exo")),
        BibleBookInfo(3, "levitique", listOf("levitique", "lev", "lv")),
        BibleBookInfo(4, "nombres", listOf("nombres", "nom", "nb")),
        BibleBookInfo(5, "deuteronome", listOf("deuteronome", "deut", "dt")),
        BibleBookInfo(6, "josue", listOf("josue", "jos")),
        BibleBookInfo(7, "juges", listOf("juges", "jug", "jg")),
        BibleBookInfo(8, "ruth", listOf("ruth", "ru")),
        BibleBookInfo(9, "1-samuel", listOf("1 samuel", "1sam", "1 sam", "1s", "1 s")),
        BibleBookInfo(10, "2-samuel", listOf("2 samuel", "2sam", "2 sam", "2s", "2 s")),
        BibleBookInfo(11, "1-rois", listOf("1 rois", "1r", "1 r", "1roi")),
        BibleBookInfo(12, "2-rois", listOf("2 rois", "2r", "2 r", "2roi")),
        BibleBookInfo(13, "1-chroniques", listOf("1 chroniques", "1ch", "1 ch", "1chr", "1 chron")),
        BibleBookInfo(14, "2-chroniques", listOf("2 chroniques", "2ch", "2 ch", "2chr", "2 chron")),
        BibleBookInfo(15, "esdras", listOf("esdras", "esd")),
        BibleBookInfo(16, "nehemie", listOf("nehemie", "neh", "ne")),
        BibleBookInfo(17, "esther", listOf("esther", "est")),
        BibleBookInfo(18, "job", listOf("job", "jb")),
        BibleBookInfo(19, "psaumes", listOf("psaumes", "psaume", "ps", "psa")),
        BibleBookInfo(20, "proverbes", listOf("proverbes", "proverbe", "prov", "pr")),
        BibleBookInfo(21, "ecclesiaste", listOf("ecclesiaste", "ecc", "eccl", "ec")),
        BibleBookInfo(22, "chant-de-salomon", listOf("chant de salomon", "cantique", "ct", "chant")),
        BibleBookInfo(23, "isaie", listOf("isaie", "esaie", "is", "isa")),
        BibleBookInfo(24, "jeremie", listOf("jeremie", "jer", "jr")),
        BibleBookInfo(25, "lamentations", listOf("lamentations", "lam", "la")),
        BibleBookInfo(26, "ezechiel", listOf("ezechiel", "ez", "eze", "ezec")),
        BibleBookInfo(27, "daniel", listOf("daniel", "dan", "dn")),
        BibleBookInfo(28, "osee", listOf("osee", "os")),
        BibleBookInfo(29, "joel", listOf("joel", "jl")),
        BibleBookInfo(30, "amos", listOf("amos", "am")),
        BibleBookInfo(31, "abdias", listOf("abdias", "ab", "abd")),
        BibleBookInfo(32, "jonas", listOf("jonas", "jon")),
        BibleBookInfo(33, "michee", listOf("michee", "mi", "mic")),
        BibleBookInfo(34, "nahoum", listOf("nahoum", "na", "nah")),
        BibleBookInfo(35, "habacuc", listOf("habacuc", "hab", "habakuk")),
        BibleBookInfo(36, "sophonie", listOf("sophonie", "so", "soph")),
        BibleBookInfo(37, "aggee", listOf("aggee", "ag", "agg")),
        BibleBookInfo(38, "zacharie", listOf("zacharie", "za", "zach")),
        BibleBookInfo(39, "malachie", listOf("malachie", "ml", "mal")),
        BibleBookInfo(40, "matthieu", listOf("matthieu", "mat", "mt")),
        BibleBookInfo(41, "marc", listOf("marc", "mc", "mr")),
        BibleBookInfo(42, "luc", listOf("luc", "lc")),
        BibleBookInfo(43, "jean", listOf("jean", "jn")),
        BibleBookInfo(44, "actes", listOf("actes", "ac", "act")),
        BibleBookInfo(45, "romains", listOf("romains", "rom", "rm")),
        BibleBookInfo(46, "1-corinthiens", listOf("1 corinthiens", "1cor", "1 cor", "1co", "1 co")),
        BibleBookInfo(47, "2-corinthiens", listOf("2 corinthiens", "2cor", "2 cor", "2co", "2 co")),
        BibleBookInfo(48, "galates", listOf("galates", "gal", "ga")),
        BibleBookInfo(49, "ephesiens", listOf("ephesiens", "eph", "ep")),
        BibleBookInfo(50, "philippiens", listOf("philippiens", "phil", "php", "ph")),
        BibleBookInfo(51, "colossiens", listOf("colossiens", "col")),
        BibleBookInfo(52, "1-thessaloniciens", listOf("1 thessaloniciens", "1th", "1 th", "1thess", "1 thess")),
        BibleBookInfo(53, "2-thessaloniciens", listOf("2 thessaloniciens", "2th", "2 th", "2thess", "2 thess")),
        BibleBookInfo(54, "1-timothee", listOf("1 timothee", "1tm", "1 tm", "1tim", "1 tim")),
        BibleBookInfo(55, "2-timothee", listOf("2 timothee", "2tm", "2 tm", "2tim", "2 tim")),
        BibleBookInfo(56, "tite", listOf("tite", "tt")),
        BibleBookInfo(57, "philemon", listOf("philemon", "phm")),
        BibleBookInfo(58, "hebreux", listOf("hebreux", "heb", "he")),
        BibleBookInfo(59, "jacques", listOf("jacques", "jc", "jac", "ja")),
        BibleBookInfo(60, "1-pierre", listOf("1 pierre", "1p", "1 p", "1pi", "1 pi", "1pier")),
        BibleBookInfo(61, "2-pierre", listOf("2 pierre", "2p", "2 p", "2pi", "2 pi", "2pier")),
        BibleBookInfo(62, "1-jean", listOf("1 jean", "1jn", "1 jn", "1j", "1 j")),
        BibleBookInfo(63, "2-jean", listOf("2 jean", "2jn", "2 jn", "2j", "2 j")),
        BibleBookInfo(64, "3-jean", listOf("3 jean", "3jn", "3 jn", "3j", "3 j")),
        BibleBookInfo(65, "jude", listOf("jude", "jd")),
        BibleBookInfo(66, "revelation", listOf("revelation", "rev", "apocalypse", "apoc", "ap"))
    )

    private val aliasToBook: Map<String, BibleBookInfo> = buildMap {
        bibleBooks.forEach { info ->
            info.aliases.forEach { alias -> put(alias, info) }
        }
    }

    private val bibleRefRegex = Regex(
        pattern = """^([1-3]?\s*[a-zA-ZÀ-ÖØ-öø-ÿ.\s]+?)\s+(\d+)\s*:\s*(\d+)(?:\s*[-–,]\s*(\d+))?"""
    )

    private val offlineNwtVerses: Map<String, String> = mapOf(
        "1 corinthiens 8:5, 6" to "Car bien qu'il y ait ceux qu'on appelle « dieux », soit au ciel, soit sur la terre — et c'est vrai qu'il y a beaucoup de « dieux » et beaucoup de « seigneurs » —, il y a en réalité pour nous un seul Dieu, le Père, de qui viennent toutes choses, et nous existons pour lui ; et il y a un seul Seigneur, Jésus Christ, par l'intermédiaire de qui viennent toutes choses, et nous existons par son intermédiaire.",
        "1 timothee 6:9, 10" to "Mais ceux qui sont bien décidés à être riches tombent dans la tentation, dans un piège, et dans de nombreux désirs insensés et nuisibles qui plongent les hommes dans la destruction et la ruine. Car l'amour de l'argent est une racine de toutes sortes de choses mauvaises, et en aspirant à cet amour, certains se sont égarés loin de la foi et se sont transpercés partout de beaucoup de douleurs.",
        "romains 2:14, 15" to "En effet, quand des gens des nations qui n'ont pas la loi font naturellement ce que la loi demande, ces gens, bien que n'ayant pas la loi, sont une loi pour eux-mêmes. Ce sont ceux-là mêmes qui montrent que le contenu de la loi est écrit dans leur cœur, tandis que leur conscience témoigne avec eux et que, par leurs pensées, ils sont accusés ou même excusés.",
        "romains 1:20" to "En effet, ses qualités invisibles, oui sa puissance éternelle et sa Divinité, se voient clairement depuis que le monde a été créé, parce qu'elles se remarquent dans les choses qu'il a faites. Ils n'ont donc aucune excuse.",
        "psaume 83:18" to "Que tous sachent que toi, dont le nom est Jéhovah, tu es, toi seul, le Très-Haut sur toute la terre !",
        "1 jean 4:8" to "Celui qui n'aime pas n'a pas appris à connaître Dieu, parce que Dieu est amour.",
        "jean 17:3" to "Ceci signifie la vie éternelle : qu'ils apprennent à te connaître, toi, le seul vrai Dieu, et celui que tu as envoyé, Jésus Christ."
    )

    fun findLocalNwtVerse(reference: String): String? {
        val normalized = normalizeRef(reference)
        if (normalized.isBlank()) return null
        return offlineNwtVerses[normalized]
    }

    fun parseBibleReference(reference: String): ParsedBibleRef? {
        val cleaned = normalizeRef(reference)
            .replace("lire ", "")
            .replace(".", "")
            .trim()
        if (cleaned.isBlank()) return null

        val match = bibleRefRegex.find(cleaned) ?: return null
        val rawBook = match.groupValues[1].replace(Regex("\\s+"), " ").trim()
        val chapter = match.groupValues[2].toIntOrNull() ?: return null
        val verseStart = match.groupValues[3].toIntOrNull() ?: return null
        val verseEnd = match.groupValues[4].toIntOrNull() ?: verseStart

        val bookInfo = aliasToBook[rawBook] ?: aliasToBook[rawBook.replace(" ", "")] ?: return null
        return ParsedBibleRef(
            bookNumber = bookInfo.number,
            bookSlug = bookInfo.slug,
            chapter = chapter,
            verseStart = verseStart,
            verseEnd = verseEnd.coerceAtLeast(verseStart)
        )
    }

    fun isBibleReference(reference: String): Boolean = parseBibleReference(reference) != null

    /**
     * Direct URL to "La Bible. Traduction du monde nouveau (édition d'étude)" on https://www.jw.org/fr/
     * (or official jw.org/fr search for non-verse references).
     */
    fun buildJwStudyBibleUrl(reference: String): String {
        val clean = reference.trim()
        if (clean.isBlank()) return JW_STUDY_BIBLE_HOME
        val parsed = parseBibleReference(clean)
        return if (parsed != null) {
            val anchor = "%02d%03d%03d".format(parsed.bookNumber, parsed.chapter, parsed.verseStart)
            "https://www.jw.org/fr/bibliotheque/bible/bible-d-etude/livres/${parsed.bookSlug}/${parsed.chapter}/#v$anchor"
        } else {
            buildJwOrgWebSearchUrl(clean)
        }
    }

    /**
     * Direct URL to "La Bible. Traduction du monde nouveau (édition d'étude)" (nwtsty)
     * on https://wol.jw.org/fr/wol/h/r30/lp-f
     * (or official WOL search for non-verse references).
     */
    fun buildWolStudyBibleUrl(reference: String): String {
        val clean = reference.trim()
        if (clean.isBlank()) return WOL_FR_HOME
        val parsed = parseBibleReference(clean)
        return if (parsed != null) {
            val rangeAnchor = if (parsed.verseEnd > parsed.verseStart) {
                "${parsed.bookNumber}:${parsed.chapter}:${parsed.verseStart}-${parsed.bookNumber}:${parsed.chapter}:${parsed.verseEnd}"
            } else {
                "${parsed.bookNumber}:${parsed.chapter}:${parsed.verseStart}"
            }
            "https://wol.jw.org/fr/wol/b/r30/lp-f/nwtsty/${parsed.bookNumber}/${parsed.chapter}#v=$rangeAnchor"
        } else {
            "https://wol.jw.org/fr/wol/s/r30/lp-f?q=${Uri.encode(clean)}"
        }
    }

    /**
     * Search URL on https://wol.jw.org/fr/
     */
    fun buildJwOrgSearchUrl(reference: String): String {
        val clean = reference.trim()
        return if (clean.isBlank()) {
            WOL_FR_HOME
        } else {
            "https://wol.jw.org/fr/wol/s/r30/lp-f?q=${Uri.encode(clean)}"
        }
    }

    /**
     * Search URL on https://www.jw.org/fr/
     */
    fun buildJwOrgWebSearchUrl(reference: String): String {
        val clean = reference.trim()
        return if (clean.isBlank()) {
            JW_ORG_FR_HOME
        } else {
            "https://www.jw.org/fr/rechercher/?q=${Uri.encode(clean)}"
        }
    }

    /**
     * Strictly verifies that an in-app WebView URL belongs to official JW domains
     * (https://www.jw.org or https://wol.jw.org).
     */
    fun isAllowedOfficialUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host == "jw.org" || host == "www.jw.org" || host == "wol.jw.org" || host.endsWith(".jw.org")
    }

    fun openUrlExternally(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openOnJwOrg(context: Context, reference: String) {
        openUrlExternally(context, buildJwStudyBibleUrl(reference))
    }

    private fun normalizeRef(ref: String): String {
        return ref.trim()
            .lowercase()
            .replace("é", "e")
            .replace("è", "e")
            .replace("ê", "e")
            .replace("ë", "e")
            .replace("à", "a")
            .replace("â", "a")
            .replace("î", "i")
            .replace("ï", "i")
            .replace("ô", "o")
            .replace("û", "u")
            .replace("ç", "c")
            .replace(Regex("\\s+"), " ")
    }
}
