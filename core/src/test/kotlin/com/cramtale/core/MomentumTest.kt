package com.cramtale.core

import com.cramtale.core.llm.CostLog
import com.cramtale.core.llm.FakeLlm
import com.cramtale.core.story.DuePool
import com.cramtale.core.story.StoryEngine
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Agency and momentum: the player's character wants something the story is built around; idle scenes get a push. */
class MomentumTest {
    private val setup = """{"title":"Fog","world":"A ferry town in fog.","player":"Serafu, a student from far away who can rewind objects ten seconds.",
        "player_hidden":"","player_goal":"Find out why the fog follows him","leads":["The shrine maiden Suzu has asked to see him","Old Gonzo the ferryman crossed the fog last night"],
        "history":[],"player_public":"A stranger in a hoodie.",
        "characters":[{"name":"小春","file":"## Goals\nKeep the ferry.\n## Knows\nThe stranger."},{"name":"鈴","file":"## Goals\nRead the fog.\n## Knows\nThe fog moves."}],
        "extras":[],"secrets":[],"clocks":[{"name":"霧","size":4,"when_full":"the fog swallows the lower town"}],
        "complications":["A boat comes loose"],"ambience":[],"opening":{"place":"the shed","present":["小春"],"situation":"Koharu needs a decision now."}}"""

    private fun engine(scribe: String = """{"ops":[]}"""): Pair<StoryEngine, FakeLlm> {
        val f = FakeLlm(mapOf("setup" to setup, "knows_check" to """{"knows":"x"}""",
            "director" to """{"beats":[{"goal":"g","place":"the shed","characters":["小春"],"pressure":"p"}],"opening":""}""",
            "adjudicator" to """{"roll":false,"action":"","difficulty":0,"stakes":"","observable":"x"}""",
            "mistakes" to """{"errors":[],"correct_keys":[]}""", "intent" to """{"notices":"x","wants":"y","does":"z"}""",
            "judge" to """{"violations":[]}""", "leak" to """{"guesses":[]}""", "scribe" to scribe,
            "writer" to """{"passage":"小春は戸を見た。","used":[],"grammar":[]}"""))
        val e = StoryEngine(Files.createTempDirectory("mom").toFile(), f, CostLog(null), "s")
        e.setup(""); e.startSession(DuePool())
        return e to f
    }

    @Test
    fun `setup gives the character a want and ways in, and the writer builds on them`() {
        val (e, f) = engine()
        assertEquals("Find out why the fog follows him", e.state.goal())
        assertEquals(2, e.state.threads().count { it.open })
        e.playerTurn(null, DuePool())
        val packet = f.sent("writer").last().messages.last().text
        assertTrue("Find out why the fog follows him" in packet && "Gonzo" in packet)
        assertTrue("nobody decides for them" in f.sent("writer").last().system.first().text, "the protagonist rules are in the writer's prompt")
    }

    @Test
    fun `two idle turns and the game master moves, and a clock advances`() {
        val (e, f) = engine()
        repeat(2) { e.playerTurn("「はい」", DuePool()); e.commit() }
        assertEquals(2, e.state.scene().quietTurns)
        val t = e.playerTurn("「はい」", DuePool())
        assertTrue(t.push.startsWith("The scene has idled"), t.push)
        assertTrue(StoryEngine.GM_MOVES.any { it in t.push })
        assertEquals(1, e.state.clocks().single().filled, "the world didn't wait")
        assertTrue(t.push in f.sent("writer").last().messages.last().text)
        e.commit()
        assertEquals(0, e.state.scene().quietTurns, "the push counts as something happening")
    }

    @Test
    fun `something happening resets the count, and threads open and close`() {
        val (e, _) = engine("""{"ops":[{"op":"thread","a":"Suzu offered a deal: her help for his power","b":"","list":[],"n":0},
            {"op":"close_thread","a":"T1","b":"","list":[],"n":0}]}""")
        e.playerTurn("「行きます」", DuePool()); e.commit()
        assertEquals(0, e.state.scene().quietTurns)
        val open = e.state.threads().filter { it.open }.map { it.text }
        assertTrue("Suzu offered a deal: her help for his power" in open)
        assertFalse(open.any { "Suzu has asked" in it }, "T1 closed")
    }
}
