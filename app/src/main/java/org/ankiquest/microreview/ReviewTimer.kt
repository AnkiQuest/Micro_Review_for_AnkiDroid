package org.ankiquest.microreview

import android.content.Context
import android.content.SharedPreferences

/**
 * Measures how long the displayed card was looked at before being answered: AnkiDroid records it with the review
 * (`ReviewInfo.TIME_TAKEN`, capped by the deck's "Maximum answer seconds").
 *
 * The timer starts when the card is seen: with the lock screen wallpaper, when the screen turns on on the lock
 * screen, or when a new card is shown while it runs. It is cleared when the card is no longer seen without an
 * answer (screen off, unlock). Without the wallpaper there are no screen events, and a posted card may wait for
 * hours: it starts at the first tap on the card ("Show answer", "Previous", "Next", Start), the first sign that
 * someone looks at it. A card answered without one (its notification shows the answer right away) has no timer.
 * It belongs to one card, so a timer left from another card is never used.
 */
object ReviewTimer {
    private const val PREFS = "com.ankidroid.companion.review_timer"
    private const val KEY_CARD = "card"
    private const val KEY_STARTED_AT = "started_at"

    /** A running timer: [card] seen since [startedAt]. */
    data class Started(val card: CardSync.CardKey, val startedAt: Long)

    /** Time taken to answer [card], in milliseconds: 0 when no timer runs for it (unknown, rather than wrong). */
    fun timeTaken(started: Started?, card: CardSync.CardKey, now: Long): Long =
        if (started != null && started.card == card) (now - started.startedAt).coerceAtLeast(0) else 0

    /** The timer once [card] is seen, or the user acts on it: a timer already running for it goes on. */
    fun whenSeen(timer: Started?, card: CardSync.CardKey, now: Long): Started =
        timer?.takeIf { it.card == card } ?: Started(card, now)

    /**
     * The timer once [card] is shown in place of another card. With the wallpaper, it is seen right away while the timer
     * runs (screen on, lock screen shown); otherwise the next screen on starts it. Without the wallpaper, nothing
     * tells whether it is seen: none runs, not even one left from an earlier review of the same card.
     */
    fun whenShown(timer: Started?, card: CardSync.CardKey, wallpaperActive: Boolean, now: Long): Started? =
        if (wallpaperActive && timer != null) Started(card, now) else null

    /** The card is seen: starts the timer, unless it already runs for this card. */
    fun onCardSeen(context: Context, card: CardSync.CardKey, now: Long = System.currentTimeMillis()) {
        save(context, whenSeen(load(context), card, now))
    }

    /** The user explicitly starts reviewing [card] (Start in a scheduled review): the timer starts over now. */
    fun restart(context: Context, card: CardSync.CardKey, now: Long = System.currentTimeMillis()) {
        save(context, Started(card, now))
    }

    /** A new card was shown in place of the previous one. */
    fun onCardShown(context: Context, card: CardSync.CardKey, now: Long = System.currentTimeMillis()) {
        save(context, whenShown(load(context), card, CardWallpaperService.isActive(context), now))
    }

    /** The card is no longer seen and wasn't answered (screen off, unlock): the time spent on it doesn't count. */
    fun clear(context: Context) = save(context, null)

    /** Time taken to answer [card] now ([timeTaken] with the stored timer). */
    fun timeTaken(context: Context, card: CardSync.CardKey, now: Long = System.currentTimeMillis()): Long =
        timeTaken(load(context), card, now)

    private fun save(context: Context, timer: Started?) {
        val editor = prefs(context).edit().clear()
        if (timer != null) {
            editor.putString(KEY_CARD, "${timer.card.noteId}:${timer.card.ord}").putLong(KEY_STARTED_AT, timer.startedAt)
        }
        editor.apply()
    }

    private fun load(context: Context): Started? {
        val prefs = prefs(context)
        val card = prefs.getString(KEY_CARD, null)?.split(':') ?: return null
        val noteId = card.getOrNull(0)?.toLongOrNull() ?: return null
        val ord = card.getOrNull(1)?.toIntOrNull() ?: return null
        return Started(CardSync.CardKey(noteId, ord), prefs.getLong(KEY_STARTED_AT, 0))
    }

    private fun prefs(context: Context): SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
