package com.omegascan.pacsopener;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

public class SonicActionsWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        int bgRes = SonicWidgetProvider.getWidgetBackgroundRes(context);
        for (int appWidgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_sonic_actions);
            views.setInt(R.id.widget_actions_root, "setBackgroundResource", bgRes);
            views.setOnClickPendingIntent(R.id.wa_btn_paste_viewer, SonicWidgetProvider.makeActionIntent(context, "paste_viewer", 201));
            views.setOnClickPendingIntent(R.id.wa_btn_paste_share, SonicWidgetProvider.makeActionIntent(context, "paste_share", 202));
            views.setOnClickPendingIntent(R.id.wa_btn_camera, SonicWidgetProvider.makeActionIntent(context, "camera_ocr", 203));
            views.setOnClickPendingIntent(R.id.wa_btn_history, SonicWidgetProvider.makeActionIntent(context, "open_history", 204));
            views.setOnClickPendingIntent(R.id.wa_btn_today, SonicWidgetProvider.makeActionIntent(context, "open_today", 205));
            views.setOnClickPendingIntent(R.id.wa_btn_ct, SonicWidgetProvider.makeActionIntent(context, "open_ct", 206));
            views.setOnClickPendingIntent(R.id.wa_btn_mr, SonicWidgetProvider.makeActionIntent(context, "open_mr", 207));
            views.setOnClickPendingIntent(R.id.wa_btn_cr, SonicWidgetProvider.makeActionIntent(context, "open_cr", 208));
            appWidgetManager.updateAppWidget(appWidgetId, views);
        }
    }
}
