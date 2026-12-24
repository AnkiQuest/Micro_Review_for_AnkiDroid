package org.ankiquest.microreview

/**
 * A fake AnkiDroid for the device tests: decks with due cards, configured per scenario. Answers are recorded
 * and remove the card from the due list, like a review in AnkiDroid would.
 *
 * Like AnkiDroid ([StudyQueue]), it keeps the study queue of its selected deck once built, and then refuses to
 * answer any card but the first one of that deck. The due-card queries select their deck for the query and
 * select the previous one again, and changing the selected deck drops the queue.
 */
class FakeAnkiDataSource : AnkiDataSource {
    data class Card(val noteId: Long, val ord: Int = 0, val question: String, val answer: String = "answer", val buttonCount: Int = 4)
    data class Answer(val noteId: Long, val ord: Int, val ease: Int)

    private val decks = LinkedHashMap<Long, String>()
    private val dueCards = HashMap<Long, MutableList<Card>>()
    private val _answers = mutableListOf<Answer>()
    private val _refused = mutableListOf<Answer>()
    private val _timesTaken = mutableListOf<Long>()

    /** The deck selected in AnkiDroid: by default one the scenarios don't use. */
    private var selected = UNUSED_DECK_ID

    /** The deck whose study queue AnkiDroid keeps, or null if there is none. */
    private var queueDeck: Long? = null

    /** The answers received, in order. */
    val answers: List<Answer> get() = synchronized(this) { _answers.toList() }

    /** The answers AnkiDroid refused: the card wasn't at the top of its study queue. */
    val refused: List<Answer> get() = synchronized(this) { _refused.toList() }

    /** The time taken sent with each answer, in milliseconds. */
    val timesTaken: List<Long> get() = synchronized(this) { _timesTaken.toList() }

    fun deck(id: Long, name: String, vararg cards: Card) = apply {
        decks[id] = name
        dueCards[id] = cards.toMutableList()
    }

    /** The user selects [deckId] in AnkiDroid. */
    fun selectInAnkiDroid(deckId: Long) = apply { selectDeck(deckId) }

    /** The app in use: another one is another app with the same decks and cards. Null if none can be used. */
    @Volatile
    var appInUse: String? = "app.a/key"

    override fun origin(): String? = appInUse

    override fun only(origin: String): AnkiDataSource = OnlyApp(origin)

    /** Like the real source: without its app in use, reading fails and nothing is recorded. */
    private inner class OnlyApp(private val app: String) : AnkiDataSource {
        private val fake = this@FakeAnkiDataSource
        private val inUse get() = appInUse == app

        override fun origin(): String? = appInUse.takeIf { inUse }
        override fun only(origin: String): AnkiDataSource = OnlyApp(origin)
        override fun isPermissionGranted() = inUse
        override fun deckNames(): Map<Long, String>? = if (inUse) fake.deckNames() else null
        override fun deckName(deckId: Long): String? = if (inUse) fake.deckName(deckId) else null
        override fun deckCounts(): Map<Long, IntArray> = if (inUse) fake.deckCounts() else emptyMap()
        override fun selectedDeck(): Long? = if (inUse) fake.selectedDeck() else null
        override fun selectDeck(deckId: Long): Boolean = inUse && fake.selectDeck(deckId)

        override fun dueCards(deckId: Long, limit: Int): List<CardInfo> {
            requireInUse()
            return fake.dueCards(deckId, limit)
        }

        override fun dueCardKeys(deckId: Long, limit: Int): List<CardSync.CardKey> {
            requireInUse()
            return fake.dueCardKeys(deckId, limit)
        }

        override fun reviewCard(noteId: Long, cardOrd: Int, ease: Int, timeTakenMs: Long): AnswerOutcome {
            requireInUse()
            return fake.reviewCard(noteId, cardOrd, ease, timeTakenMs)
        }

        private fun requireInUse() {
            if (!inUse) throw AnkiQueryException("$app is not the app in use")
        }
    }

