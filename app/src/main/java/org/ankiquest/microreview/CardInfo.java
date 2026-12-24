package org.ankiquest.microreview;

import android.net.Uri;
import org.json.JSONArray;
import java.util.ArrayList;

public class CardInfo {
    String q = "", a = "";
    int cardOrd;
    long noteID;
    long deckId = -1;
    String deckName = "";
    int buttonCount;
    JSONArray nextReviewTexts = null;
    JSONArray fileNames;
    ArrayList<Uri> soundUris = null;

    /** The app it was read from ({@link AppInUse#getOrigin()}), or null if an older version stored it. */
    String origin = null;

    CardSync.CardKey key() {
        return new CardSync.CardKey(noteID, cardOrd, origin);
    }

    public synchronized void addSoundUri(Uri path) {
        Uri uri = path;//Uri.fromFile(new File(path));

        if (soundUris == null) {
            soundUris = new ArrayList<>();
        }

        soundUris.add(uri);
    }
}

