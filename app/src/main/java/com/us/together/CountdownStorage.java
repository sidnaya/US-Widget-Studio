
package com.us.together;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class CountdownStorage {

    private static final String PREFS_NAME = "US_COUNTDOWNS";
    private static final String EVENTS_KEY = "saved_events";

    private static final String CONNECTION_PREFS = "US_CONNECTION";
    private static final String ROOM_KEY = "room_id";

    private final SharedPreferences prefs;
    private final Context context;

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    private String roomId = "";
    private ListenerRegistration listener;
    private boolean firstSnapshotReceived = false;

    public interface SyncCallback {
        void onChanged();
        void onError(String message);
    }

    public CountdownStorage(Context context) {

        this.context = context.getApplicationContext();

        prefs = this.context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
        );

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    // Read locally saved events
    public ArrayList<CountdownEvent> getEvents() {

        ArrayList<CountdownEvent> events = new ArrayList<>();

        String savedData = prefs.getString(EVENTS_KEY, "[]");

        try {
            JSONArray array = new JSONArray(savedData);

            for (int i = 0; i < array.length(); i++) {

                JSONObject item = array.getJSONObject(i);

                CountdownEvent event = new CountdownEvent(
                        item.optString("id"),
                        item.optString("title"),
                        item.optString("date"),
                        item.optString("note"),
                        item.optBoolean("selected", false)
                );

                events.add(event);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return events;
    }

    // Save events locally
    public void saveEvents(ArrayList<CountdownEvent> events) {

        JSONArray array = new JSONArray();

        try {

            for (CountdownEvent event : events) {

                JSONObject item = new JSONObject();

                item.put("id", event.getId());
                item.put("title", event.getTitle());
                item.put("date", event.getDate());
                item.put("note", event.getNote());
                item.put("selected", event.isSelected());

                array.put(item);
            }

            prefs.edit()
                    .putString(EVENTS_KEY, array.toString())
                    .apply();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Start real-time Firebase synchronization
    public void startSync(SyncCallback callback) {

        String savedRoom = context.getSharedPreferences(
                CONNECTION_PREFS,
                Context.MODE_PRIVATE
        ).getString(ROOM_KEY, "");

        if (savedRoom == null || savedRoom.trim().isEmpty()) {

            callback.onError(
                    "Connect both phones to a private room first."
            );

            return;
        }

        roomId = savedRoom;

        if (listener != null) {
            listener.remove();
            listener = null;
        }

        firstSnapshotReceived = false;

        if (auth.getCurrentUser() != null) {
            attachFirebaseListener(callback);
        } else {

            auth.signInAnonymously()
                    .addOnSuccessListener(result ->
                            attachFirebaseListener(callback))
                    .addOnFailureListener(error ->
                            callback.onError(
                                    "Firebase login failed: "
                                            + error.getMessage()
                            ));
        }
    }

    private void attachFirebaseListener(SyncCallback callback) {

        listener = db.collection("rooms")
                .document(roomId)
                .collection("events")
                .addSnapshotListener((snapshots, error) -> {

                    if (error != null) {

                        callback.onError(
                                "Event sync failed: " + error.getMessage()
                        );

                        return;
                    }

                    if (snapshots == null) {
                        return;
                    }

                    ArrayList<CountdownEvent> remoteEvents =
                            new ArrayList<>();

                    for (DocumentSnapshot document :
                            snapshots.getDocuments()) {

                        CountdownEvent event = new CountdownEvent(
                                document.getId(),
                                document.getString("title"),
                                document.getString("date"),
                                document.getString("note"),
                                Boolean.TRUE.equals(
                                        document.getBoolean("selected")
                                )
                        );

                        remoteEvents.add(event);
                    }

                    // On the first sync, keep existing local events too.
                    if (!firstSnapshotReceived) {

                        firstSnapshotReceived = true;

                        ArrayList<CountdownEvent> localEvents =
                                getEvents();

                        for (CountdownEvent localEvent : localEvents) {

                            boolean alreadyExists = false;

                            for (CountdownEvent remoteEvent :
                                    remoteEvents) {

                                if (remoteEvent.getId().equals(
                                        localEvent.getId())) {

                                    alreadyExists = true;
                                    break;
                                }
                            }

                            if (!alreadyExists) {

                                remoteEvents.add(localEvent);
                                uploadEvent(localEvent);
                            }
                        }
                    }

                    // Update this phone's local copy.
                    saveEvents(remoteEvents);

                    // Tell the screen and widget to refresh.
                    callback.onChanged();
                });
    }

    // Add event locally and upload it to Firebase.
    public void addEvent(CountdownEvent newEvent) {

        ArrayList<CountdownEvent> events = getEvents();

        events.add(newEvent);

        saveEvents(events);

        uploadEvent(newEvent);
    }

    // Update event locally and in Firebase.
    public void updateEvent(CountdownEvent updatedEvent) {

        ArrayList<CountdownEvent> events = getEvents();

        for (int i = 0; i < events.size(); i++) {

            if (events.get(i).getId().equals(updatedEvent.getId())) {

                events.set(i, updatedEvent);
                break;
            }
        }

        saveEvents(events);

        uploadEvent(updatedEvent);
    }

    // Delete event locally and in Firebase.
    public void deleteEvent(String eventId) {

        ArrayList<CountdownEvent> events = getEvents();

        for (int i = events.size() - 1; i >= 0; i--) {

            if (events.get(i).getId().equals(eventId)) {
                events.remove(i);
            }
        }

        saveEvents(events);

        if (!roomId.isEmpty() && auth.getCurrentUser() != null) {

            db.collection("rooms")
                    .document(roomId)
                    .collection("events")
                    .document(eventId)
                    .delete();
        }
    }

    // Upload one event to the shared Firebase room.
    private void uploadEvent(CountdownEvent event) {

        if (roomId.isEmpty() || auth.getCurrentUser() == null) {
            return;
        }

        Map<String, Object> data = new HashMap<>();

        data.put("title", event.getTitle());
        data.put("date", event.getDate());
        data.put("note", event.getNote());
        data.put("selected", event.isSelected());

        db.collection("rooms")
                .document(roomId)
                .collection("events")
                .document(event.getId())
                .set(data);
    }

    // Stop listening when the countdown screen closes.
    public void stopSync() {

        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }
}
