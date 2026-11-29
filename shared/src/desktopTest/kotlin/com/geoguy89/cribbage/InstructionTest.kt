package com.geoguy89.cribbage

import com.geoguy89.cribbage.game.Card
import com.geoguy89.cribbage.game.Lessons
import com.geoguy89.cribbage.game.ScoreKind
import com.geoguy89.cribbage.game.Scoring
import com.geoguy89.cribbage.game.Step
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the lessons tell the player has to be true, and the quick count the AI uses must match the full one. */
class InstructionTest {

    @Test
    fun theQuickCountMatchesTheFullCountOnEveryKindOfHand() {
        val r = Random(121)
        repeat(60_000) { i ->
            val d = Card.shuffled(r)
            val crib = i % 3 == 0
            val starter = if (i % 17 == 0) null else d[4]
            assertEquals(Scoring.score(d.take(4), starter, crib).total, Scoring.total(d.take(4), starter, crib), "${d.take(4)} + $starter crib=$crib")
        }
        // The awkward ones: double and triple runs, double double runs, four of a kind, 29, crib flushes.
        for ((hand, starter, crib) in listOf(
            Triple("5H 5D 5S JC", "5C", false), Triple("3H 4S 5D 5C", "6H", false), Triple("6H 7S 7D 8C", "8H", false),
            Triple("4H 4S 4D 5C", "6H", false), Triple("2C 3C 9C KC", "5C", true), Triple("2C 3C 9C KC", "5H", true),
            Triple("2C 3C 9C KC", "5H", false), Triple("AH 2H 3H 4H", "5H", false), Triple("7H 7S 7D 7C", "AH", false),
        )) assertEquals(Scoring.score(Card.list(hand), Card.parse(starter), crib).total, Scoring.total(Card.list(hand), Card.parse(starter), crib), "$hand + $starter")
    }

    private fun step(lesson: String, title: String): Step = Lessons.byId(lesson).steps.first { it.title == title }

    @Test
    fun theFifteensLessonAsksOnlyAboutFifteens() {
        val count = step("fifteens", "Count it") as Step.Count
        assertEquals(Scoring.fifteens(count.hand + count.starter).size * 2, count.score.total, "the answer must be the fifteens alone")
        assertTrue(count.text.contains("fifteens"))
    }

    @Test
    fun everyNumberALessonStatesIsRight() {
        assertEquals(4, (step("fifteens", "Find the fifteens") as Step.Find).targets.size)        // "There are four."
        assertEquals(2, (step("runs", "Find the runs") as Step.Find).targets.size)                // "There are two."
        assertEquals(4, (step("pairs", "Find the pairs") as Step.Find).targets.size)              // three nines and two twos
        assertEquals(29, (step("show", "The best hand there is") as Step.Count).score.total)
        assertEquals(10, (step("flush", "Count it") as Step.Count).score.total)                   // flush 5, nobs 1, two fifteens
        val crib = step("flush", "A crib") as Step.Count
        assertTrue(crib.score.items.none { it.kind == ScoreKind.FLUSH }, "a four-card crib flush doesn't count")
        // Every pegging exercise has a card that scores, and it's the one the lesson asks for.
        val asks = mapOf("Try it" to ScoreKind.FIFTEEN, "Fifteen" to ScoreKind.FIFTEEN, "A pair" to ScoreKind.PAIR, "A run" to ScoreKind.RUN)
        for (lesson in Lessons.all) for (s in lesson.steps.filterIsInstance<Step.Peg>()) {
            val kind = asks.getValue(s.title)
            assertTrue(s.pointsFor(s.best).any { it.kind == kind }, "${lesson.id}/${s.title}: ${s.best} should make a ${kind.name.lowercase()}")
        }
    }

    @Test
    fun everyCountQuestionOffersTheRightAnswer() {
        for (lesson in Lessons.all) for (s in lesson.steps.filterIsInstance<Step.Count>()) for (seed in 0 until 20) {
            val choices = s.choices(seed)
            assertTrue(s.score.total in choices, "${lesson.id}/${s.title}")
            assertEquals(4, choices.distinct().size, "${lesson.id}/${s.title}: four different answers")
        }
    }
}
