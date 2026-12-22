package com.example

import com.example.model.SubNodeType
import com.example.parser.OutlineParser
import org.junit.Assert.assertEquals
import org.junit.Test

class OutlineParserTest {

    @Test
    fun `parses talk number, branches with durations, and typed subnodes`() {
        val raw = """
            No 15 Qui est votre Dieu ?
            Objectif : Aider l'auditoire à connaître le vrai Dieu.
            1. Introduction (4 min)
            - De nombreux dieux sont adorés aujourd'hui (1 Corinthiens 8:5)
            - Mais notre conscience témoigne d'une loi morale [lire Romains 2:14, 15]
            - Illustration visuelle d'ouverture [Image 1]
            2. Développement central (10 mn)
            - Une pensée clé claire et directe
            3. Conclusion (16 min)
            - Dernier encouragement [lire Jean 17:3]
        """.trimIndent()

        val talk = OutlineParser.parse(raw)

        assertEquals("N° 15", talk.talkNumber)
        assertEquals("Qui est votre Dieu ?", talk.title)
        assertEquals("Aider l'auditoire à connaître le vrai Dieu.", talk.objective)
        assertEquals(3, talk.branches.size)
        assertEquals(30, talk.totalDurationMinutes)

        val firstBranch = talk.branches[0]
        assertEquals("Introduction", firstBranch.title)
        assertEquals(4, firstBranch.durationMinutes)
        assertEquals(3, firstBranch.subNodes.size)

        assertEquals(SubNodeType.VERSE_REF, firstBranch.subNodes[0].type)
        assertEquals("1 Corinthiens 8:5", firstBranch.subNodes[0].reference)

        assertEquals(SubNodeType.VERSE_READ, firstBranch.subNodes[1].type)
        assertEquals("Romains 2:14, 15", firstBranch.subNodes[1].reference)
        org.junit.Assert.assertTrue(firstBranch.subNodes[1].verseFullText.contains("conscience témoigne"))

        assertEquals(SubNodeType.MEDIA, firstBranch.subNodes[2].type)
        assertEquals("Image 1", firstBranch.subNodes[2].reference)

        val secondBranch = talk.branches[1]
        assertEquals(10, secondBranch.durationMinutes)
        assertEquals(SubNodeType.IDEA, secondBranch.subNodes[0].type)

        val thirdBranch = talk.branches[2]
        org.junit.Assert.assertTrue(thirdBranch.subNodes[0].verseFullText.contains("seul vrai Dieu"))
    }
}
