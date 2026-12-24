// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.microreview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashcardAppResolverTest {

    private val ankiDroid = FlashcardApp.ANKIDROID
    private val ankiQuest = FlashcardApp.ANKIQUEST

    /** package → signer digests; authority → holding package. */
    private class FakeInstalled : InstalledApps {
        val signers = mutableMapOf<String, Set<String>>()
        val authorities = mutableMapOf<String, String>()

        fun install(app: FlashcardApp, digest: String) {
            signers[app.packageName] = setOf(digest)
            authorities[app.authority] = app.packageName
        }

        fun uninstall(app: FlashcardApp) {
            signers.remove(app.packageName)
            authorities.remove(app.authority)
        }

        override fun signerDigests(packageName: String) = signers[packageName].orEmpty()
        override fun authorityHolder(authority: String) = authorities[authority]
    }

    private class FakePins : PinStore {
        var choice: StoredChoice = StoredChoice.None
        override fun load() = choice
        override fun save(choice: StoredChoice) {
            this.choice = choice
        }
    }

    private val installed = FakeInstalled()
    private val pins = FakePins()
    private val resolver = FlashcardAppResolver(installed, pins, AppBuild.RELEASE)

    @Test
    fun noneInstalled() {
        assertEquals(FlashcardAppState.NoneInstalled, resolver.resolve())
        assertEquals(StoredChoice.None, pins.choice)
    }

    @Test
    fun ankiDroidWithItsReleaseKeyIsUsedWithoutAskingOrPinning() {
        // PackageManager digests are lower-case hex.
        installed.install(ankiDroid, ANKIDROID_RELEASE_KEY.lowercase())

        assertEquals(FlashcardAppState.Ready(ankiDroid, listOf(ankiDroid)), resolver.resolve())
        assertEquals(StoredChoice.None, pins.choice)
    }

    @Test
    fun ankiQuestOnlyNeedsAnExplicitChoice() {
        installed.install(ankiQuest, "aq")

        assertEquals(FlashcardAppState.NeedsChoice(listOf(ankiQuest)), resolver.resolve())
        assertEquals(StoredChoice.None, pins.choice)

        assertTrue(resolver.choose(ankiQuest))
        assertEquals(FlashcardAppState.Ready(ankiQuest, listOf(ankiQuest)), resolver.resolve())
    }

    @Test
    fun bothInstalledDefaultsToAnkiDroidUntilAnkiQuestIsChosen() {
        installed.install(ankiDroid, ANKIDROID_RELEASE_KEY)
        installed.install(ankiQuest, "aq")
        val both = listOf(ankiDroid, ankiQuest)

        assertEquals(FlashcardAppState.Ready(ankiDroid, both), resolver.resolve())

        assertTrue(resolver.choose(ankiQuest))
        assertEquals(FlashcardAppState.Ready(ankiQuest, both), resolver.resolve())
    }

    @Test
    fun chosenAppUninstalledFallsBackToTheDefault() {
        installed.install(ankiDroid, ANKIDROID_RELEASE_KEY)
        installed.install(ankiQuest, "aq")
        resolver.choose(ankiQuest)

        installed.uninstall(ankiQuest)

        assertEquals(FlashcardAppState.Ready(ankiDroid, listOf(ankiDroid)), resolver.resolve())
    }

    @Test
    fun changedCertificateResetsTheChoiceAndAsksAgain() {
        installed.install(ankiDroid, ANKIDROID_RELEASE_KEY)
        installed.install(ankiQuest, "aq")
        resolver.choose(ankiQuest)

        installed.install(ankiQuest, "evil")

        assertEquals(FlashcardAppState.NeedsChoice(listOf(ankiDroid, ankiQuest)), resolver.resolve())
        assertEquals(StoredChoice.Revoked, pins.choice)

        // Asking again is sticky until the user picks.
        assertEquals(FlashcardAppState.NeedsChoice(listOf(ankiDroid, ankiQuest)), resolver.resolve())
    }

    @Test
    fun ankiDroidWithAnUnknownKeyIsNotUsed() {
        installed.install(ankiDroid, ANKIDROID_RELEASE_KEY)
        resolver.resolve()

        installed.install(ankiDroid, "evil")

        assertEquals(FlashcardAppState.Unverified, resolver.resolve())
        assertFalse(resolver.choose(ankiDroid))
    }

    @Test
    fun debuggableAppUsesASelfBuiltAnkiDroid() {
        installed.install(ankiDroid, "self-built")
        val debug = FlashcardAppResolver(installed, pins, AppBuild.DEBUGGABLE)

        assertEquals(FlashcardAppState.Ready(ankiDroid, listOf(ankiDroid)), debug.resolve())
    }

    @Test
    fun choosingAnkiDroidAgainDropsTheAnkiQuestPin() {
        installed.install(ankiDroid, ANKIDROID_RELEASE_KEY)
        installed.install(ankiQuest, "aq")
        resolver.choose(ankiQuest)

        assertTrue(resolver.choose(ankiDroid))

        assertEquals(StoredChoice.None, pins.choice)
        assertEquals(FlashcardAppState.Ready(ankiDroid, listOf(ankiDroid, ankiQuest)), resolver.resolve())
    }

    @Test
    fun originTellsTheAppsAndTheirSignersApart() {
        assertEquals(null, resolver.inUse())

        installed.install(ankiDroid, ANKIDROID_RELEASE_KEY)
        installed.install(ankiQuest, "aq")
        val fromAnkiDroid = resolver.inUse()!!.origin
        resolver.choose(ankiQuest)
        val fromAnkiQuest = resolver.inUse()!!.origin

        assertEquals("com.ichi2.anki/${ANKIDROID_RELEASE_KEY.lowercase()}", fromAnkiDroid)
        assertEquals("org.ankiquest.ankidroid/aq", fromAnkiQuest)

        // Signed with another key and chosen again: another app.
        installed.install(ankiQuest, "other")
        assertEquals(null, resolver.inUse())
        resolver.choose(ankiQuest)
        assertEquals("org.ankiquest.ankidroid/other", resolver.inUse()!!.origin)
    }

    @Test
    fun originStaysTheSameWhenTheSigningKeyIsRotated() {
        installed.install(ankiDroid, ANKIDROID_RELEASE_KEY)
        installed.install(ankiQuest, "aq")
        val fromAnkiDroid = resolver.inUse()
        installed.signers[ankiDroid.packageName] = setOf("00", ANKIDROID_RELEASE_KEY.lowercase())
        assertEquals(fromAnkiDroid!!.origin, resolver.inUse()!!.origin)

        resolver.choose(ankiQuest)
        installed.signers[ankiQuest.packageName] = setOf("00", "aq")
        assertEquals("org.ankiquest.ankidroid/aq", resolver.inUse()!!.origin)
    }

    @Test
    fun authorityHeldByAnUnexpectedPackageIsRejected() {
        installed.signers[ankiDroid.packageName] = setOf(ANKIDROID_RELEASE_KEY)
        installed.authorities[ankiDroid.authority] = "com.example.squatter"

        assertEquals(FlashcardAppState.Unverified, resolver.resolve())
        assertFalse(resolver.choose(ankiDroid))
    }

    @Test
    fun squattedAuthorityRevokesAnExistingPin() {
        installed.install(ankiDroid, ANKIDROID_RELEASE_KEY)
        installed.install(ankiQuest, "aq")
        resolver.choose(ankiQuest)

        installed.authorities[ankiQuest.authority] = "com.example.squatter"

        assertEquals(FlashcardAppState.NeedsChoice(listOf(ankiDroid)), resolver.resolve())
    }
}
