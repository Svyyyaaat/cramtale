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

/** Agency and momentum: the player's character is the player's (nothing invented for them); idle scenes get a push. */
class MomentumTest {
    private val setup = """{"title":"Fog","world":"A ferry town in fog.","player":"Serafu, a student from far away who can rewind objects ten seconds.",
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
    fun `nothing is decided for the player, and what they claim becomes true`() {
        val (e, f) = engine("""{"ops":[{"op":"player_fact","a":"Serafu grew up on a fishing boat and can handle one","b":"","list":[],"n":0}]}""")
        assertEquals(null, e.state.goal(), "no want is written for them")
        assertEquals(0, e.state.threads().size, "no invented leads")
        val system = f.sent("setup").last().let { r -> r.system.joinToString { it.text } + r.messages.joinToString { it.text } }
        assertTrue("invent none of it" in system)
        e.playerTurn("「船なら子どもの頃から乗ってた。貸して」", DuePool()); e.commit()
        assertTrue("fishing boat" in java.io.File(e.dir, "state/player.md").readText())
        e.playerTurn(null, DuePool())
        assertTrue("fishing boat" in f.sent("writer").last().messages.last().text, "the claim is a fact from now on")
        assertTrue("true when it's plausible" in f.sent("writer").last().system.first().text)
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
        val (e, _) = engine("""{"ops":[{"op":"thread","a":"Suzu offered a deal: her help for his power","b":"","list":[],"n":0}]}""")
        e.playerTurn("「行きます」", DuePool()); e.commit()
        assertEquals(0, e.state.scene().quietTurns)
        assertTrue("Suzu offered a deal: her help for his power" in e.state.threads().filter { it.open }.map { it.text })
        e.state.apply(listOf(com.cramtale.core.story.StateOp.CloseThread("T1")))
        assertFalse(e.state.threads().any { it.open }, "T1 closed")
    }

    @Test
    fun `things keep their names, move with the page, and go when they're gone`() {
        val (e, f) = engine("""{"ops":[{"op":"thing","a":"鈴","b":"on Koharu's belt, cracked","list":[],"n":0}]}""")
        e.playerTurn("「その鈴は？」", DuePool()); e.commit()
        assertEquals("on Koharu's belt, cracked", e.state.things()["鈴"])
        e.playerTurn(null, DuePool())
        assertTrue("鈴: on Koharu's belt" in f.sent("writer").last().messages.last().text, "the narrator sees the ledger")
        e.state.apply(listOf(com.cramtale.core.story.StateOp.Thing("鈴", "gone")))
        assertTrue(e.state.things().isEmpty())
    }
}
