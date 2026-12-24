// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.microreview

import org.ankiquest.microreview.PendingAnswer.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingAnswersTest {
    private val answers = PendingAnswers(MemoryStore())
    private val good = PendingAnswer(CardSync.CardKey(10, 1), deckId = 5, ease = 3, timeTakenMs = 4_000, answeredAt = 90_000)
    private val other = good.copy(card = CardSync.CardKey(10, 0))

    @Test
    fun secondAnswerForTheSameCardIsIgnored() {
        assertTrue(answers.add(good))
        assertFalse(answers.add(good.copy(ease = 1, answeredAt = 90_300)))
        assertEquals(listOf(good), answers.all())
    }

    @Test
    fun answerStoredWithoutItsAppCountsForTheCardOfAnyApp() {
        val inA = good.copy(card = good.card.copy(origin = "app.a/k"))
        assertTrue(answers.add(good))
        assertFalse(answers.add(inA))
        assertTrue(answers.add(inA.copy(card = inA.card.copy(ord = 0))))
    }

    @Test
    fun sameCardIdentifiersOfTwoAppsEachHaveTheirAnswer() {
        val inA = good.copy(card = good.card.copy(origin = "app.a/k"))
        assertTrue(answers.add(inA))
        assertFalse(answers.add(inA))
        assertTrue(answers.add(good.copy(card = good.card.copy(origin = "app.b/k"))))
    }

    @Test
    fun answersOfSeveralCardsAreKeptInOrder() {
        answers.add(good)
        answers.add(other)
        answers.setState(good.card, State.SENDING)
        assertEquals(listOf(good.copy(state = State.SENDING), other), answers.all())
        answers.remove(setOf(good.card))
        assertEquals(listOf(other), answers.all())
    }

    @Test
    fun storedTextGivesTheSameAnswersBack() {
        val stored = listOf(good, other.copy(state = State.SENDING), good.copy(deckId = -1, state = State.SETTLED))
        assertEquals(stored, PendingAnswers.decode(PendingAnswers.encode(stored)))
        assertEquals(emptyList<PendingAnswer>(), PendingAnswers.decode(PendingAnswers.encode(emptyList())))
    }

    @Test
    fun appIdentityWithTheSeparatorIsKeptWhole() {
        val stored = listOf(good.copy(card = CardSync.CardKey(10, 1, "com.ichi2.anki:3f:a0")))
        assertEquals(stored, PendingAnswers.decode(PendingAnswers.encode(stored)))
    }
}

/** What is on disk: it outlives [AnswerRecorder] and [PendingAnswers], like after a process death. */
class MemoryStore : PendingAnswerStore {
    private var text = ""

    override fun load() = PendingAnswers.decode(text)

    override fun save(answers: List<PendingAnswer>) {
        text = PendingAnswers.encode(answers)
    }
}
