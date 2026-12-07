package org.ankiquest.microreview

import android.net.Uri

/**
 * The part of AnkiDroid's public ContentProvider API the app uses: its URIs and column names (AnkiDroid's
 * `FlashCardsContract`). Written here rather than taken from AnkiDroid's API library, which isn't published on
 * Maven Central: these names are AnkiDroid's public interface, shared by every app using it, so they don't change
 * without breaking those apps. AnkiQuest serves the same API under its own authority and permission: both are in
 * [FlashcardApp], and every URI here is built for the app in use.
 */
object AnkiDroidContract {
    private fun uri(app: FlashcardApp, path: String): Uri = Uri.parse("content://${app.authority}/$path")

    /** Notes. A card's content: `notes/<note id>/cards/<card ord>`, with the [Card] columns. */
    object Note {
        fun contentUri(app: FlashcardApp): Uri = uri(app, "notes")
    }

    object Card {
        const val QUESTION_SIMPLE = "question_simple"
        const val ANSWER_PURE = "answer_pure"
    }

    /** The due cards (query, `limit=?,deckID=?`) and answering one (update). */
    object ReviewInfo {
        fun contentUri(app: FlashcardApp): Uri = uri(app, "schedule")
        const val NOTE_ID = "note_id"
        const val CARD_ORD = "ord"
        const val BUTTON_COUNT = "button_count"
        const val NEXT_REVIEW_TIMES = "next_review_times"
        const val MEDIA_FILES = "media_files"
        const val EASE = "answer_ease"
        const val TIME_TAKEN = "time_taken"
    }

    object Deck {
        fun contentAllUri(app: FlashcardApp): Uri = uri(app, "decks")

        /** The deck selected in AnkiDroid: read with a query, changed with an update of [DECK_ID]. */
        fun contentSelectedUri(app: FlashcardApp): Uri = uri(app, "selected_deck")
        const val DECK_ID = "deck_id"
        const val DECK_NAME = "deck_name"

        /** JSON array of the due counts: [learn, review, new]. */
        const val DECK_COUNTS = "deck_count"
    }
}
