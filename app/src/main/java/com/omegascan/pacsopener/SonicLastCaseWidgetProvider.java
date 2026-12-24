package com.omegascan.pacsopener;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

public class SonicLastCaseWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String name = prefs.getString("last_patient_name", "").trim();
        String id = prefs.getString("last_patient_id", "").trim();
        String fallbackTitle = prefs.getString("last_opened_title", "").trim();

        String displayName = !name.isEmpty() ? name : (!fallbackTitle.isEmpty() ? fallbackTitle : "لا يوجد فحص حديث");
        String displayId = !id.isEmpty() ? "ID: " + id : "اضغط لفتح التطبيق";
        int bgRes = SonicWidgetProvider.getWidgetBackgroundRes(context);

        for (int appWidgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_sonic_last_case);
            views.setInt(R.id.widget_last_root, "setBackgroundResource", bgRes);
            views.setTextViewText(R.id.wl_tv_name, displayName);
            views.setTextViewText(R.id.wl_tv_id, displayId);
            views.setOnClickPendingIntent(R.id.widget_last_root, SonicWidgetProvider.makeActionIntent(context, "open_last", 301));
            views.setOnClickPendingIntent(R.id.wl_btn_open, SonicWidgetProvider.makeActionIntent(context, "open_last", 302));
            views.setOnClickPendingIntent(R.id.wl_btn_today, SonicWidgetProvider.makeActionIntent(context, "open_today", 303));
            appWidgetManager.updateAppWidget(appWidgetId, views);
        }
    }
}
