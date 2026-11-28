package com.notepad.actiontoggle;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Color;
import android.location.LocationManager;
import android.os.Build;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.Manifest;
import android.content.pm.PackageManager;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ToggleWidgetProvider extends AppWidgetProvider {
    static final String ACTION_UPDATE = "com.notepad.actiontoggle.UPDATE";
    static final String PREFS = "widget_preferences";
    static final String ORDER = "icon_order";
    static final String SIZE = "icon_size";
    static final String FLASH_STATE = "flash_state";
    static final String[] IDS = {"bluetooth", "mobile_data", "location", "flashlight", "brightness"};

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) updateWidget(context, manager, id);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_UPDATE.equals(intent.getAction())) updateAll(context);
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ToggleWidgetProvider.class));
        for (int id : ids) updateWidget(context, manager, id);
    }

    static void updateWidget(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget);
        row.removeAllViews(R.id.widget_controls);
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        List<String> order = readOrder(prefs.getString(ORDER, ""));
        int size = Math.max(20, Math.min(48, prefs.getInt(SIZE, 36)));
        int tertiaryColor = getDynamicTertiaryColor(context);
        for (int index = 0; index < order.size(); index++) {
            String key = order.get(index);
            boolean enabled = isEnabled(context, key);
            RemoteViews item = new RemoteViews(context.getPackageName(), R.layout.widget_toggle_item);
            item.setImageViewResource(R.id.toggle_icon, iconFor(key));
            item.setInt(R.id.toggle_icon, "setBackgroundColor", Color.TRANSPARENT);
            item.setInt(R.id.toggle_icon, "setColorFilter", enabled ? tertiaryColor : Color.rgb(225, 225, 225));
            item.setInt(R.id.toggle_icon, "setMaxHeight", size);
            item.setInt(R.id.toggle_icon, "setMaxWidth", size);
            item.setContentDescription(R.id.toggle_icon, labelFor(key) + (enabled ? " on" : " off"));
            Intent click = new Intent(context, ControlActivity.class).putExtra(ControlActivity.EXTRA_CONTROL, key);
            PendingIntent pending = PendingIntent.getActivity(context, 100 + index, click,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            item.setOnClickPendingIntent(R.id.toggle_icon, pending);
            row.addView(R.id.widget_controls, item);
        }
        manager.updateAppWidget(widgetId, row);
    }

    private static int getDynamicTertiaryColor(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Resources resources = context.getResources();
            int colorId = resources.getIdentifier("system_accent3_600", "color", "android");
            if (colorId != 0) {
                try {
                    return resources.getColor(colorId, context.getTheme());
                } catch (Resources.NotFoundException ignored) { }
            }
        }
        return Color.rgb(76, 175, 80);
    }

    private static List<String> readOrder(String saved) {
        List<String> result = new ArrayList<>();
        if (!saved.isEmpty()) for (String id : saved.split(",")) if (Arrays.asList(IDS).contains(id) && !result.contains(id)) result.add(id);
        for (String id : IDS) if (!result.contains(id)) result.add(id);
        return result;
    }

    static String labelFor(String id) {
        switch (id) {
            case "brightness": return "Auto brightness";
            case "flashlight": return "Flashlight";
            case "bluetooth": return "Bluetooth";
            case "mobile_data": return "Mobile data";
            default: return "Location";
        }
    }

    private static int iconFor(String id) {
        switch (id) {
            case "brightness": return R.drawable.ic_brightness;
            case "flashlight": return R.drawable.ic_flashlight;
            case "bluetooth": return R.drawable.ic_bluetooth;
            case "mobile_data": return R.drawable.ic_mobile_data;
            default: return R.drawable.ic_location;
        }
    }

    static boolean isEnabled(Context context, String id) {
        try {
            switch (id) {
                case "brightness": return Settings.System.getInt(context.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
                case "flashlight": return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(FLASH_STATE, false);
                case "bluetooth": {
                    BluetoothManager manager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
                    BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
                    return adapter != null && adapter.isEnabled();
                }
                case "location": {
                    LocationManager location = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
                    return location != null && location.isLocationEnabled();
                }
                case "mobile_data": {
                    if (Build.VERSION.SDK_INT >= 26
                            && context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                        TelephonyManager telephony = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
                        return telephony != null && telephony.isDataEnabled();
                    }
                    return false;
                }
            }
        } catch (Exception ignored) { }
        return false;
    }
}
