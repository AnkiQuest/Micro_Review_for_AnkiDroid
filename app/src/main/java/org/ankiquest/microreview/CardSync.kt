package org.ankiquest.microreview

/**
 * Decides how to bring the displayed card in line with AnkiDroid, which doesn't tell other apps when a card is
 * reviewed, edited or removed. Kept free of Android dependencies so it can be unit tested.
 */
object CardSync {
    /**
     * Identifies a card by the app it came from ([AppInUse.origin]), its note and its ordinal. The same note and ordinal
     * in another app is another card. What an older version stored has no app.
     */
    data class CardKey @JvmOverloads constructor(val noteId: Long, val ord: Int, val origin: String? = null) {

        /** Whether an answer stored for this card is one for [card]. Without an app, it may be for any app's card. */
        fun covers(card: CardKey): Boolean =
            this == card || (origin == null && noteId == card.noteId && ord == card.ord)

        /** "noteId:ord:origin", or "noteId:ord" without an app, as older versions stored it. [parse] reads it. */
        fun encode(): String = listOfNotNull(noteId, ord, origin).joinToString(SEPARATOR)

        companion object {
            const val SEPARATOR = ":"

            /** The origin comes last and may contain [SEPARATOR]. */
            const val FIELDS = 3

            /** The card of [encode], or null if [text] isn't one. */
            fun parse(text: String): CardKey? {
                val fields = text.split(SEPARATOR, limit = FIELDS)
                val noteId = fields[0].toLongOrNull() ?: return null
                val ord = fields.getOrNull(1)?.toIntOrNull() ?: return null
                return CardKey(noteId, ord, fields.getOrNull(2))
            }
        }
    }

    enum class Action {
        /** The displayed card is still the right one. */
        NONE,

        /** Show AnkiDroid's actual next card. */
        SHOW_NEXT,

        /** No card left: show "Bravo". */
        SHOW_DONE,

        /** Same card, but its notification is gone (reboot, swiped away): post it again. */
        REPOST,

        /** No deck selected any more: remove the card and its notification. */
        STOP,
    }

    /** Minimum time between two checks triggered by locking the phone. */
    const val LOCK_CHECK_INTERVAL_MS = 10 * 60 * 1000L

    /**
     * Reviewing starts as soon as a deck is selected: the first card (or "Bravo") is shown, and it stops when no
     * deck is selected any more.
     *
     * @param decksSelected whether at least one deck is selected
     * @param started whether a card (or "Bravo") is stored
     * @param displayed the card currently displayed, or null if "Bravo" is displayed
     * @param next AnkiDroid's actual next card in the selected decks, or null if there is none
     * @param notificationVisible whether the card notification is currently posted
     * @param notificationHidden whether it was removed on purpose at unlock (posted again at the next lock)
     * @param displayedInRotation whether the displayed card, unchanged, is in the rotation set of "Change the card
     * at every unlock": it is then kept, even though it isn't AnkiDroid's next card
     */
    fun decide(
        decksSelected: Boolean,
        started: Boolean,
        displayed: CardKey?,
        displayedQuestion: String,
        next: CardKey?,
        nextQuestion: String,
        notificationVisible: Boolean,
        notificationHidden: Boolean,
        displayedInRotation: Boolean = false,
    ): Action = when {
        !decksSelected -> if (started) Action.STOP else Action.NONE
        !started -> if (next == null) Action.SHOW_DONE else Action.SHOW_NEXT
        next == null -> if (displayed != null) Action.SHOW_DONE else Action.NONE
        (next != displayed || nextQuestion != displayedQuestion) && !displayedInRotation -> Action.SHOW_NEXT
        !notificationVisible && !notificationHidden -> Action.REPOST
        else -> Action.NONE
    }

    /** Whether enough time passed since the last check triggered by a lock. */
    fun isLockCheckDue(now: Long, lastCheck: Long): Boolean = now - lastCheck >= LOCK_CHECK_INTERVAL_MS || now < lastCheck
}
