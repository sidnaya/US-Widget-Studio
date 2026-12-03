
package com.us.together;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

public class CountdownWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(
            Context context,
            AppWidgetManager appWidgetManager,
            int[] appWidgetIds) {

        for (int widgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId);
        }
    }

    public static void updateWidget(
            Context context,
            AppWidgetManager manager,
            int widgetId) {

        RemoteViews views = new RemoteViews(
                context.getPackageName(),
                R.layout.widget_countdown
        );

        CountdownStorage storage = new CountdownStorage(context);

        ArrayList<CountdownEvent> events = storage.getEvents();

        CountdownEvent selectedEvent = null;

        for (CountdownEvent event : events) {
            if (event.isSelected()) {
                selectedEvent = event;
                break;
            }
        }

        if (selectedEvent == null) {

            views.setTextViewText(
                    R.id.countdown_title,
                    "No Event Selected"
            );

            views.setTextViewText(
                    R.id.countdown_days,
                    "Select an event"
            );

            views.setTextViewText(
                    R.id.countdown_date,
                    "Open US Together"
            );

            views.setTextViewText(
                    R.id.countdown_note,
                    "Choose an event in Countdown Manager."
            );

        } else {

            views.setTextViewText(
                    R.id.countdown_title,
                    selectedEvent.getTitle()
            );

            views.setTextViewText(
                    R.id.countdown_days,
                    getDaysText(selectedEvent.getDate())
            );

            views.setTextViewText(
                    R.id.countdown_date,
                    formatDate(selectedEvent.getDate())
            );

            String note = selectedEvent.getNote();

            if (note == null || note.trim().isEmpty()) {
                note = "A moment worth remembering ❤️";
            }

            views.setTextViewText(
                    R.id.countdown_note,
                    note
            );
        }

        manager.updateAppWidget(widgetId, views);
    }

    private static String getDaysText(String date) {

        try {
            LocalDate eventDate = LocalDate.parse(date);
            LocalDate today = LocalDate.now();

            long days = ChronoUnit.DAYS.between(
                    today, eventDate
            );

            if (days > 1) {
                return days + " days left";
            } else if (days == 1) {
                return "1 day left";
            } else if (days == 0) {
                return "Today!";
            } else if (days == -1) {
                return "1 day ago";
            } else {
                return Math.abs(days) + " days ago";
            }

        } catch (Exception e) {
            return "Date unavailable";
        }
    }

    private static String formatDate(String date) {

        try {
            return LocalDate.parse(date).format(
                    DateTimeFormatter.ofPattern(
                            "dd MMMM yyyy",
                            Locale.getDefault()
                    )
            );
        } catch (Exception e) {
            return date;
        }
    }
}
