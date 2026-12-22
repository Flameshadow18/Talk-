package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Helper for official Jehovah's Witnesses (jw.org / wol.jw.org) French Bible
 * ("Les Saintes Écritures. Traduction du monde nouveau", nwt).
 */
object JwOrgVerseHelper {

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

    fun buildJwOrgSearchUrl(reference: String): String {
        val clean = reference.trim()
        return if (clean.isBlank()) {
            "https://www.jw.org/fr/bibliotheque/bible/nwt/livres/"
        } else {
            "https://wol.jw.org/fr/wol/s/r30/lp-f?q=${Uri.encode(clean)}"
        }
    }

    fun openOnJwOrg(context: Context, reference: String) {
        val url = buildJwOrgSearchUrl(reference)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun normalizeRef(ref: String): String {
        return ref.trim()
            .lowercase()
            .replace("é", "e")
            .replace("è", "e")
            .replace("ê", "e")
            .replace("à", "a")
            .replace("ô", "o")
            .replace(Regex("\\s+"), " ")
    }
}
