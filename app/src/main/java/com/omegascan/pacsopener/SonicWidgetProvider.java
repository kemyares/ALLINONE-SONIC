package com.omegascan.pacsopener;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.widget.RemoteViews;

public class SonicWidgetProvider extends AppWidgetProvider {

    static int getWidgetBackgroundRes(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String mode = prefs.getString("set_theme_mode", "glass");
        return "amoled".equals(mode) ? R.drawable.widget_glass_amoled_bg : R.drawable.widget_glass_bg;
    }

    static PendingIntent makeActionIntent(Context context, String action, int requestCode) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        Intent intent = new Intent(context, MainActivity.class);
        intent.putExtra("widget_action", action);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(context, requestCode, intent, flags);
    }

    public static void refreshAllWidgets(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        Class<?>[] providers = {
                SonicWidgetProvider.class,
                SonicActionsWidgetProvider.class,
                SonicLastCaseWidgetProvider.class
        };
        for (Class<?> cls : providers) {
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, cls));
            if (ids != null && ids.length > 0) {
                Intent update = new Intent(context, cls);
                update.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
                update.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
                context.sendBroadcast(update);
            }
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        int bgRes = getWidgetBackgroundRes(context);
        for (int appWidgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_sonic);
            views.setInt(R.id.widget_root, "setBackgroundResource", bgRes);
            views.setOnClickPendingIntent(R.id.widget_search_bar, makeActionIntent(context, "focus_search", 101));
            views.setOnClickPendingIntent(R.id.widget_btn_camera, makeActionIntent(context, "camera_ocr", 103));
            views.setOnClickPendingIntent(R.id.widget_btn_share, makeActionIntent(context, "paste_share", 104));
            views.setOnClickPendingIntent(R.id.widget_btn_today, makeActionIntent(context, "open_today", 102));
            appWidgetManager.updateAppWidget(appWidgetId, views);
        }
    }
}
