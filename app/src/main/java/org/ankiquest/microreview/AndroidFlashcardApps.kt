// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.microreview

import android.content.Context
import androidx.core.content.edit

/**
 * The flashcard app the app reads cards from and records answers in: AnkiDroid, or AnkiQuest once the user
 * chooses it. Resolved again (package, signing certificate, authority) before every provider call.
 */
object FlashcardApps {
    fun state(context: Context): FlashcardAppState = resolver(context).resolve()

    /** The app to call, or null when none is installed, verified or chosen. */
    fun current(context: Context): FlashcardApp? = (state(context) as? FlashcardAppState.Ready)?.app

    /** [current] with the certificate that verified it. */
    fun inUse(context: Context): AppInUse? = resolver(context).inUse()

    /** User picked [app]; the caller then requests [FlashcardApp.permission]. */
    fun choose(context: Context, app: FlashcardApp): Boolean = resolver(context).choose(app)

    fun label(context: Context, app: FlashcardApp): String = AndroidInstalledApps(context.applicationContext).label(app)

    private fun resolver(context: Context): FlashcardAppResolver {
        val appContext = context.applicationContext
        return FlashcardAppResolver(AndroidInstalledApps(appContext), PrefsPinStore(appContext), appBuild(appContext))
    }
}

/**
 * [PinStore] in SharedPreferences: synchronous, read before every provider call. Not backed up
 * (res/xml/backup_rules.xml): the pin is bound to a signing certificate, so the user chooses again on a new phone.
 */
class PrefsPinStore(context: Context) : PinStore {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun load(): StoredChoice {
        if (prefs.getBoolean(KEY_REVOKED, false)) {
            return StoredChoice.Revoked
        }

        val name = prefs.getString(KEY_APP, null) ?: return StoredChoice.None
        val app = FlashcardApp.entries.firstOrNull { it.name == name } ?: return StoredChoice.Revoked
        val pkg = prefs.getString(KEY_PACKAGE, null) ?: return StoredChoice.Revoked
        val digest = prefs.getString(KEY_DIGEST, null) ?: return StoredChoice.Revoked
        return StoredChoice.Pinned(app, pkg, digest)
    }

    override fun save(choice: StoredChoice) {
        prefs.edit {
            clear()
            when (choice) {
                StoredChoice.None -> {}
                StoredChoice.Revoked -> putBoolean(KEY_REVOKED, true)
                is StoredChoice.Pinned -> {
                    putString(KEY_APP, choice.app.name)
                    putString(KEY_PACKAGE, choice.packageName)
                    putString(KEY_DIGEST, choice.digest)
                }
            }
        }
    }

    private companion object {
        const val PREFS = "org.ankiquest.microreview.flashcard_app"
        const val KEY_APP = "app"
        const val KEY_PACKAGE = "package"
        const val KEY_DIGEST = "sha256"
        const val KEY_REVOKED = "revoked"
    }
}
