package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SpeechDatabase
import com.example.data.SpeechRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var database: SpeechDatabase
    private lateinit var repository: SpeechRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SpeechDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SpeechRepository(database.speechDao())
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `read app_name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Fil d'Orateur", appName)
    }

    @Test
    fun `demo talk seeds with 30 minutes and roundtrips via JSON`() = runBlocking {
        repository.ensureDemoSeeded()
        val talks = repository.talks.first()
        assertEquals(1, talks.size)
        val demo = talks.first()
        assertEquals("Qui est votre Dieu ?", demo.title)
        assertEquals(30, demo.totalDurationMinutes)

        val json = repository.exportLibraryJson(talks)
        val parsed = repository.parseLibraryJson(json)
        assertEquals(1, parsed.size)
        assertEquals(demo.title, parsed.first().title)
        assertEquals(demo.branches.size, parsed.first().branches.size)
        assertTrue(parsed.first().branches.any { b -> b.subNodes.any { it.verseFullText.isNotBlank() } })

        val url = com.example.data.JwOrgVerseHelper.buildJwOrgSearchUrl("Psaume 83:18")
        assertTrue(url.startsWith("https://wol.jw.org/fr/"))

        val withImage = demo.copy(
            branches = demo.branches.mapIndexed { idx, branch ->
                if (idx == 0) {
                    branch.copy(
                        subNodes = branch.subNodes.mapIndexed { nIdx, node ->
                            if (nIdx == 2) node.copy(imagePath = "/data/local/test_img.jpg") else node
                        }
                    )
                } else branch
            }
        )
        repository.saveTalk(withImage)
        val reloaded = repository.talks.first().first()
        assertEquals("/data/local/test_img.jpg", reloaded.branches.first().subNodes[2].imagePath)

        val rescaledBranches = com.example.model.rescaleBranchesToTarget(demo.branches, 15)
        assertEquals(15, rescaledBranches.sumOf { it.durationMinutes })

        val customDurationTalk = demo.copy(targetDurationMinutes = 15, branches = rescaledBranches)
        repository.saveTalk(customDurationTalk)
        val reloadedCustom = repository.talks.first().first()
        assertEquals(15, reloadedCustom.targetDurationMinutes)
        assertEquals(15, reloadedCustom.totalDurationMinutes)
    }

    @Test
    fun `dark mode preference defaults to light mode and persists`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(
            com.example.ui.OrateurViewModel.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().clear().commit()
        assertEquals(false, prefs.getBoolean(com.example.ui.OrateurViewModel.KEY_DARK_MODE, false))
        prefs.edit().putBoolean(com.example.ui.OrateurViewModel.KEY_DARK_MODE, true).commit()
        assertEquals(true, prefs.getBoolean(com.example.ui.OrateurViewModel.KEY_DARK_MODE, false))
    }

    @Test
    fun `study bible urls resolve exclusively to jw org and wol jw org`() {
        val helper = com.example.data.JwOrgVerseHelper

        val jean = helper.parseBibleReference("Jean 17:3")
        assertEquals(43, jean?.bookNumber)
        assertEquals("jean", jean?.bookSlug)
        assertEquals(17, jean?.chapter)
        assertEquals(3, jean?.verseStart)
        assertEquals(3, jean?.verseEnd)

        val cor = helper.parseBibleReference("1 Corinthiens 8:5, 6")
        assertEquals(46, cor?.bookNumber)
        assertEquals("1-corinthiens", cor?.bookSlug)
        assertEquals(8, cor?.chapter)
        assertEquals(5, cor?.verseStart)
        assertEquals(6, cor?.verseEnd)

        assertEquals(
            "https://www.jw.org/fr/bibliotheque/bible/bible-d-etude/livres/jean/17/#v43017003",
            helper.buildJwStudyBibleUrl("Jean 17:3")
        )
        assertEquals(
            "https://wol.jw.org/fr/wol/b/r30/lp-f/nwtsty/43/17#v=43:17:3",
            helper.buildWolStudyBibleUrl("Jean 17:3")
        )
        assertEquals(
            "https://wol.jw.org/fr/wol/b/r30/lp-f/nwtsty/46/8#v=46:8:5-46:8:6",
            helper.buildWolStudyBibleUrl("1 Corinthiens 8:5, 6")
        )

        val pubJw = helper.buildJwStudyBibleUrl("w23.01 p. 12")
        val pubWol = helper.buildWolStudyBibleUrl("w23.01 p. 12")
        assertTrue(pubJw.startsWith("https://www.jw.org/fr/rechercher/?q="))
        assertTrue(pubWol.startsWith("https://wol.jw.org/fr/wol/s/r30/lp-f?q="))

        assertTrue(helper.isAllowedOfficialUrl("https://www.jw.org/fr/"))
        assertTrue(helper.isAllowedOfficialUrl("https://wol.jw.org/fr/wol/h/r30/lp-f"))
        org.junit.Assert.assertFalse(helper.isAllowedOfficialUrl("http://www.jw.org/fr/"))
        org.junit.Assert.assertFalse(helper.isAllowedOfficialUrl("https://example.com/fr/"))
    }

    @Test
    fun `placeholder ai illustration repository returns labeled sample file and rejects blank prompt`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo: com.example.ai.AiIllustrationRepository =
            com.example.ai.PlaceholderAiIllustrationRepository(context)
        assertTrue(repo.isPlaceholderMode)

        val err = repo.generateIllustration("   ", com.example.ai.IllustrationStyle.SOFT_WATERCOLOR)
        assertTrue(err is com.example.ai.AiIllustrationResult.Error)

        val ok = repo.generateIllustration(
            prompt = "Une boussole lumineuse sur un chemin",
            style = com.example.ai.IllustrationStyle.CLEAN_EDITORIAL,
            contextTitle = "Jean 17:3"
        )
        assertTrue(ok is com.example.ai.AiIllustrationResult.Success)
        val success = ok as com.example.ai.AiIllustrationResult.Success
        assertTrue(success.isPlaceholder)
        val file = java.io.File(success.imagePath)
        assertTrue(file.exists() && file.length() > 0L)
        assertTrue(file.delete())
    }
}

