package org.ankiquest.microreview

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

/**
 * Reviewing the displayed card from the notification buttons, the widget or the review screen.
 * Reads and writes files, and [recordAnswers] queries AnkiDroid: call it off the main thread.
 */
object CardReview {
    private const val TAG = "Notifications"
    private const val PREFS = "com.ankidroid.companion.card_review"

    /** The card whose answer is shown, as "noteId:ord". A new card doesn't match, so the flag clears itself. */
    private const val KEY_REVEALED_CARD = "revealed_card"

    /** The page shown after "Previous" or "Next" ([KEY_PAGE]) and its card ([KEY_PAGE_CARD]); another card doesn't match. */
    private const val KEY_PAGE_CARD = "page_card"
    private const val KEY_PAGE = "page"

    /** The intent data of an answer button: the card it answers ([answeredCard]). */
    private const val CARD_SCHEME = "microreview"
    private const val CARD_AUTHORITY = "card"

    /** Takes one tap at a time: a second tap must see the first one's answer ([answer]). */
    private val answerLock = Any()

    /**
     * Takes the user's answer to the displayed card, [button] (one of [AnswerButtons]): stores it ([PendingAnswers]) and
     * has [AnswerWorker] give it to AnkiDroid. Doesn't query AnkiDroid, which can take longer than a broadcast may
     * last. The card stays displayed until AnkiDroid has the answer ([recordAnswers]).
     *
     * Only if [card], the card the button was shown with, is still the displayed one and has no answer yet: otherwise
     * the tap came late (a double tap, a tap while the previous answer is being recorded) and would answer a card the
     * user hasn't seen, or the same card twice. It is then ignored.
     *
     * @param countsForSession whether the answer is the lock session's review; not from the home screen widget,
     *   which always moves on to the next card
     * @return whether the answer was taken, rather than ignored
     */
    fun answer(context: Context, button: Int, card: CardSync.CardKey, countsForSession: Boolean = true): Boolean =
        synchronized(answerLock) {
            val now = System.currentTimeMillis()
            val state = AnkiDroidHelper(context).storedState?.takeIf { it.hasCard() }
            if (state == null || keyOf(state) != card) {
                Log.i(TAG, "answer for note ${card.noteId}, ord ${card.ord} ignored: it isn't the displayed card any more")
                return false
            }
            val ease = AnswerButtons.easeFor(button, state.buttonCount)
            if (ease == null) {
                Log.w(TAG, "button $button is not valid for a card with ${state.buttonCount} buttons")
                return false
            }

            val timeTaken = ReviewTimer.timeTaken(context, card, now)
            val added = PendingAnswers.of(context).add(PendingAnswer(card, state.deckId, ease, timeTaken, answeredAt = now))
            if (added) {
                Log.i(TAG, "answer for note ${card.noteId}, ord ${card.ord} stored, time taken: $timeTaken ms")
                // Also when answered while unlocked (scheduled review): it counts as this session's review. The
                // answer is stored: the session's review is done, however long AnkiDroid takes.
                if (countsForSession) LockSession.onAnswered(context)
            } else {
                Log.i(TAG, "answer for note ${card.noteId}, ord ${card.ord} ignored: it has one, trying to record it now")
            }
            AnswerWorker.runNow(context)
            added
        }

