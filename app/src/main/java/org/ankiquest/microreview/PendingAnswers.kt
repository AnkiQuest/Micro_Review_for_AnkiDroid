// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.microreview

import android.content.Context

/**
 * An answer the user gave, kept until AnkiDroid has it and the next card is shown. [timeTakenMs] was measured at the
 * tap, [answeredAt].
 */
data class PendingAnswer(
    val card: CardSync.CardKey,
    val deckId: Long,
    val ease: Int,
    val timeTakenMs: Long,
    val answeredAt: Long,
    val state: State = State.WAITING,
) {
    /**
     * ```
     * WAITING ──about to send──> SENDING ──outcome known──> SETTLED ──next card shown──> removed
     *    │ ^                        │                          ^
     *    │ └──────not recorded──────┘                          │
     *    └────────────────card no longer due───────────────────┘
     * ```
     */
    enum class State {
        /** AnkiDroid doesn't have it: send it, as often as it takes. */
        WAITING,

        /**
         * The update was about to be sent, or was sent without an outcome (the app died meanwhile). AnkiDroid may have
         * it, so it is never sent again.
         */
        SENDING,

        /** Nothing left to send: the next card has to be shown. */
        SETTLED,
    }
}

/** Where the answers are kept. [save] returns once they are on disk, or throws. */
interface PendingAnswerStore {
    fun load(): List<PendingAnswer>
    fun save(answers: List<PendingAnswer>)
}

/** The answers not finished yet, oldest first, at most one per card. Safe to use from several threads. */
class PendingAnswers(private val store: PendingAnswerStore) {

    fun all(): List<PendingAnswer> = synchronized(lock) { store.load() }

    /** Whether [card] has an answer; one stored without its app counts for the card of any app. */
    fun contains(card: CardSync.CardKey): Boolean = all().any { it.card.covers(card) }

    /** Adds [answer]. Returns whether it was added: not if its card has an answer already (a double tap). */
    fun add(answer: PendingAnswer): Boolean = synchronized(lock) {
        if (contains(answer.card)) {
            return false
        }
        store.save(store.load() + answer)
        true
    }

    fun setState(card: CardSync.CardKey, state: PendingAnswer.State) = synchronized(lock) {
        store.save(store.load().map { if (it.card == card) it.copy(state = state) else it })
    }

    fun remove(cards: Set<CardSync.CardKey>) = synchronized(lock) {
        store.save(store.load().filterNot { it.card in cards })
    }

    companion object {
        private const val PREFS = "com.ankidroid.companion.pending_answers"
        private const val KEY_ANSWERS = "answers"

        /** The app's answers. */
        fun of(context: Context): PendingAnswers = PendingAnswers(PreferencesStore(context))

        /** Shared: every instance reads and writes the same stored answers. */
        private val lock = Any()

        private const val SEPARATOR = ":"

        /** The origin comes last and may contain [SEPARATOR]. */
        private const val MAX_FIELDS = 8

        fun encode(answers: List<PendingAnswer>): String = answers.joinToString("\n") {
            val fields = listOf(it.card.noteId, it.card.ord, it.deckId, it.ease, it.timeTakenMs, it.answeredAt, it.state)
            (fields + listOfNotNull(it.card.origin)).joinToString(SEPARATOR)
        }

        fun decode(text: String): List<PendingAnswer> = text.lines().filter { it.isNotEmpty() }.map { line ->
            val fields = line.split(SEPARATOR, limit = MAX_FIELDS)
            PendingAnswer(
                card = CardSync.CardKey(fields[0].toLong(), fields[1].toInt(), fields.getOrNull(7)),
                deckId = fields[2].toLong(),
                ease = fields[3].toInt(),
                timeTakenMs = fields[4].toLong(),
                answeredAt = fields[5].toLong(),
                state = PendingAnswer.State.valueOf(fields[6]),
            )
        }
    }

    private class PreferencesStore(context: Context) : PendingAnswerStore {
        private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        override fun load(): List<PendingAnswer> = decode(prefs.getString(KEY_ANSWERS, "").orEmpty())

        /** Not `apply()`: what follows relies on the answers being on disk. */
        override fun save(answers: List<PendingAnswer>) {
            check(prefs.edit().putString(KEY_ANSWERS, encode(answers)).commit()) { "The answers couldn't be stored" }
        }
    }
}
