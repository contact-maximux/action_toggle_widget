
package com.notepad.actiontoggle;
import android.content.res.Resources;
import android.os.Build;
import android.util.TypedValue;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.location.LocationManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.os.Build;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.util.TypedValue;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ToggleWidgetProvider extends AppWidgetProvider {

    static final String ACTION_UPDATE =
            "com.notepad.actiontoggle.UPDATE";

    static final String PREFS = "widget_preferences";
    static final String ORDER = "icon_order";
    static final String SIZE = "icon_size";
    static final String FLASH_STATE = "flash_state";
    static final String CALENDAR_POSITION = "calendar_position";

    static final String[] IDS = {
            "brightness", "flashlight", "bluetooth",
            "mobile_data", "location"
    };

    @Override
    public void onUpdate(Context context,
                         AppWidgetManager manager,
                         int[] ids) {

        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);

        if (ACTION_UPDATE.equals(intent.getAction())
                || Intent.ACTION_DATE_CHANGED.equals(intent.getAction())
                || Intent.ACTION_TIME_CHANGED.equals(intent.getAction())
                || Intent.ACTION_TIMEZONE_CHANGED.equals(intent.getAction())) {

            updateAll(context);
        }
    }

    static void updateAll(Context context) {

        AppWidgetManager manager =
                AppWidgetManager.getInstance(context);

        int[] ids = manager.getAppWidgetIds(
                new ComponentName(context, ToggleWidgetProvider.class));

        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    static void updateWidget(Context context,
                             AppWidgetManager manager,
                             int widgetId) {

        RemoteViews root =
                new RemoteViews(context.getPackageName(), R.layout.widget);

        android.content.SharedPreferences prefs =
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        root.removeAllViews(R.id.widget_calendar_top);
        root.removeAllViews(R.id.widget_calendar_bottom);
        root.removeAllViews(R.id.widget_controls);

        RemoteViews calendar = buildCalendar(context);

        String position = prefs.getString(
                CALENDAR_POSITION, "above");

        if ("below".equals(position)) {
            root.addView(R.id.widget_calendar_bottom, calendar);
        } else {
            root.addView(R.id.widget_calendar_top, calendar);
        }

        List<String> order =
                readOrder(prefs.getString(ORDER, ""));

        int size = Math.max(20,
                Math.min(48, prefs.getInt(SIZE, 32)));

        for (int index = 0; index < order.size(); index++) {

            String key = order.get(index);

            RemoteViews item = new RemoteViews(
                    context.getPackageName(),
                    R.layout.widget_toggle_item);

            item.setImageViewResource(
                    R.id.toggle_icon, iconFor(key));

            boolean enabled = isEnabled(context, key);

            item.setInt(
        R.id.toggle_icon,
        "setColorFilter",
        enabled
                ? getMaterialYouColor(context)
                : Color.rgb(225, 225, 225)
);
            item.setInt(
                    R.id.toggle_icon,
                    "setMaxHeight", size);

            item.setInt(
                    R.id.toggle_icon,
                    "setMaxWidth", size);

            item.setContentDescription(
                    R.id.toggle_icon,
                    labelFor(key) + (enabled ? " on" : " off"));

            Intent click = new Intent(
                    context, ControlActivity.class);

            click.putExtra(
                    ControlActivity.EXTRA_CONTROL, key);

            PendingIntent pending = PendingIntent.getActivity(
                    context,
                    100 + index,
                    click,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);

            item.setOnClickPendingIntent(
                    R.id.toggle_icon, pending);

            root.addView(R.id.widget_controls, item);
        }

        manager.updateAppWidget(widgetId, root);
    }
        private static int getSecondaryColor(Context context) {
    TypedValue value = new TypedValue();

    // Try Android system accent color
    int attr = android.R.attr.colorAccent;

    if (context.getTheme().resolveAttribute(attr, value, true)) {
        return value.data;
    }


    return Color.rgb(76, 175, 80);
}
private static int getMaterialYouColor(Context context) {

    // Material You dynamic colors require Android 12+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

        Resources systemResources = Resources.getSystem();

        // Accent palette 2 = Material You secondary palette
        int colorId = systemResources.getIdentifier(
                "system_accent2_600",
                "color",
                "android"
        );

        if (colorId != 0) {
            try {
                return systemResources.getColor(colorId);
            } catch (Resources.NotFoundException ignored) {
                // Use fallback below
            }
        }
    }

    // Fallback to the app theme's accent color
    TypedValue value = new TypedValue();

    if (context.getTheme().resolveAttribute(
            android.R.attr.colorAccent, value, true)) {
        return value.data;
    }

    return Color.rgb(76, 175, 80);
}
    // Read colorTertiary from the app theme without
    // importing the Material Components library.
    private static int getTertiaryColor(Context context) {

        int fallbackColor = Color.rgb(103, 80, 164);

        int attrId = context.getResources().getIdentifier(
                "colorTertiary",
                "attr",
                context.getPackageName());

        if (attrId == 0) {
            return fallbackColor;
        }

        TypedValue value = new TypedValue();

        if (!context.getTheme().resolveAttribute(
                attrId, value, true)) {
            return fallbackColor;
        }

        if (value.resourceId != 0) {
            if (Build.VERSION.SDK_INT >= 23) {
                return context.getColor(value.resourceId);
            } else {
                return context.getResources().getColor(
                        value.resourceId);
            }
        }

        return value.data;
    }

    // Creates two rows of seven dates, starting Monday.
    private static RemoteViews buildCalendar(Context context) {

        RemoteViews calendar = new RemoteViews(
                context.getPackageName(),
                R.layout.widget_calendar);

        int tertiaryColor = getTertiaryColor(context);
        int secondaryColor = getMaterialYouColor(context);
        Calendar start = Calendar.getInstance();

        int day = start.get(Calendar.DAY_OF_WEEK);
        int difference = (day + 5) % 7;

        start.add(Calendar.DAY_OF_MONTH, -difference);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        Calendar today = Calendar.getInstance();

        SimpleDateFormat weekdayFormat =
                new SimpleDateFormat("EEE", Locale.getDefault());

        for (int i = 0; i < 14; i++) {

            Calendar date = (Calendar) start.clone();
            date.add(Calendar.DAY_OF_MONTH, i);

            RemoteViews dayView = new RemoteViews(
                    context.getPackageName(),
                    R.layout.widget_calendar_days);

            String weekday = weekdayFormat.format(date.getTime())
                    .toUpperCase(Locale.getDefault());

            dayView.setTextViewText(
                    R.id.calendar_weekday, weekday);

            dayView.setTextViewText(
                    R.id.calendar_date,
                    String.valueOf(date.get(Calendar.DAY_OF_MONTH)));

            // All weekday and date text is white.
            dayView.setTextColor(
                    R.id.calendar_weekday, Color.WHITE);

            dayView.setTextColor(
                    R.id.calendar_date, Color.WHITE);

            boolean isToday =
                    date.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                    && date.get(Calendar.DAY_OF_YEAR)
                    == today.get(Calendar.DAY_OF_YEAR);

            // Highlight today's date.
        //     dayView.setInt(
        //             R.id.calendar_date,
        //             "setBackgroundColor",
        //             isToday ? tertiaryColor : Color.TRANSPARENT);
                dayView.setTextColor(R.id.calendar_weekday, Color.WHITE);
dayView.setTextColor(R.id.calendar_date, Color.WHITE);

dayView.setInt(
        R.id.calendar_date,
        "setBackgroundColor",
        isToday ? secondaryColor : Color.TRANSPARENT
);
            int row = i < 7
                    ? R.id.calendar_row_one
                    : R.id.calendar_row_two;

            calendar.addView(row, dayView);
        }

        return calendar;
    }

    private static List<String> readOrder(String saved) {

        List<String> result = new ArrayList<>();

        if (!saved.isEmpty()) {
            for (String id : saved.split(",")) {
                if (Arrays.asList(IDS).contains(id)
                        && !result.contains(id)) {
                    result.add(id);
                }
            }
        }

        for (String id : IDS) {
            if (!result.contains(id)) {
                result.add(id);
            }
        }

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

                case "brightness":
                    return Settings.System.getInt(
                            context.getContentResolver(),
                            Settings.System.SCREEN_BRIGHTNESS_MODE)
                            == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;

                case "flashlight":
                    return context.getSharedPreferences(
                            PREFS, Context.MODE_PRIVATE)
                            .getBoolean(FLASH_STATE, false);

                case "bluetooth": {
                    BluetoothManager manager =
                            (BluetoothManager) context.getSystemService(
                                    Context.BLUETOOTH_SERVICE);

                    BluetoothAdapter adapter =
                            manager == null ? null : manager.getAdapter();

                    return adapter != null && adapter.isEnabled();
                }

                case "location": {
                    LocationManager location =
                            (LocationManager) context.getSystemService(
                                    Context.LOCATION_SERVICE);

                    return location != null && location.isLocationEnabled();
                }

                case "mobile_data": {
                    if (Build.VERSION.SDK_INT >= 26) {
                        TelephonyManager telephony =
                                (TelephonyManager) context.getSystemService(
                                        Context.TELEPHONY_SERVICE);

                        return telephony != null
                                && telephony.isDataEnabled();
                    }
                }
            }
        } catch (Exception ignored) { }

        return false;
    }
}
