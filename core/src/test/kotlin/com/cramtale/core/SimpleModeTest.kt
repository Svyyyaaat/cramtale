package com.cramtale.core

import com.cramtale.core.llm.CostLog
import com.cramtale.core.llm.FakeLlm
import com.cramtale.core.story.DuePool
import com.cramtale.core.story.StoryEngine
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Simple mode: one narrator call a turn (plus the mistakes check and the scribe), nothing else. */
class SimpleModeTest {
    private val setup = """{"title":"Fog","world":"A ferry town in fog.","player":"A student who can rewind objects ten seconds.",
        "history":[],"player_public":"A stranger.",
        "characters":[{"name":"小春","file":"## Goals\nKeep the ferry.\n## Knows\nThe stranger."},{"name":"鈴","file":"## Goals\nRead the fog.\n## Knows\nThe fog moves."}],
        "extras":[],"secrets":[],"clocks":[],"complications":["A boat comes loose"],"ambience":[],
        "opening":{"place":"the shed","present":["小春"],"situation":"Koharu needs a decision now."}}"""

    private fun engine(passage: String): Pair<StoryEngine, FakeLlm> {
        val f = FakeLlm(mapOf("setup" to setup, "knows_check" to """{"knows":"x"}""",
            "mistakes" to """{"errors":[],"correct_keys":[]}""", "scribe" to """{"ops":[]}""", "voice" to """{"violations":[]}""",
            "writer" to """{"passage":"$passage","used":[],"grammar":[]}"""))
        val e = StoryEngine(Files.createTempDirectory("simple").toFile(), f, CostLog(null), "s", settings = StoryEngine.Settings(simple = true))
        e.setup("")
        if (e.needsNewSession()) e.startSession(DuePool())
        return e to f
    }

    @Test
    fun `a turn is one narrator call with the short prompt and the opening`() {
        val (e, f) = engine("小春は戸を見た。")
        e.playerTurn(null, DuePool()); e.commit()
        e.playerTurn("「舟を貸して」", DuePool()); e.commit()
        listOf("director", "adjudicator", "intent", "judge", "leak", "rewrite").forEach { assertEquals(0, f.sent(it).size, "$it isn't called") }
        assertEquals(2, f.sent("writer").size)
        assertEquals(2, f.sent("voice").size, "the one cheap check: speaking for the player")
        val first = f.sent("writer").first().let { r -> r.system.joinToString { it.text } + r.messages.joinToString { it.text } }
        assertTrue("Your aim is a story they can't put down" in first)
        assertTrue("The story opens here: Koharu needs a decision now." in first)
        assertTrue(!e.needsNewSession(), "no beats needed for a session")
    }

    @Test
    fun `a passage that opens by repeating the player's line loses that line`() {
        val (e, _) = engine("「舟を貸して」\\n小春は首をふった。")
        e.playerTurn(null, DuePool()); e.commit()
        val t = e.playerTurn("「舟を貸して」", DuePool())
        assertEquals("小春は首をふった。", t.draft.passage)
    }
}