    override fun isPermissionGranted() = true

    /** Whether the deck queries throw, like a provider error the real source doesn't catch. */
    @Volatile
    var deckQueriesFail = false

    override fun deckNames(): Map<Long, String> = synchronized(this) {
        if (deckQueriesFail) throw IllegalStateException("Collection not open")
        decks.toMap()
    }

    override fun deckName(deckId: Long): String? = synchronized(this) {
        if (deckQueriesFail) throw IllegalStateException("Collection not open")
        decks[deckId]
    }

    /** Every due card is counted as a review card. */
    override fun deckCounts(): Map<Long, IntArray> = synchronized(this) {
        dueCards.mapValues { (_, cards) -> intArrayOf(0, cards.size, 0) }
    }

    /**
     * Whether the due-card queries fail, like the real source when AnkiDroid can't be read (collection busy,
     * storage access lost): they throw [AnkiQueryException].
     */
    @Volatile
    var cardQueriesFail = false

    override fun dueCards(deckId: Long, limit: Int): List<CardInfo> = withStudyQueue(deckId) {
        if (cardQueriesFail) throw AnkiQueryException("No write access to AnkiDroid directory")
        dueCards[deckId].orEmpty().take(limit).map { card ->
            CardInfo().apply {
                noteID = card.noteId
                cardOrd = card.ord
                q = card.question
                a = card.answer
                buttonCount = card.buttonCount
                origin = appInUse
            }
        }
    }

    override fun dueCardKeys(deckId: Long, limit: Int): List<CardSync.CardKey> = withStudyQueue(deckId) {
        if (cardQueriesFail) throw AnkiQueryException("No write access to AnkiDroid directory")
        dueCards[deckId].orEmpty().take(limit).map { CardSync.CardKey(it.noteId, it.ord) }
    }

    /** What happens to the answers: by default they are recorded. */
    enum class AnswerFault {
        NONE,

        /** The update returns 0: nothing is recorded. */
        REFUSED,

        /** The answer is recorded, then the due-card queries fail ([cardQueriesFail]). */
        QUERIES_FAIL_AFTERWARDS,
    }

    @Volatile
    var answerFault = AnswerFault.NONE

    override fun reviewCard(noteId: Long, cardOrd: Int, ease: Int, timeTakenMs: Long): AnswerOutcome = synchronized(this) {
        if (answerFault == AnswerFault.REFUSED) return AnswerOutcome.NOT_RECORDED
        val top = queueDeck?.let { dueCards[it]?.firstOrNull() }
        if (queueDeck != null && (top?.noteId != noteId || top.ord != cardOrd)) {
            _refused.add(Answer(noteId, cardOrd, ease))
            // AnkiDroid's ContentProvider swallows the error.
            return AnswerOutcome.RECORDED
        }
        _answers.add(Answer(noteId, cardOrd, ease))
        _timesTaken.add(timeTakenMs)
        dueCards.values.forEach { cards -> cards.removeAll { it.noteId == noteId && it.ord == cardOrd } }
        if (answerFault == AnswerFault.QUERIES_FAIL_AFTERWARDS) cardQueriesFail = true
        AnswerOutcome.RECORDED
    }

    override fun selectedDeck(): Long = synchronized(this) { selected }

    override fun selectDeck(deckId: Long): Boolean = synchronized(this) {
        if (deckId != selected) {
            selected = deckId
            queueDeck = null
        }
        true
    }

    /** Like AnkiDroid's due-card query: selects [deckId] for the query, which builds its study queue. */
    private fun <T> withStudyQueue(deckId: Long, query: () -> T): T = synchronized(this) {
        val before = selected
        selectDeck(deckId)
        if (queueDeck == null) queueDeck = deckId
        val result = query()
        selectDeck(before)
        result
    }

    private companion object {
        const val UNUSED_DECK_ID = 999L
    }
}
