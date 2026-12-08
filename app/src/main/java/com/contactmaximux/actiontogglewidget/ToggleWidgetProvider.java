package com.notepad.actiontoggle;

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
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ToggleWidgetProvider extends AppWidgetProvider {

    static final String ACTION_UPDATE = "com.notepad.actiontoggle.UPDATE";

    static final String PREFS = "widget_preferences";
    static final String ORDER = "icon_order";
    static final String SIZE = "icon_size";
    static final String FLASH_STATE = "flash_state";
    static final String CALENDAR_POSITION = "calendar_position";
    static final String DISPLAY_MODE = "display_mode";
    static final String MONTHLY_BACKGROUND = "monthly_background";
    static final String BACKGROUND_TRANSPARENCY = "background_transparency";

    private static final int TODAY_COLOR = Color.rgb(255, 23, 68);

    static final String[] IDS = {
            "brightness", "flashlight", "bluetooth",
            "mobile_data", "location"
    };

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);

        if (intent == null) return;
        String action = intent.getAction();

        if (ACTION_UPDATE.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            updateAll(context);
        }
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(
                new ComponentName(context, ToggleWidgetProvider.class));

        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    static void updateWidget(Context context,
                             AppWidgetManager manager,
                             int widgetId) {

        RemoteViews root = new RemoteViews(
                context.getPackageName(), R.layout.widget);

        android.content.SharedPreferences prefs =
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        root.removeAllViews(R.id.widget_calendar_top);
        root.removeAllViews(R.id.widget_calendar_bottom);
        root.removeAllViews(R.id.widget_controls);

        String displayMode = prefs.getString(DISPLAY_MODE, "both");
        boolean showCalendar = !"actions".equals(displayMode);
        boolean showActions = !"calendar".equals(displayMode);

        if (showCalendar) {
            RemoteViews calendar = buildCalendar(context, prefs);
            String position = prefs.getString(CALENDAR_POSITION, "above");

            if ("below".equals(position) && showActions) {
                root.addView(R.id.widget_calendar_bottom, calendar);
            } else {
                root.addView(R.id.widget_calendar_top, calendar);
            }
        }

        if (showActions) {
            List<String> order = readOrder(prefs.getString(ORDER, ""));

            int size = Math.max(20,
                    Math.min(48, prefs.getInt(SIZE, 32)));

            for (int index = 0; index < order.size(); index++) {
                String key = order.get(index);

                RemoteViews item = new RemoteViews(
                        context.getPackageName(),
                        R.layout.widget_toggle_item);

                item.setImageViewResource(R.id.toggle_icon, iconFor(key));

                boolean enabled = isEnabled(context, key);
                item.setInt(
                        R.id.toggle_icon,
                        "setColorFilter",
                        enabled ? Color.rgb(76, 175, 80)
                                : Color.rgb(225, 225, 225));

                item.setInt(R.id.toggle_icon, "setMaxHeight", size);
                item.setInt(R.id.toggle_icon, "setMaxWidth", size);
                item.setContentDescription(
                        R.id.toggle_icon,
                        labelFor(key) + (enabled ? " on" : " off"));

                Intent click = new Intent(context, ControlActivity.class);
                click.putExtra(ControlActivity.EXTRA_CONTROL, key);

                PendingIntent pending = PendingIntent.getActivity(
                        context,
                        100 + index,
                        click,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE);

                item.setOnClickPendingIntent(R.id.toggle_icon, pending);
                root.addView(R.id.widget_controls, item);
            }
        }

        manager.updateAppWidget(widgetId, root);
    }

    private static RemoteViews buildCalendar(
            Context context,
            android.content.SharedPreferences prefs) {

        RemoteViews calendar = new RemoteViews(
                context.getPackageName(), R.layout.widget_calendar);

        boolean useMonthlyBackground =
                prefs.getBoolean(MONTHLY_BACKGROUND, false);

        int transparency = Math.max(0, Math.min(100,
                prefs.getInt(BACKGROUND_TRANSPARENCY, 25)));

        if (useMonthlyBackground) {
            Calendar now = Calendar.getInstance();
            int backgroundId = monthlyBackgroundFor(
                    now.get(Calendar.MONTH));

            calendar.setImageViewResource(
                    R.id.calendar_background, backgroundId);
            calendar.setInt(
                    R.id.calendar_background,
                    "setImageAlpha",
                    Math.round(255f * (100 - transparency) / 100f));
            calendar.setViewVisibility(
                    R.id.calendar_background, android.view.View.VISIBLE);
        } else {
            calendar.setViewVisibility(
                    R.id.calendar_background, android.view.View.GONE);
        }

        String[] weekdays = {"MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"};

        for (String weekday : weekdays) {
            RemoteViews weekdayView = new RemoteViews(
                    context.getPackageName(),
                    R.layout.widget_calendar_weekday);
            weekdayView.setTextViewText(R.id.calendar_weekday, weekday);
            weekdayView.setTextColor(R.id.calendar_weekday, Color.WHITE);
            calendar.addView(R.id.calendar_weekdays, weekdayView);
        }

        Calendar start = Calendar.getInstance();
        int dayOfWeek = start.get(Calendar.DAY_OF_WEEK);
        int difference = (dayOfWeek + 5) % 7;

        start.add(Calendar.DAY_OF_MONTH, -difference);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        Calendar today = Calendar.getInstance();

        for (int i = 0; i < 14; i++) {
            Calendar date = (Calendar) start.clone();
            date.add(Calendar.DAY_OF_MONTH, i);

            RemoteViews dayView = new RemoteViews(
                    context.getPackageName(),
                    R.layout.widget_calendar_days);

            dayView.setTextViewText(
                    R.id.calendar_date,
                    String.valueOf(date.get(Calendar.DAY_OF_MONTH)));
            dayView.setTextColor(R.id.calendar_date, Color.WHITE);

            boolean isToday =
                    date.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                    && date.get(Calendar.DAY_OF_YEAR)
                    == today.get(Calendar.DAY_OF_YEAR);

            if (isToday) {
                dayView.setInt(
                        R.id.calendar_date,
                        "setBackgroundResource",
                        R.drawable.calendar_today_bg);
            }

            int row = i < 7
                    ? R.id.calendar_row_one
                    : R.id.calendar_row_two;

            calendar.addView(row, dayView);
        }

        return calendar;
    }

    private static int monthlyBackgroundFor(int month) {
        switch (month) {
            case Calendar.JANUARY: return R.drawable.month_bg_01;
            case Calendar.FEBRUARY: return R.drawable.month_bg_02;
            case Calendar.MARCH: return R.drawable.month_bg_03;
            case Calendar.APRIL: return R.drawable.month_bg_04;
            case Calendar.MAY: return R.drawable.month_bg_05;
            case Calendar.JUNE: return R.drawable.month_bg_06;
            case Calendar.JULY: return R.drawable.month_bg_07;
            case Calendar.AUGUST: return R.drawable.month_bg_08;
            case Calendar.SEPTEMBER: return R.drawable.month_bg_09;
            case Calendar.OCTOBER: return R.drawable.month_bg_10;
            case Calendar.NOVEMBER: return R.drawable.month_bg_11;
            default: return R.drawable.month_bg_12;
        }
    }

    private static List<String> readOrder(String saved) {
        List<String> result = new ArrayList<>();

        if (saved != null && !saved.isEmpty()) {
            for (String id : saved.split(",")) {
                if (Arrays.asList(IDS).contains(id)
                        && !result.contains(id)) {
                    result.add(id);
                }
            }
        }

        for (String id : IDS) {
            if (!result.contains(id)) result.add(id);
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
                        return telephony != null && telephony.isDataEnabled();
                    }
                }
            }
        } catch (Exception ignored) { }

        return false;
    }
}
