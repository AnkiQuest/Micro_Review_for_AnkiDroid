package org.ankiquest.microreview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewTimerTest {
    private val card = CardSync.CardKey(10, 0)

    @Test
    fun timeTakenIsTheTimeSinceTheCardWasSeen() {
        assertEquals(4_500L, ReviewTimer.timeTaken(ReviewTimer.Started(card, 1_000), card, now = 5_500))
    }

    @Test
    fun noTimerGivesZero() {
        assertEquals(0L, ReviewTimer.timeTaken(null, card, now = 5_500))
    }

    @Test
    fun timerOfAnotherCardIsNotUsed() {
        val other = ReviewTimer.Started(CardSync.CardKey(10, 1), 1_000)
        assertEquals(0L, ReviewTimer.timeTaken(other, card, now = 5_500))
    }

    @Test
    fun clockGoingBackGivesZero() {
        assertEquals(0L, ReviewTimer.timeTaken(ReviewTimer.Started(card, 9_000), card, now = 5_500))
    }

    @Test
    fun withoutTheWallpaperACardLeftWaitingIsNotTimed() {
        val shown = ReviewTimer.whenShown(null, card, wallpaperActive = false, now = 0)
        // Answered straight away: the answer was shown without "Show answer".
        assertEquals(0L, ReviewTimer.timeTaken(shown, card, now = 3 * HOUR))
    }

    @Test
    fun withoutTheWallpaperTheTimerStartsAtTheFirstTap() {
        val shown = ReviewTimer.whenShown(null, card, wallpaperActive = false, now = 0)
        val revealed = ReviewTimer.whenSeen(shown, card, now = 3 * HOUR)
        val nextPage = ReviewTimer.whenSeen(revealed, card, now = 3 * HOUR + 2_000)
        assertEquals(5_000L, ReviewTimer.timeTaken(nextPage, card, now = 3 * HOUR + 5_000))
    }

    @Test
    fun withoutTheWallpaperACardShownAgainIsTimedAnew() {
        // Answered "Again", then shown again: its first timer must not go on.
        val first = ReviewTimer.whenSeen(null, card, now = 0)
        val shownAgain = ReviewTimer.whenShown(first, card, wallpaperActive = false, now = HOUR)
        val revealed = ReviewTimer.whenSeen(shownAgain, card, now = 2 * HOUR)
        assertEquals(5_000L, ReviewTimer.timeTaken(revealed, card, now = 2 * HOUR + 5_000))
    }

    @Test
    fun withTheWallpaperANewCardRestartsTheTimerOnlyWhileItRuns() {
        // Screen on, lock screen shown: the new card is seen right away.
        val running = ReviewTimer.Started(CardSync.CardKey(9, 0), 1_000)
        assertEquals(ReviewTimer.Started(card, 4_000), ReviewTimer.whenShown(running, card, wallpaperActive = true, now = 4_000))
        // Screen off or unlocked: the next screen on starts it.
        assertNull(ReviewTimer.whenShown(null, card, wallpaperActive = true, now = 4_000))
    }

    private companion object {
        const val HOUR = 60 * 60 * 1000L
    }
}
