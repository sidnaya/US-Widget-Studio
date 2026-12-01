
package com.us.together;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class USClockWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(
            Context context,
            AppWidgetManager appWidgetManager,
            int[] appWidgetIds) {

        SimpleDateFormat dateFormat =
                new SimpleDateFormat(
                        "EEEE, dd MMMM",
                        Locale.getDefault()
                );

        String currentDate =
                dateFormat.format(new Date());

        for (int widgetId : appWidgetIds) {

            RemoteViews views = new RemoteViews(
                    context.getPackageName(),
                    R.layout.widget_clock
            );

            views.setTextViewText(
                    R.id.widget_date,
                    currentDate
            );

            appWidgetManager.updateAppWidget(
                    widgetId,
                    views
            );
        }
    }
}
