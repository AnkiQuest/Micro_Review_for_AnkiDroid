// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.microreview

import org.ankiquest.microreview.PendingAnswer.State

/** What AnkiDroid said about an answer sent to it. */
enum class AnswerOutcome {
    RECORDED,

    /** Certainly not recorded: it can be sent again. */
    NOT_RECORDED,

    /** AnkiDroid died while it was answering: it may be recorded. */
    UNKNOWN,
    ;

    companion object {
        /** The outcome of a ContentProvider update that returned [rows]: 0 for a card not found, negative if the provider died. */
        fun of(rows: Int): AnswerOutcome = when {
            rows > 0 -> RECORDED
            rows == 0 -> NOT_RECORDED
            else -> UNKNOWN
        }
    }
}

/**
 * Sends the [PendingAnswers] to AnkiDroid: until it has each one, but never twice.
 *
 * AnkiDroid has no way to ask whether it recorded an answer, so exactly once isn't possible when the app dies between
 * the update and its outcome. The due check settles it if the card isn't due any more: the answer was recorded (or
 * isn't wanted). If the card is still due, a learning step may have brought it back, or the update never left. The
 * answer is then given up rather than sent again: a second review would wrongly change the card's schedule, while a
 * lost answer only leaves the card due, so it is shown again.
 */
class AnswerRecorder(private val answers: PendingAnswers, private val reviews: Reviews) {

    /** AnkiDroid, as far as answering goes. */
    interface Reviews {
        /** The verified origin of the currently chosen app, not an arbitrary provider authority. Null if there is none. */
        fun currentOrigin(): String?

        /** Whether the card is still due, or null if AnkiDroid can't tell now. */
        fun isDue(answer: PendingAnswer): Boolean?

        /** Sends [answer]. Calls [beforeSending] right before the update leaves; an exception means that nothing was recorded. */
        fun send(answer: PendingAnswer, beforeSending: () -> Unit): AnswerOutcome
    }

    /** Goes through every answer once. Those AnkiDroid couldn't take stay, for the next call. */
    fun record() {
        answers.all().filter { it.state != State.SETTLED }.forEach { answers.setState(it.card, stateAfter(it)) }
    }

    /**
     * Whether trying again soon can help. Not for the answers given in another app than the one in use: they are kept,
     * and sent by the first [record] once that app is in use again.
     */
    fun hasMoreToDo(): Boolean {
        val inUse = reviews.currentOrigin()
        return answers.all().any {
            it.state == State.SETTLED || it.card.origin == null || inUse == null || it.card.origin == inUse
        }
    }

    /** Sends [answer] if it may be. Returns its new state. */
    private fun stateAfter(answer: PendingAnswer): State {
        if (!matchesOrigin(answer)) {
            return answer.state
        }
        val due = reviews.isDue(answer) ?: return answer.state
        if (!matchesOrigin(answer)) {
            return answer.state
        }
        // Reviewed, buried or deleted in AnkiDroid since it was shown: answering it would record a second review.
        if (!due || answer.state == State.SENDING) {
            return State.SETTLED
        }

        val outcome = try {
            reviews.send(answer) {
                check(matchesOrigin(answer)) { "Flashcard app changed before send" }
                answers.setState(answer.card, State.SENDING)
            }
        } catch (e: Exception) {
            AnswerOutcome.NOT_RECORDED
        }
        return when (outcome) {
            AnswerOutcome.RECORDED -> State.SETTLED
            AnswerOutcome.NOT_RECORDED -> State.WAITING
            AnswerOutcome.UNKNOWN -> State.SENDING
        }
    }

    /** Legacy records retain their historical selected-app behavior. */
    private fun matchesOrigin(answer: PendingAnswer): Boolean =
        answer.card.origin?.let { it == reviews.currentOrigin() } ?: true
}
