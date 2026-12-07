
package com.us.together;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

public class CountdownWidgetProvider extends AppWidgetProvider {

    @Override
    public void onEnabled(Context context) {
        super.onEnabled(context);

        // Start automatic background syncing when the first widget is added.
        WidgetSyncWorker.schedule(context);
    }

    @Override
    public void onUpdate(
            Context context,
            AppWidgetManager manager,
            int[] appWidgetIds) {

        // Make sure background syncing is scheduled.
        WidgetSyncWorker.schedule(context);

        for (int widgetId : appWidgetIds) {
            updateWidget(context, manager, widgetId);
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

        ArrayList<CountdownEvent> events = storage.getWidgetEvents();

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

        } else {
            views.setTextViewText(
                    R.id.countdown_title,
                    selectedEvent.getTitle()
            );

            views.setTextViewText(
                    R.id.countdown_days,
                    getDaysText(selectedEvent.getDate())
            );
        }

        Intent intent = new Intent(
                context,
                CountdownNotePopupActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                widgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                PendingIntent.FLAG_IMMUTABLE
        );

        views.setOnClickPendingIntent(
                R.id.countdown_widget_root,
                pendingIntent
        );

        manager.updateAppWidget(widgetId, views);
    }

    private static String getDaysText(String date) {
        try {
            LocalDate eventDate = LocalDate.parse(date);
            LocalDate today = LocalDate.now();

            long days = ChronoUnit.DAYS.between(today, eventDate);

            if (days > 1) return days + " days left";
            if (days == 1) return "1 day left";
            if (days == 0) return "Today!";
            if (days == -1) return "1 day ago";

            return Math.abs(days) + " days ago";

        } catch (Exception e) {
            return "Date unavailable";
        }
    }
}
