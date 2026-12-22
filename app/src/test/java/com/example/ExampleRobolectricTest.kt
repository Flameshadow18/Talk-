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
        assertEquals("OrateurMind", appName)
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
}