    /**
     * Gives the pending answers to AnkiDroid ([AnswerRecorder]), then shows the next card: right away, or, once the lock
     * session's cards are reviewed, at the next lock ("Next card at your next unlock"). With no card left, the
     * notification is removed.
     *
     * Takes as long as AnkiDroid does: call it outside a broadcast.
     *
     * @return whether no answer is left; otherwise AnkiDroid can't be used now, and they are kept for the next call
     */
    fun recordAnswers(context: Context): Boolean = CardStateController.exclusively {
        try {
            val answers = PendingAnswers.of(context)
            if (answers.all().isNotEmpty()) {
                AnswerRecorder(answers, AnkiDroidReviews(context)).record()
                val settled = answers.all().filter { it.state == PendingAnswer.State.SETTLED }.map { it.card }.toSet()
                if (settled.isNotEmpty() && showCardAfter(context, settled)) answers.remove(settled)
            }
            answers.all().isEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "could not record the answers", e)
            false
        }
    }

    /** Shows the next card in place of one of the [settled] ones. Returns false if AnkiDroid can't tell which one it is. */
    private fun showCardAfter(context: Context, settled: Set<CardSync.CardKey>): Boolean {
        val answered = AnkiDroidHelper(context).storedState?.takeIf { it.hasCard() && keyOf(it) in settled }
        if (answered == null) {
            // Another card is displayed already.
            return true
        }

        // After the session's last review, the next card is stored now but its notification waits for the next lock.
        val next = CardStateController.showNextCard(context, silent = true)
        // Only while locked: unlocked (answered from a scheduled review), the lock screen notification stays hidden.
        // Not with no card left: no next card to announce. The stored card stays if AnkiDroid couldn't be read.
        if (LockSession.isWaitingForNextLock(context) && LockSession.isLocked(context) && next != CardStateController.NextCard.NONE_LEFT) {
            // The answered card stays in the notification, with the message in place of its buttons.
            Notifications.create().showNextCardMessage(context, answered.toCardInfo(), answered.deckName)
        }
        return next != CardStateController.NextCard.UNKNOWN
    }

    /** [AnswerRecorder]'s view of AnkiDroid. */
    private class AnkiDroidReviews(context: Context) : AnswerRecorder.Reviews {
        private val anki = AnkiDroidHelper(context)

        /** Displayed cards don't carry an origin yet, so no stored answer has one to compare. */
        override fun currentOrigin(): String? = null

        override fun isDue(answer: PendingAnswer): Boolean? {
            val due = anki.isCardDue(answer.deckId, answer.card.noteId, answer.card.ord)
            Log.i(TAG, "${describe(answer)}: still due in AnkiDroid: ${due ?: "unknown"}")
            return due
        }

        override fun send(answer: PendingAnswer, beforeSending: () -> Unit): AnswerOutcome {
            val outcome = try {
                anki.reviewCard(answer.card.noteId, answer.card.ord, answer.ease, answer.timeTakenMs, beforeSending)
            } catch (e: Exception) {
                Log.e(TAG, "${describe(answer)}: not sent", e)
                throw e
            }
            Log.i(TAG, "${describe(answer)}: $outcome")
            return outcome
        }

        private fun describe(answer: PendingAnswer): String {
            val age = (System.currentTimeMillis() - answer.answeredAt) / 1000
            return "answer for note ${answer.card.noteId}, ord ${answer.card.ord}, given $age s ago (${answer.state})"
        }
    }

    /**
     * [intent], an answer button's, for [card]. The card is in the intent data, so each card gets its own
     * PendingIntent: one created for an earlier card keeps answering that card only.
     */
    fun forCard(intent: Intent, card: CardSync.CardKey): Intent =
        intent.setData(
            Uri.Builder().scheme(CARD_SCHEME).authority(CARD_AUTHORITY)
                .appendPath(card.noteId.toString()).appendPath(card.ord.toString()).build()
        )

    /** The card an answer button's [intent] answers ([forCard]), or null if it has none. */
    fun answeredCard(intent: Intent): CardSync.CardKey? {
        val data = intent.data?.takeIf { it.scheme == CARD_SCHEME && it.authority == CARD_AUTHORITY } ?: return null
        val noteId = data.pathSegments.getOrNull(0)?.toLongOrNull() ?: return null
        val ord = data.pathSegments.getOrNull(1)?.toIntOrNull() ?: return null
        return CardSync.CardKey(noteId, ord)
    }

    /** Shows the answer of the displayed card, in the notification too (updated in place, without alert). */
    fun revealAnswer(context: Context) {
        val state = AnkiDroidHelper(context).storedState?.takeIf { it.hasCard() } ?: return
        // The card is obviously seen: start the timer if no screen event did (it keeps running otherwise).
        ReviewTimer.onCardSeen(context, CardSync.CardKey(state.noteID, state.cardOrd))
        // The pages change with the answer: back to its first one.
        prefs(context).edit().putString(KEY_REVEALED_CARD, key(state.noteID, state.cardOrd)).remove(KEY_PAGE_CARD).apply()
        StandardCardWidget.updateAll(context)
        if (!LockSession.mayPostNow(context)) return
        Notifications.create().showNotification(context, state.toCardInfo(), state.deckName, isSilent = true, replace = false)
    }

    /** "Previous" ([step] -1) or "Next" (1): another page of the displayed card, in the notification (updated in place, without alert). */
    fun showPage(context: Context, step: Int) {
        val state = AnkiDroidHelper(context).storedState?.takeIf { it.hasCard() } ?: return
        val card = state.toCardInfo()
        val revealed = isAnswerRevealed(context, card) || isAnswerOnWallpaper(context)
        moveToPage(context, card, revealed, step)
        if (!LockSession.mayPostNow(context)) return
        Notifications.create().showNotification(context, card, state.deckName, isSilent = true, replace = false)
    }

    fun showPreviousPage(context: Context) = showPage(context, -1)

    fun showNextPage(context: Context) = showPage(context, 1)

    /** Moves [card] [step] pages on, staying within its pages. The card is obviously seen: as in [revealAnswer]. */
    fun moveToPage(context: Context, card: CardInfo, revealed: Boolean, step: Int) {
        ReviewTimer.onCardSeen(context, CardSync.CardKey(card.noteID, card.cardOrd))
        val pages = Notifications.cardPages(context, card, revealed)
        val page = (currentPage(context, card, pages) + step).coerceIn(pages.indices)
        prefs(context).edit().putString(KEY_PAGE_CARD, key(card.noteID, card.cardOrd)).putInt(KEY_PAGE, page).apply()
    }

    /**
     * The page of [card] to show, among its [pages]. Until "Previous" or "Next" is tapped: the answer's first page after "Show
     * answer"; otherwise the first page, also when the wallpaper shows the answer: the question hasn't been read yet.
     */
    fun currentPage(context: Context, card: CardInfo, pages: List<CardPages.Page>): Int {
        val prefs = prefs(context)
        if (prefs.getString(KEY_PAGE_CARD, null) == key(card.noteID, card.cardOrd)) {
            return prefs.getInt(KEY_PAGE, 0).coerceIn(pages.indices)
        }
        return if (isAnswerRevealed(context, card)) CardPages.firstAnswerPage(pages) else 0
    }

    /** Whether the answer of [card] was revealed. */
    fun isAnswerRevealed(context: Context, card: CardInfo): Boolean =
        prefs(context).getString(KEY_REVEALED_CARD, null) == key(card.noteID, card.cardOrd)

    /**
     * Whether the lock screen wallpaper (or the card picture) shows the answer under the question: the
     * notification then shows the answer and its buttons right away, without "Show answer".
     */
    fun isAnswerOnWallpaper(context: Context): Boolean =
        WallpaperStyle.load(context).showAnswer &&
            (CardWallpaperService.isActive(context) || LockScreenPicture.isActive(context))

    private fun key(noteId: Long, ord: Int) = "$noteId:$ord"

    private fun keyOf(state: StoredState) = CardSync.CardKey(state.noteID, state.cardOrd)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
