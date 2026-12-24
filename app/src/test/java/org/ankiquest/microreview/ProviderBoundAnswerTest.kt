// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.microreview

import org.ankiquest.microreview.PendingAnswer.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderBoundAnswerTest {
    private val sourceA = "test.a/a-key"
    private val sourceB = "test.b/b-key"
    private val keyA = CardSync.CardKey(10, 0, sourceA)
    private val keyB = CardSync.CardKey(10, 0, sourceB)

    private val original = PendingAnswer(keyA, deckId = 5, ease = 3, timeTakenMs = 4000, answeredAt = 90000)
    private val store = MemoryStore()
    private val reviews = FakeReviews()
    private fun answers() = PendingAnswers(store)
    private fun record() = AnswerRecorder(answers(), reviews).record()

    @Test
    fun originsSurvivePersistenceAndCollidingCardsStayDistinct() {
        val other = original.copy(card = keyB)
        assertTrue(answers().add(original))
        assertTrue(answers().add(other))

        answers().setState(keyA, State.SENDING)

        assertEquals(listOf(original.copy(state = State.SENDING), other), answers().all())
    }

    @Test
    fun waitingFromAnotherAppNeverQueriesOrWrites() {
        answers().add(original)
        reviews.origin = sourceB

        record()

        assertEquals(0, reviews.dueChecks)
        assertEquals(emptyList<CardSync.CardKey>(), reviews.writes)
        assertEquals(listOf(original), answers().all())

        reviews.origin = sourceA
        record()
        assertEquals(listOf(keyA), reviews.writes)
        assertEquals(State.SETTLED, answers().all().single().state)
    }

    @Test
    fun sendingFromAnotherAppCannotSettle() {
        val sending = original.copy(state = State.SENDING)
        answers().add(sending)
        reviews.origin = sourceB
        reviews.due = false

        record()

        assertEquals(0, reviews.dueChecks)
        assertEquals(emptyList<CardSync.CardKey>(), reviews.writes)
        assertEquals(listOf(sending), answers().all())
    }

    @Test
    fun switchingDuringDueCheckCannotDispatch() {
        answers().add(original)
        reviews.origin = sourceA
        reviews.afterDue = { reviews.origin = sourceB }

        record()

        assertEquals(1, reviews.dueChecks)
        assertEquals(emptyList<CardSync.CardKey>(), reviews.writes)
        assertEquals(listOf(original), answers().all())
    }

    @Test
    fun switchingDuringDueCheckCannotSettleAnUnknownOutcome() {
        val sending = original.copy(state = State.SENDING)
        answers().add(sending)
        reviews.origin = sourceA
        reviews.afterDue = { reviews.origin = sourceB }

        record()

        assertEquals(1, reviews.dueChecks)
        assertEquals(emptyList<CardSync.CardKey>(), reviews.writes)
        assertEquals(listOf(sending), answers().all())
    }

    @Test
    fun switchAtSendBoundaryKeepsTheAnswer() {
        answers().add(original)
        reviews.origin = sourceA
        reviews.beforeSend = { reviews.origin = sourceB }

        record()

        assertEquals(1, reviews.dueChecks)
        assertEquals(emptyList<CardSync.CardKey>(), reviews.writes)
        assertEquals(listOf(original), answers().all())
    }

    @Test
    fun answerForAnotherAppIsKeptWithoutTryingAgain() {
        answers().add(original)
        val recorder = AnswerRecorder(answers(), reviews)

        reviews.origin = sourceB
        recorder.record()
        assertEquals(false, recorder.hasMoreToDo())
        assertEquals(listOf(original), answers().all())

        // Its app is in use, or no app can be read now: trying again can help.
        reviews.origin = sourceA
        assertTrue(recorder.hasMoreToDo())
        reviews.origin = null
        assertTrue(recorder.hasMoreToDo())
    }

    @Test
    fun recordedAnswerOfAnotherAppStillNeedsTheNextCard() {
        answers().add(original.copy(state = State.SETTLED))
        reviews.origin = sourceB

        assertTrue(AnswerRecorder(answers(), reviews).hasMoreToDo())
    }

    private class FakeReviews : AnswerRecorder.Reviews {
        var origin: String? = null
        var dueChecks = 0
        var due = true
        var afterDue: () -> Unit = {}
        var beforeSend: () -> Unit = {}
        val writes = mutableListOf<CardSync.CardKey>()

        override fun currentOrigin() = origin
        override fun isDue(answer: PendingAnswer): Boolean {
            dueChecks++
            afterDue()
            return due
        }
        override fun send(answer: PendingAnswer, beforeSending: () -> Unit): AnswerOutcome {
            beforeSend()
            beforeSending()
            writes.add(answer.card)
            return AnswerOutcome.RECORDED
        }
    }
}

