
package com.us.together;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class CountdownStorage {

    private static final String TAG = "CountdownStorage";

    private static final String EVENTS_PREFS = "US_COUNTDOWNS";
    private static final String CONNECTION_PREFS = "US_CONNECTION";
    private static final String MIGRATION_PREFS = "US_MIGRATIONS";

    private static final String OLD_EVENTS_KEY = "saved_events";
    private static final String OLD_ROOM_KEY = "room_id";
    private static final String WIDGET_SOURCE_KEY = "widget_source_uid";

    private final Context context;
    private final SharedPreferences eventPrefs;
    private final SharedPreferences connectionPrefs;
    private final SharedPreferences migrationPrefs;

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    private ListenerRegistration ownEventsListener;

    private final Map<String, ListenerRegistration> peerListeners =
            new HashMap<>();

    public interface SyncCallback {
        void onChanged();

        void onError(String message);
    }

    public CountdownStorage(Context context) {
        this.context = context.getApplicationContext();

        eventPrefs = this.context.getSharedPreferences(
                EVENTS_PREFS,
                Context.MODE_PRIVATE
        );

        connectionPrefs = this.context.getSharedPreferences(
                CONNECTION_PREFS,
                Context.MODE_PRIVATE
        );

        migrationPrefs = this.context.getSharedPreferences(
                MIGRATION_PREFS,
                Context.MODE_PRIVATE
        );

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    // -----------------------------------------
    // CURRENT USER
    // -----------------------------------------

    public String getCurrentUid() {
        FirebaseUser user = auth.getCurrentUser();

        return user == null ? null : user.getUid();
    }

    private String errorMessage(Exception error) {
        if (error == null || error.getMessage() == null) {
            return "Something went wrong. Please try again.";
        }

        return error.getMessage();
    }

    private void ensureSignedIn(
            Runnable onReady,
            SyncCallback callback
    ) {
        FirebaseUser user = auth.getCurrentUser();

        if (user != null) {
            onReady.run();
            return;
        }

        auth.signInAnonymously()
                .addOnSuccessListener(result -> onReady.run())
                .addOnFailureListener(error -> {
                    Log.e(TAG, "Sign-in failed", error);

                    if (callback != null) {
                        callback.onError(errorMessage(error));
                    }
                });
    }

    // -----------------------------------------
    // LOCAL EVENT CACHE
    // -----------------------------------------

    private String cacheKey(String uid) {
        return "saved_events_" + uid;
    }

    public ArrayList<CountdownEvent> getEvents() {
        String uid = getCurrentUid();

        if (uid == null) {
            return readEvents(OLD_EVENTS_KEY);
        }

        return getEventsForUser(uid);
    }

    public ArrayList<CountdownEvent> getEventsForUser(String uid) {
        if (uid == null || uid.trim().isEmpty()) {
            return new ArrayList<>();
        }

        return readEvents(cacheKey(uid));
    }

    private ArrayList<CountdownEvent> readEvents(String key) {
        ArrayList<CountdownEvent> events = new ArrayList<>();

        try {
            String saved = eventPrefs.getString(key, "[]");
            JSONArray array = new JSONArray(saved);

            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.getJSONObject(i);

                CountdownEvent event = new CountdownEvent(
                        object.optString("id"),
                        object.optString("title"),
                        object.optString("date"),
                        object.optString("note"),
                        object.optBoolean("selected", false)
                );

                events.add(event);
            }

        } catch (Exception error) {
            Log.e(TAG, "Could not read local events", error);
        }

        return events;
    }

    private void saveEventsForUser(
            String uid,
            List<CountdownEvent> events
    ) {
        if (uid == null || uid.trim().isEmpty()) {
            return;
        }

        JSONArray array = new JSONArray();

        try {
            for (CountdownEvent event : events) {
                JSONObject object = new JSONObject();

                object.put("id", event.getId());
                object.put("title", event.getTitle());
                object.put("date", event.getDate());
                object.put("note", event.getNote());
                object.put("selected", event.isSelected());

                array.put(object);
            }

            eventPrefs.edit()
                    .putString(cacheKey(uid), array.toString())
                    .apply();

            // Refresh widget after local event data changes.
            refreshWidget();

        } catch (Exception error) {
            Log.e(TAG, "Could not save events", error);
        }
    }

    // -----------------------------------------
    // REFRESH ALL HOME-SCREEN WIDGETS
    // -----------------------------------------

    public void refreshWidget() {
        try {
            AppWidgetManager manager =
                    AppWidgetManager.getInstance(context);

            ComponentName provider = new ComponentName(
                    context,
                    CountdownWidgetProvider.class
            );

            int[] widgetIds =
                    manager.getAppWidgetIds(provider);

            for (int widgetId : widgetIds) {
                CountdownWidgetProvider.updateWidget(
                        context,
                        manager,
                        widgetId
                );
            }

        } catch (Exception error) {
            Log.e(TAG, "Widget refresh failed", error);
        }
    }

    // -----------------------------------------
    // BACKGROUND FIREBASE SYNC FOR WIDGET
    // -----------------------------------------

    public boolean syncWidgetSourceBlocking() {
        try {
            if (auth.getCurrentUser() == null) {
                Tasks.await(
                        auth.signInAnonymously(),
                        25,
                        TimeUnit.SECONDS
                );
            }

            String sourceUid = getWidgetSourceUid();

            if (sourceUid == null || sourceUid.trim().isEmpty()) {
                Log.e(TAG, "Widget source UID is missing");
                return false;
            }

            QuerySnapshot snapshot = Tasks.await(
                    db.collection("users")
                            .document(sourceUid)
                            .collection("events")
                            .get(),
                    25,
                    TimeUnit.SECONDS
            );

            ArrayList<CountdownEvent> events =
                    snapshotToEvents(snapshot);

            saveEventsForUser(sourceUid, events);

            return true;

        } catch (Exception error) {
            Log.e(TAG, "Background widget sync failed", error);
            return false;
        }
    }

    // -----------------------------------------
    // FIRESTORE EVENT CONVERSION
    // -----------------------------------------

    private Map<String, Object> eventToMap(CountdownEvent event) {
        Map<String, Object> data = new HashMap<>();

        data.put("title", event.getTitle());
        data.put("date", event.getDate());
        data.put("note", event.getNote());
        data.put("selected", event.isSelected());

        return data;
    }

    private CountdownEvent documentToEvent(DocumentSnapshot document) {
        String title = document.getString("title");
        String date = document.getString("date");
        String note = document.getString("note");

        Boolean selectedValue = document.getBoolean("selected");

        return new CountdownEvent(
                document.getId(),
                title == null ? "" : title,
                date == null ? "" : date,
                note == null ? "" : note,
                selectedValue != null && selectedValue
        );
    }

    private ArrayList<CountdownEvent> snapshotToEvents(
            QuerySnapshot snapshot
    ) {
        ArrayList<CountdownEvent> events = new ArrayList<>();

        for (DocumentSnapshot document : snapshot.getDocuments()) {
            events.add(documentToEvent(document));
        }

        return events;
    }

    // -----------------------------------------
    // START OWN EVENT SYNC
    // -----------------------------------------

    public void startSync() {
        startSync((SyncCallback) null);
    }

    public void startSync(SyncCallback callback) {
        ensureSignedIn(() -> {
            String uid = getCurrentUid();

            if (uid == null) {
                if (callback != null) {
                    callback.onError("Could not identify this phone.");
                }
                return;
            }

            migrateOldRoomEvents(uid, new SyncCallback() {

                @Override
                public void onChanged() {
                    listenToOwnEvents(uid, callback);
                }

                @Override
                public void onError(String message) {
                    Log.e(TAG, "Migration failed: " + message);

                    listenToOwnEvents(uid, callback);
                }
            });

        }, callback);
    }

    public void startSync(Runnable onChanged) {
        startSync(new SyncCallback() {

            @Override
            public void onChanged() {
                if (onChanged != null) {
                    onChanged.run();
                }
            }

            @Override
            public void onError(String message) {
                Log.e(TAG, message);
            }
        });
    }

    private void listenToOwnEvents(
            String uid,
            SyncCallback callback
    ) {
        if (ownEventsListener != null) {
            ownEventsListener.remove();
        }

        ownEventsListener = db.collection("users")
                .document(uid)
                .collection("events")
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        Log.e(TAG, "Own event sync failed", error);

                        if (callback != null) {
                            callback.onError(errorMessage(error));
                        }
                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    ArrayList<CountdownEvent> events =
                            snapshotToEvents(snapshot);

                    saveEventsForUser(uid, events);

                    if (callback != null) {
                        callback.onChanged();
                    }
                });
    }

    // -----------------------------------------
    // LISTEN TO CONNECTED PHONE EVENTS
    // -----------------------------------------

    public void startPeerSync(
            String peerUid,
            Runnable onChanged
    ) {
        if (peerUid == null || peerUid.trim().isEmpty()) {
            return;
        }

        ensureSignedIn(() -> {
            String myUid = getCurrentUid();

            if (myUid == null || myUid.equals(peerUid)) {
                return;
            }

            ListenerRegistration oldListener =
                    peerListeners.get(peerUid);

            if (oldListener != null) {
                oldListener.remove();
            }

            ListenerRegistration listener =
                    db.collection("users")
                            .document(peerUid)
                            .collection("events")
                            .addSnapshotListener((snapshot, error) -> {

                                if (error != null) {
                                    Log.e(
                                            TAG,
                                            "Peer event sync failed",
                                            error
                                    );
                                    return;
                                }

                                if (snapshot == null) {
                                    return;
                                }

                                ArrayList<CountdownEvent> events =
                                        snapshotToEvents(snapshot);

                                saveEventsForUser(peerUid, events);

                                if (onChanged != null) {
                                    onChanged.run();
                                }
                            });

            peerListeners.put(peerUid, listener);

        }, new SyncCallback() {

            @Override
            public void onChanged() {
            }

            @Override
            public void onError(String message) {
                Log.e(TAG, message);
            }
        });
    }

    // -----------------------------------------
    // ADD OWN EVENT
    // -----------------------------------------

    public void addEvent(CountdownEvent event) {
        String uid = getCurrentUid();

        if (uid == null || event == null) {
            return;
        }

        ArrayList<CountdownEvent> events = getEventsForUser(uid);

        events.add(event);
        saveEventsForUser(uid, events);

        db.collection("users")
                .document(uid)
                .collection("events")
                .document(event.getId())
                .set(eventToMap(event))
                .addOnFailureListener(error ->
                        Log.e(TAG, "Could not add event", error)
                );
    }

    // -----------------------------------------
    // UPDATE OWN EVENT
    // -----------------------------------------

    public void updateEvent(CountdownEvent updatedEvent) {
        String uid = getCurrentUid();

        if (uid == null || updatedEvent == null) {
            return;
        }

        ArrayList<CountdownEvent> events = getEventsForUser(uid);

        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).getId().equals(updatedEvent.getId())) {
                events.set(i, updatedEvent);
                break;
            }
        }

        saveEventsForUser(uid, events);

        db.collection("users")
                .document(uid)
                .collection("events")
                .document(updatedEvent.getId())
                .set(eventToMap(updatedEvent))
                .addOnFailureListener(error ->
                        Log.e(TAG, "Could not update event", error)
                );
    }

    // -----------------------------------------
    // DELETE OWN EVENT
    // -----------------------------------------

    public void deleteEvent(String eventId) {
        String uid = getCurrentUid();

        if (uid == null || eventId == null) {
            return;
        }

        ArrayList<CountdownEvent> events = getEventsForUser(uid);

        for (int i = events.size() - 1; i >= 0; i--) {
            if (events.get(i).getId().equals(eventId)) {
                events.remove(i);
            }
        }

        saveEventsForUser(uid, events);

        db.collection("users")
                .document(uid)
                .collection("events")
                .document(eventId)
                .delete()
                .addOnFailureListener(error ->
                        Log.e(TAG, "Could not delete event", error)
                );
    }

    // -----------------------------------------
    // MIGRATE OLD SHARED ROOM EVENTS
    // Each phone gets its own independent copy.
    // -----------------------------------------

    private void migrateOldRoomEvents(
            String uid,
            SyncCallback callback
    ) {
        String roomId = connectionPrefs.getString(
                OLD_ROOM_KEY,
                null
        );

        if (roomId == null || roomId.trim().isEmpty()) {
            callback.onChanged();
            return;
        }

        String marker = uid + "_" + roomId;

        if (migrationPrefs.getBoolean(marker, false)) {
            callback.onChanged();
            return;
        }

        db.collection("rooms")
                .document(roomId)
                .collection("events")
                .get()
                .addOnSuccessListener(snapshot -> {

                    LinkedHashMap<String, CountdownEvent> merged =
                            new LinkedHashMap<>();

                    for (CountdownEvent event :
                            readEvents(OLD_EVENTS_KEY)) {
                        merged.put(event.getId(), event);
                    }

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

                        CountdownEvent event =
                                documentToEvent(document);

                        merged.put(event.getId(), event);
                    }

                    ArrayList<CountdownEvent> events =
                            new ArrayList<>(merged.values());

                    saveEventsForUser(uid, events);

                    writeMigrationBatches(
                            uid,
                            events,
                            0,
                            marker,
                            callback
                    );

                })
                .addOnFailureListener(error -> {
                    Log.e(TAG, "Could not read old room events", error);
                    callback.onError(errorMessage(error));
                });
    }

    private void writeMigrationBatches(
            String uid,
            ArrayList<CountdownEvent> events,
            int startIndex,
            String marker,
            SyncCallback callback
    ) {
        if (startIndex >= events.size()) {
            migrationPrefs.edit()
                    .putBoolean(marker, true)
                    .apply();

            callback.onChanged();
            return;
        }

        int endIndex = Math.min(startIndex + 450, events.size());

        WriteBatch batch = db.batch();

        for (int i = startIndex; i < endIndex; i++) {
            CountdownEvent event = events.get(i);

            batch.set(
                    db.collection("users")
                            .document(uid)
                            .collection("events")
                            .document(event.getId()),
                    eventToMap(event)
            );
        }

        batch.commit()
                .addOnSuccessListener(result ->
                        writeMigrationBatches(
                                uid,
                                events,
                                endIndex,
                                marker,
                                callback
                        )
                )
                .addOnFailureListener(error -> {
                    Log.e(TAG, "Could not copy old events", error);
                    callback.onError(errorMessage(error));
                });
    }

    // -----------------------------------------
    // WIDGET SOURCE
    // -----------------------------------------

    public void setWidgetSourceUid(String sourceUid) {
        eventPrefs.edit()
                .putString(WIDGET_SOURCE_KEY, sourceUid)
                .apply();

        refreshWidget();
    }

    public String getWidgetSourceUid() {
        String savedSource = eventPrefs.getString(
                WIDGET_SOURCE_KEY,
                null
        );

        if (savedSource != null && !savedSource.trim().isEmpty()) {
            return savedSource;
        }

        return getCurrentUid();
    }

    public ArrayList<CountdownEvent> getWidgetEvents() {
        String sourceUid = getWidgetSourceUid();

        if (sourceUid == null) {
            return new ArrayList<>();
        }

        return getEventsForUser(sourceUid);
    }

    // -----------------------------------------
    // STOP LISTENERS
    // -----------------------------------------

    public void stopSync() {
        if (ownEventsListener != null) {
            ownEventsListener.remove();
            ownEventsListener = null;
        }

        for (ListenerRegistration listener :
                peerListeners.values()) {
            listener.remove();
        }

        peerListeners.clear();
    }
}
