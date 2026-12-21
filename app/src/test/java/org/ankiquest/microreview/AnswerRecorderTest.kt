// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.microreview

import org.ankiquest.microreview.PendingAnswer.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AnswerRecorderTest {
    private val store = MemoryStore()
    private val ankiDroid = FakeReviews()
    private val good = PendingAnswer(CardSync.CardKey(10, 0), deckId = 5, ease = 3, timeTakenMs = 4_000, answeredAt = 90_000)
    private val other = good.copy(card = CardSync.CardKey(11, 0))

    @Test
    fun legacyWaitingAnswerNeverReplaysAgainstAnUnidentifiedProvider() {
        // Old format carries no provider identity. The selected app may now be a different collection
        // with the same note, ordinal and deck IDs.
        val legacy = PendingAnswers.decode("10:0:5:3:4000:90000:WAITING").single()
        tap(legacy)
        ankiDroid.due = { true }

        record()

        assertEquals(emptyList<CardSync.CardKey>(), ankiDroid.recorded)
        assertEquals(listOf(legacy), answers().all())
        assertEquals(0, ankiDroid.dueChecks)
    }

    @Test
    fun legacySendingAnswerNeverSettlesAgainstAnUnidentifiedProvider() {
        // The current provider's due list cannot establish the outcome of an older, unbound write.
        val legacy = PendingAnswers.decode("10:0:5:3:4000:90000:SENDING").single()
        tap(legacy)
        ankiDroid.due = { false }

        record()

        assertEquals(listOf(legacy), answers().all())
        assertEquals(emptyList<CardSync.CardKey>(), ankiDroid.recorded)
        assertEquals(0, ankiDroid.dueChecks)
    }

    @Test
    fun answerIsRecordedOnceAndSettled() {
        tap(good)
        record()
        record()
        assertEquals(listOf(good.card), ankiDroid.recorded)
        assertEquals(State.SETTLED, stateOf(good))
    }

    @Test
    fun answerOfACardNoLongerDueIsDropped() {
        tap(good)
        ankiDroid.due = { false }
        record()
        assertEquals(emptyList<CardSync.CardKey>(), ankiDroid.recorded)
        assertEquals(State.SETTLED, stateOf(good))
    }

    @Test
    fun processDeathDuringTheDueCheckKeepsTheAnswer() {
        tap(good)
        ankiDroid.due = { throw ProcessDeath() }
        assertThrows(ProcessDeath::class.java) { record() }

        ankiDroid.due = { true }
        record()
        assertEquals(listOf(good.card), ankiDroid.recorded)
    }

    @Test
    fun processDeathAfterTheUpdateDoesNotRecordTheAnswerTwice() {
        // Still due after the review (a learning step), so the due check can't tell that it was recorded.
        for (dueAfterwards in listOf(true, false)) {
            answers().remove(setOf(good.card))
            ankiDroid.recorded.clear()
            tap(good)
            ankiDroid.due = { true }
            ankiDroid.afterUpdate = { throw ProcessDeath() }
            assertThrows(ProcessDeath::class.java) { record() }

            ankiDroid.due = { dueAfterwards }
            ankiDroid.afterUpdate = { AnswerOutcome.RECORDED }
            record()
            assertEquals("still due: $dueAfterwards", listOf(good.card), ankiDroid.recorded)
            assertEquals(State.SETTLED, stateOf(good))
        }
    }

    @Test
    fun unreachableAnkiDroidKeepsTheAnswerUntilItAnswers() {
        tap(good)
        // Permission revoked, app being updated: it can't tell whether the card is due.
        ankiDroid.due = { null }
        record()
        assertEquals(State.WAITING, stateOf(good))
        assertEquals(emptyList<CardSync.CardKey>(), ankiDroid.recorded)

        ankiDroid.due = { true }
        record()
        assertEquals(listOf(good.card), ankiDroid.recorded)
        assertEquals(State.SETTLED, stateOf(good))
    }

    @Test
    fun refusedAnswerIsSentAgain() {
        tap(good)
        ankiDroid.refuses = { true }
        record()
        assertEquals(State.WAITING, stateOf(good))

        ankiDroid.refuses = { false }
        record()
        assertEquals(listOf(good.card), ankiDroid.recorded)
    }

    @Test
    fun errorBeforeSendingKeepsTheAnswer() {
        tap(good)
        ankiDroid.beforeUpdate = { throw IllegalStateException("Collection not open") }
        record()
        assertEquals(State.WAITING, stateOf(good))

        ankiDroid.beforeUpdate = {}
        record()
        assertEquals(listOf(good.card), ankiDroid.recorded)
    }

    @Test
    fun answerWithoutAnOutcomeIsNotSentAgain() {
        tap(good)
        ankiDroid.afterUpdate = { AnswerOutcome.UNKNOWN }
        record()
        assertEquals(State.SENDING, stateOf(good))

        // AnkiDroid is back, but not ready.
        ankiDroid.due = { null }
        record()
        assertEquals(State.SENDING, stateOf(good))

        ankiDroid.due = { true }
        record()
        assertEquals(listOf(good.card), ankiDroid.recorded)
        assertEquals(State.SETTLED, stateOf(good))
    }

    @Test
    fun refusedAnswerDoesNotHoldBackTheNextOne() {
        tap(good)
        tap(other)
        ankiDroid.refuses = { it.card == good.card }
        record()
        assertEquals(State.WAITING, stateOf(good))
        assertEquals(State.SETTLED, stateOf(other))
        assertEquals(listOf(other.card), ankiDroid.recorded)
    }

    @Test
    fun updatedRowsTellTheOutcome() {
        assertEquals(AnswerOutcome.RECORDED, AnswerOutcome.of(1))
        // The card wasn't found, or the answer failed.
        assertEquals(AnswerOutcome.NOT_RECORDED, AnswerOutcome.of(0))
        // ContentResolver.update() returns -1 when the provider's process dies.
        assertEquals(AnswerOutcome.UNKNOWN, AnswerOutcome.of(-1))
    }

    private fun answers() = PendingAnswers(store)

    private fun tap(answer: PendingAnswer) = answers().add(answer)

    /** A new recorder each time: only [store] outlives a process. */
    private fun record() = AnswerRecorder(answers(), ankiDroid).record()

    private fun stateOf(answer: PendingAnswer) = answers().all().firstOrNull { it.card == answer.card }?.state

    /** Not an exception: nothing in the app catches it. */
    private class ProcessDeath : Error()

    private class FakeReviews : AnswerRecorder.Reviews {
        val recorded = mutableListOf<CardSync.CardKey>()
        var dueChecks = 0
        var due: (PendingAnswer) -> Boolean? = { true }
        var refuses: (PendingAnswer) -> Boolean = { false }
        var beforeUpdate: () -> Unit = {}
        var afterUpdate: () -> AnswerOutcome = { AnswerOutcome.RECORDED }

        override fun isDue(answer: PendingAnswer): Boolean? {
            dueChecks++
            return due(answer)
        }

        override fun send(answer: PendingAnswer, beforeSending: () -> Unit): AnswerOutcome {
            beforeUpdate()
            beforeSending()
            if (refuses(answer)) {
                return AnswerOutcome.NOT_RECORDED
            }
            recorded.add(answer.card)
            return afterUpdate()
        }
    }
}
