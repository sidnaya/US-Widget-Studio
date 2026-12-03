
package com.us.together;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

public class CountdownStorage {

    private static final String PREFS_NAME = "US_COUNTDOWNS";
    private static final String EVENTS_KEY = "saved_events";

    private final SharedPreferences prefs;

    public CountdownStorage(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // Get all saved countdown events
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

    // Save all countdown events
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

    // Add a new event
    public void addEvent(CountdownEvent newEvent) {
        ArrayList<CountdownEvent> events = getEvents();
        events.add(newEvent);
        saveEvents(events);
    }

    // Update an existing event
    public void updateEvent(CountdownEvent updatedEvent) {
        ArrayList<CountdownEvent> events = getEvents();

        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).getId().equals(updatedEvent.getId())) {
                events.set(i, updatedEvent);
                break;
            }
        }

        saveEvents(events);
    }

    // Delete an event
    public void deleteEvent(String eventId) {
        ArrayList<CountdownEvent> events = getEvents();

        for (int i = events.size() - 1; i >= 0; i--) {
            if (events.get(i).getId().equals(eventId)) {
                events.remove(i);
            }
        }

        saveEvents(events);
    }
}
