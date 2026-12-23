package com.example.data

import com.example.model.SpeechBranch
import com.example.model.SpeechTalk
import com.example.model.SubNode
import com.example.model.SubNodeType

object DemoTalkProvider {

    const val DEMO_TALK_ID = "demo-qui-est-votre-dieu"

    fun createDemoTalk(): SpeechTalk {
        return SpeechTalk(
            id = DEMO_TALK_ID,
            talkNumber = "N° 1",
            title = "Qui est votre Dieu ?",
            objective = "Aider l'auditoire à examiner ce qui occupe la première place dans sa vie et à bâtir une amitié personnelle avec Jéhovah, le seul vrai Dieu.",
            updatedAt = System.currentTimeMillis(),
            branches = listOf(
                SpeechBranch(
                    id = "branch-1",
                    title = "Ce que révèle notre choix de priorités",
                    durationMinutes = 4,
                    colorIndex = 0,
                    isCollapsed = false,
                    subNodes = listOf(
                        SubNode(
                            id = "sn-1-1",
                            type = SubNodeType.IDEA,
                            text = "Tout le monde place quelque chose au sommet de ses priorités (carrière, argent, divertissement ou Créateur)."
                        ),
                        SubNode(
                            id = "sn-1-2",
                            type = SubNodeType.VERSE_READ,
                            text = "Beaucoup de « dieux » existent, mais un seul Dieu véritable mérite notre attachement exclusif.",
                            reference = "1 Corinthiens 8:5, 6",
                            verseFullText = "Car bien qu'il y ait ceux qu'on appelle « dieux », soit au ciel, soit sur la terre — et c'est vrai qu'il y a beaucoup de « dieux » et beaucoup de « seigneurs » —, il y a en réalité pour nous un seul Dieu, le Père, de qui viennent toutes choses, et nous existons pour lui ; et il y a un seul Seigneur, Jésus Christ, par l'intermédiaire de qui viennent toutes choses, et nous existons par son intermédiaire."
                        ),
                        SubNode(
                            id = "sn-1-3",
                            type = SubNodeType.MEDIA,
                            text = "Montrer le contraste entre les idoles modernes et la sérénité d'une vie centrée sur l'essentiel.",
                            reference = "Image 1"
                        )
                    )
                ),
                SpeechBranch(
                    id = "branch-2",
                    title = "Les faux dieux de notre époque",
                    durationMinutes = 7,
                    colorIndex = 1,
                    isCollapsed = false,
                    subNodes = listOf(
                        SubNode(
                            id = "sn-2-1",
                            type = SubNodeType.IDEA,
                            text = "Le culte de la réussite matérielle promet la sécurité mais laisse souvent un vide intérieur."
                        ),
                        SubNode(
                            id = "sn-2-2",
                            type = SubNodeType.VERSE_REF,
                            text = "Vouloir être riche à tout prix expose à un piège et à de nombreux désirs nuisibles.",
                            reference = "1 Timothée 6:9, 10",
                            verseFullText = "Mais ceux qui sont bien décidés à être riches tombent dans la tentation, dans un piège, et dans de nombreux désirs insensés et nuisibles qui plongent les hommes dans la destruction et la ruine. Car l'amour de l'argent est une racine de toutes sortes de choses mauvaises, et en aspirant à cet amour, certains se sont égarés loin de la foi et se sont transpercés partout de beaucoup de douleurs."
                        ),
                        SubNode(
                            id = "sn-2-3",
                            type = SubNodeType.MEDIA,
                            text = "Exemple vécu : Un père qui a retrouvé du temps pour sa famille et sa spiritualité après avoir simplifié son rythme de travail.",
                            reference = "Illustration"
                        ),
                        SubNode(
                            id = "sn-2-4",
                            type = SubNodeType.VERSE_READ,
                            text = "Même sans texte gravé, notre conscience reflète des principes moraux inscrits par le Créateur.",
                            reference = "Romains 2:14, 15",
                            verseFullText = "En effet, quand des gens des nations qui n'ont pas la loi font naturellement ce que la loi demande, ces gens, bien que n'ayant pas la loi, sont une loi pour eux-mêmes. Ce sont ceux-là mêmes qui montrent que le contenu de la loi est écrit dans leur cœur, tandis que leur conscience témoigne avec eux et que, par leurs pensées, ils sont accusés ou même excusés."
                        )
                    )
                ),
                SpeechBranch(
                    id = "branch-3",
                    title = "Identifier le vrai Dieu par ses œuvres",
                    durationMinutes = 7,
                    colorIndex = 2,
                    isCollapsed = false,
                    subNodes = listOf(
                        SubNode(
                            id = "sn-3-1",
                            type = SubNodeType.IDEA,
                            text = "L'ordre et la précision du cosmos témoignent d'une intelligence bienveillante."
                        ),
                        SubNode(
                            id = "sn-3-2",
                            type = SubNodeType.VERSE_READ,
                            text = "Les qualités invisibles de Dieu se remarquent clairement dans les choses qu'il a faites.",
                            reference = "Romains 1:20",
                            verseFullText = "En effet, ses qualités invisibles, oui sa puissance éternelle et sa Divinité, se voient clairement depuis que le monde a été créé, parce qu'elles se remarquent dans les choses qu'il a faites. Ils n'ont donc aucune excuse."
                        ),
                        SubNode(
                            id = "sn-3-3",
                            type = SubNodeType.MEDIA,
                            text = "Observer l'ingéniosité de la photosynthèse ou l'immensité harmonieuse d'une galaxie.",
                            reference = "Image 2"
                        )
                    )
                ),
                SpeechBranch(
                    id = "branch-4",
                    title = "Le nom personnel et les qualités de Dieu",
                    durationMinutes = 7,
                    colorIndex = 3,
                    isCollapsed = false,
                    subNodes = listOf(
                        SubNode(
                            id = "sn-4-1",
                            type = SubNodeType.VERSE_READ,
                            text = "Dieu porte un nom propre qui le distingue de toute autre divinité.",
                            reference = "Psaume 83:18",
                            verseFullText = "Que tous sachent que toi, dont le nom est Jéhovah, tu es, toi seul, le Très-Haut sur toute la terre !"
                        ),
                        SubNode(
                            id = "sn-4-2",
                            type = SubNodeType.IDEA,
                            text = "Quatre qualités cardinales en équilibre parfait : Amour, Justice, Sagesse et Puissance."
                        ),
                        SubNode(
                            id = "sn-4-3",
                            type = SubNodeType.VERSE_REF,
                            text = "L'amour est son attribut dominant et le moteur de son action envers nous.",
                            reference = "1 Jean 4:8",
                            verseFullText = "Celui qui n'aime pas n'a pas appris à connaître Dieu, parce que Dieu est amour."
                        )
                    )
                ),
                SpeechBranch(
                    id = "branch-5",
                    title = "Comment lui donner la première place dès aujourd'hui",
                    durationMinutes = 5,
                    colorIndex = 4,
                    isCollapsed = false,
                    subNodes = listOf(
                        SubNode(
                            id = "sn-5-1",
                            type = SubNodeType.VERSE_READ,
                            text = "Apprendre à connaître le seul vrai Dieu mène à une vie éternelle et paisible.",
                            reference = "Jean 17:3",
                            verseFullText = "Ceci signifie la vie éternelle : qu'ils apprennent à te connaître, toi, le seul vrai Dieu, et celui que tu as envoyé, Jésus Christ."
                        ),
                        SubNode(
                            id = "sn-5-2",
                            type = SubNodeType.IDEA,
                            text = "Trois gestes concrets cette semaine : lecture quotidienne de la Bible, prière sincère, choix alignés sur ses principes."
                        ),
                        SubNode(
                            id = "sn-5-3",
                            type = SubNodeType.MEDIA,
                            text = "Conclusion inspirante : Faire de Jéhovah son conseiller quotidien transforme chaque décision.",
                            reference = "Appel final"
                        )
                    )
                )
            )
        )
    }
}
