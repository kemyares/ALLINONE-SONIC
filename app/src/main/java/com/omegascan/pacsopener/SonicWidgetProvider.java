package com.omegascan.pacsopener;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

public class SonicWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        for (int appWidgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_sonic);

            Intent searchIntent = new Intent(context, MainActivity.class);
            searchIntent.putExtra("widget_action", "focus_search");
            searchIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent searchPi = PendingIntent.getActivity(context, 101, searchIntent, flags);
            views.setOnClickPendingIntent(R.id.widget_search_bar, searchPi);

            Intent todayIntent = new Intent(context, MainActivity.class);
            todayIntent.putExtra("widget_action", "open_today");
            todayIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent todayPi = PendingIntent.getActivity(context, 102, todayIntent, flags);
            views.setOnClickPendingIntent(R.id.widget_btn_today, todayPi);

            appWidgetManager.updateAppWidget(appWidgetId, views);
        }
    }
}
