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
    static final String SHOW_CALENDAR = "show_calendar";
    static final String SHOW_CONTROLS = "show_controls";
    static final String SHOW_AGENDA = "show_agenda";
    static final String SECTION_ORDER = "section_order";
    static final String AGENDA_DAYS = "agenda_days";
    static final String REFRESH_HOURS = "refresh_hours";
    static final String HIDDEN_EVENTS = "hidden_events";
    static final String MARKER_SHAPE = "marker_shape";
    static final String MARKER_POSITION = "marker_position";
    static final String AGENDA_FONT_SIZE = "agenda_font_size";
    static final String AGENDA_FONT_COLOR = "agenda_font_color";
    static final String AGENDA_FONT_FACE = "agenda_font_face";
    static final String AGENDA_SHADOW = "agenda_shadow";
    static final String AGENDA_LINE_SPACING = "agenda_line_spacing";
    static final String CAPITALIZE_ITEMS = "capitalize_items";
    static final String CHECK_POSITION = "check_position";
    static final String CALENDAR_EVENT_COLOR = "calendar_event_color";
    static final String TRANSPARENT_BACKGROUND = "transparent_background";

    private static final int TODAY_COLOR = Color.rgb(255, 23, 68);

    static final String[] IDS = {
            "brightness", "flashlight", "bluetooth",
            "mobile_data", "location"
    };

    @Override public void onEnabled(Context context) { scheduleRefresh(context); }
    @Override public void onDisabled(Context context) { cancelRefresh(context); }

    static void scheduleRefresh(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int hours = readIntPreference(prefs, REFRESH_HOURS, 6);
        long interval = Math.max(1, Math.min(24, hours)) * 60L * 60L * 1000L;
        android.app.AlarmManager alarm = (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, AgendaRefreshReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(context, 8801, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (alarm != null) alarm.setInexactRepeating(android.app.AlarmManager.ELAPSED_REALTIME,
                android.os.SystemClock.elapsedRealtime() + interval, interval, pi);
    }
    static void cancelRefresh(Context context) {
        android.app.AlarmManager alarm = (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = PendingIntent.getBroadcast(context, 8801,
                new Intent(context, AgendaRefreshReceiver.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (alarm != null) alarm.cancel(pi);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        scheduleRefresh(context);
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

    static void updateWidget(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews root = new RemoteViews(context.getPackageName(), R.layout.widget);
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        root.removeAllViews(R.id.widget_sections);

        boolean showCalendar = prefs.getBoolean(SHOW_CALENDAR,
                !"actions".equals(prefs.getString(DISPLAY_MODE, "both")));
        boolean showControls = prefs.getBoolean(SHOW_CONTROLS,
                !"calendar".equals(prefs.getString(DISPLAY_MODE, "both")));
        boolean showAgenda = prefs.getBoolean(SHOW_AGENDA, true);
        String order = prefs.getString(SECTION_ORDER, "calendar,controls,agenda");
        for (String section : order.split(",")) {
            if ("calendar".equals(section) && showCalendar) {
                root.addView(R.id.widget_sections, buildCalendar(context, prefs));
                addSpacer(root, context, prefs.getInt("margin_calendar", 6));
            } else if ("controls".equals(section) && showControls) {
                root.addView(R.id.widget_sections, buildControls(context, prefs));
                addSpacer(root, context, prefs.getInt("margin_controls", 6));
            } else if ("agenda".equals(section) && showAgenda) {
                root.addView(R.id.widget_sections, buildAgenda(context, prefs));
                addSpacer(root, context, prefs.getInt("margin_agenda", 6));
            }
        }
        manager.updateAppWidget(widgetId, root);
    }

    private static void addSpacer(RemoteViews root, Context context, int height) {
        int h = Math.max(0, Math.min(20, (height / 2) * 2));
        int layout;
        switch (h) {
            case 0: layout = R.layout.widget_spacer_0; break;
            case 2: layout = R.layout.widget_spacer_2; break;
            case 4: layout = R.layout.widget_spacer_4; break;
            case 6: layout = R.layout.widget_spacer_6; break;
            case 8: layout = R.layout.widget_spacer_8; break;
            case 10: layout = R.layout.widget_spacer_10; break;
            case 12: layout = R.layout.widget_spacer_12; break;
            case 14: layout = R.layout.widget_spacer_14; break;
            case 16: layout = R.layout.widget_spacer_16; break;
            case 18: layout = R.layout.widget_spacer_18; break;
            default: layout = R.layout.widget_spacer_20; break;
        }
        root.addView(R.id.widget_sections, new RemoteViews(context.getPackageName(), layout));
    }

    private static RemoteViews buildControls(Context context, android.content.SharedPreferences prefs) {
        RemoteViews capsule = new RemoteViews(context.getPackageName(), R.layout.widget_controls_capsule);
        applyCardBackground(capsule, R.id.controls_card, prefs);
        List<String> order = readOrder(prefs.getString(ORDER, ""));
        int size = Math.max(20, Math.min(48, prefs.getInt(SIZE, 32)));
        for (int index = 0; index < order.size(); index++) {
            String key = order.get(index);
            RemoteViews item = new RemoteViews(context.getPackageName(), R.layout.widget_toggle_item);
            item.setImageViewResource(R.id.toggle_icon, iconFor(key));
            boolean enabled = isEnabled(context, key);
            item.setInt(R.id.toggle_icon, "setColorFilter", enabled ? Color.rgb(52,120,246) : Color.rgb(145,151,158));
            item.setInt(R.id.toggle_icon, "setMaxHeight", size);
            item.setInt(R.id.toggle_icon, "setMaxWidth", size);
            item.setContentDescription(R.id.toggle_icon, labelFor(key) + (enabled ? " on" : " off"));
            Intent click = new Intent(context, ControlActivity.class);
            click.putExtra(ControlActivity.EXTRA_CONTROL, key);
            PendingIntent pending = PendingIntent.getActivity(context, 100 + index, click,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            item.setOnClickPendingIntent(R.id.toggle_icon, pending);
            capsule.addView(R.id.widget_controls, item);
        }
        return capsule;
    }

    private static RemoteViews buildAgenda(Context context, android.content.SharedPreferences prefs) {
        RemoteViews agenda = new RemoteViews(context.getPackageName(), R.layout.widget_agenda);
        applyCardBackground(agenda, R.id.agenda_card, prefs);
        migrateAgendaThemeDefaults(prefs);
        int days = Math.max(1, Math.min(30, readIntPreference(prefs, AGENDA_DAYS, 7)));
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0); start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0); start.set(Calendar.MILLISECOND, 0);
        Calendar nextDay = (Calendar) start.clone(); nextDay.add(Calendar.DAY_OF_YEAR, 1);
        Calendar end = (Calendar) start.clone(); end.add(Calendar.DAY_OF_YEAR, days);
        String hidden = prefs.getString(HIDDEN_EVENTS, "");
        java.util.Set<String> hiddenIds = new java.util.HashSet<>(java.util.Arrays.asList(hidden.split(",")));
        int todayCount = 0;
        int laterCount = 0;
        // Render cached Google Tasks first. Network access is performed by the Settings
        // activity and task-completion activity, never while the launcher renders RemoteViews.
        org.json.JSONArray cachedTasks = GoogleTasksManager.readCachedTasks(context);
        for (int i = 0; i < cachedTasks.length(); i++) {
            org.json.JSONObject task = cachedTasks.optJSONObject(i);
            if (task == null) continue;
            String taskId = task.optString("id", "");
            String listId = task.optString("listId", "");
            String title = task.optString("title", "Untitled task");
            String due = task.optString("due", "");
            boolean isToday = GoogleTasksManager.isTodayOrOverdue(due);
            String when = GoogleTasksManager.taskWhenLabel(due);
            if (isToday) {
                addAgendaItem(context, agenda, R.id.agenda_today_items, "task", listId + "|" + taskId,
                        title, when, 0xFF3478F6, prefs, todayCount++);
            } else if (days > 1 && GoogleTasksManager.isWithinAgendaRange(due, days)) {
                addAgendaItem(context, agenda, R.id.agenda_later_items, "task", listId + "|" + taskId,
                        title, when, 0xFF3478F6, prefs, laterCount++);
            }
        }
        if (Build.VERSION.SDK_INT >= 23 && context.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            android.database.Cursor cursor = null;
            try {
                android.net.Uri.Builder builder = android.provider.CalendarContract.Instances.CONTENT_URI.buildUpon();
                builder.appendPath(Long.toString(start.getTimeInMillis()));
                builder.appendPath(Long.toString(end.getTimeInMillis()));
                cursor = context.getContentResolver().query(builder.build(),
                        new String[]{android.provider.CalendarContract.Instances.EVENT_ID,
                                android.provider.CalendarContract.Instances.TITLE,
                                android.provider.CalendarContract.Instances.BEGIN,
                                android.provider.CalendarContract.Instances.ALL_DAY,
                                android.provider.CalendarContract.Instances.CALENDAR_COLOR},
                        null, null, android.provider.CalendarContract.Instances.BEGIN + " ASC");
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        String eventId = cursor.getString(0);
                        if (eventId == null || hiddenIds.contains(eventId)) continue;
                        String title = cursor.getString(1);
                        long begin = cursor.getLong(2);
                        boolean allDay = cursor.getInt(3) != 0;
                        int color = cursor.isNull(4) ? 0xFF8A8F98 : cursor.getInt(4);
                        boolean isToday = begin < nextDay.getTimeInMillis();
                        String time;
                        if (allDay) {
                            time = isToday ? "All day" : new java.text.SimpleDateFormat("EEE · All day", Locale.getDefault()).format(new java.util.Date(begin));
                        } else {
                            String pattern = isToday ? "h:mm a" : "EEE · h:mm a";
                            time = new java.text.SimpleDateFormat(pattern, Locale.getDefault()).format(new java.util.Date(begin));
                        }
                        if (isToday) {
                            addAgendaItem(context, agenda, R.id.agenda_today_items, "event", eventId, title, time, color, prefs, todayCount++);
                        } else {
                            addAgendaItem(context, agenda, R.id.agenda_later_items, "event", eventId, title, time, color, prefs, laterCount++);
                        }
                    }
                }
            } catch (Exception ignored) { } finally { if (cursor != null) cursor.close(); }
        } else {
            addAgendaItem(context, agenda, R.id.agenda_today_items, "info", "calendar_permission",
                    "Allow calendar access in widget settings", "", 0xFF8A8F98, prefs, todayCount++);
        }

        if (todayCount == 0) {
            addAgendaItem(context, agenda, R.id.agenda_today_items, "info", "empty_today",
                    "Nothing scheduled", "", 0xFF9AA0A6, prefs, todayCount++);
        }
        if (days > 1 && laterCount == 0) {
            addAgendaItem(context, agenda, R.id.agenda_later_items, "info", "empty_later",
                    "Nothing planned later", "", 0xFF9AA0A6, prefs, laterCount++);
        }
        agenda.setViewVisibility(R.id.agenda_later_header, days > 1 ? android.view.View.VISIBLE : android.view.View.GONE);
        agenda.setViewVisibility(R.id.agenda_later_items, days > 1 ? android.view.View.VISIBLE : android.view.View.GONE);
        return agenda;
    }

    private static void applyCardBackground(RemoteViews views, int viewId, android.content.SharedPreferences prefs) {
        boolean transparent = prefs.getBoolean(TRANSPARENT_BACKGROUND, false);
        views.setInt(viewId, "setBackgroundResource", transparent ? R.drawable.widget_card_transparent : R.drawable.widget_card_light);
    }

    private static void migrateAgendaThemeDefaults(android.content.SharedPreferences prefs) {
        if (!prefs.getBoolean("things_theme_defaults_migrated", false)) {
            android.content.SharedPreferences.Editor editor = prefs.edit();
            // White was the old built-in default; migrate it to the new readable light-theme text.
            if (prefs.getInt(AGENDA_FONT_COLOR, Color.WHITE) == Color.WHITE) {
                editor.putInt(AGENDA_FONT_COLOR, 0xFF292D32);
            }
            if (prefs.getInt(AGENDA_FONT_SIZE, 13) < 17) {
                editor.putInt(AGENDA_FONT_SIZE, 17);
            }
            editor.putBoolean("things_theme_defaults_migrated", true).apply();
        }
    }

    private static void addAgendaItem(Context context, RemoteViews agenda, int containerId, String type, String id,
                                      String title, String time, int color,
                                      android.content.SharedPreferences prefs, int index) {
        String face = prefs.getString(AGENDA_FONT_FACE, "default");
        boolean shadow = prefs.getBoolean(AGENDA_SHADOW, false);
        int layout = agendaLayout(face, shadow);
        RemoteViews row = new RemoteViews(context.getPackageName(), layout);
        String display = title == null || title.trim().isEmpty() ? "Untitled event" : title;
        if (prefs.getBoolean(CAPITALIZE_ITEMS, true) && display.length() > 0)
            display = display.substring(0,1).toUpperCase(Locale.getDefault()) + display.substring(1);
        String markerShape = prefs.getString(MARKER_SHAPE, "circle");
        String markerGlyph = "pie".equals(markerShape) ? "◕" : "rectangle".equals(markerShape) ? "▰" : "●";
        boolean markerLast = "last".equals(prefs.getString(MARKER_POSITION, "first"));
        if (markerLast) {
            row.setViewVisibility(R.id.agenda_marker, android.view.View.GONE);
            row.setTextViewText(R.id.agenda_marker_last, markerGlyph);
            row.setTextColor(R.id.agenda_marker_last, color);
            row.setViewVisibility(R.id.agenda_marker_last, android.view.View.VISIBLE);
        } else {
            row.setTextViewText(R.id.agenda_marker, markerGlyph);
            row.setTextColor(R.id.agenda_marker, color);
            row.setViewVisibility(R.id.agenda_marker_last, android.view.View.GONE);
        }
        row.setTextViewText(R.id.agenda_text, display);
        row.setTextViewText(R.id.agenda_time, time);
        int spacing = Math.max(0, Math.min(16, prefs.getInt(AGENDA_LINE_SPACING, 2)));
        int spacingPx = Math.round(spacing * context.getResources().getDisplayMetrics().density);
        row.setViewPadding(R.id.agenda_text, 0, spacingPx, 0, spacingPx);
        row.setTextViewTextSize(R.id.agenda_text, 0, Math.max(14, Math.min(26, prefs.getInt(AGENDA_FONT_SIZE, 17))));
        int textColor = prefs.getInt(AGENDA_FONT_COLOR, 0xFF292D32);
        row.setTextColor(R.id.agenda_text, textColor);
        row.setTextColor(R.id.agenda_time, 0xFF858B93);
        String checkPosition = prefs.getString(CHECK_POSITION, "first");
        if (("event".equals(type) || "task".equals(type)) && "first".equals(checkPosition)) {
            row.setTextViewText(R.id.agenda_check, "○");
            row.setTextColor(R.id.agenda_check, "task".equals(type) ? 0xFF3478F6 : 0xFF9AA0A6);
            row.setViewVisibility(R.id.agenda_check, android.view.View.VISIBLE);
            row.setViewVisibility(R.id.agenda_check_last, android.view.View.GONE);
        } else if (("event".equals(type) || "task".equals(type)) && "last".equals(checkPosition)) {
            row.setViewVisibility(R.id.agenda_check, android.view.View.GONE);
            row.setTextViewText(R.id.agenda_check_last, "○");
            row.setTextColor(R.id.agenda_check_last, "task".equals(type) ? 0xFF3478F6 : 0xFF9AA0A6);
            row.setViewVisibility(R.id.agenda_check_last, android.view.View.VISIBLE);
        } else {
            row.setTextViewText(R.id.agenda_check, "");
            row.setViewVisibility(R.id.agenda_check, android.view.View.GONE);
            row.setViewVisibility(R.id.agenda_check_last, android.view.View.GONE);
        }
        if ("task".equals(type)) {
            String[] taskParts = id.split("\\|", 2);
            if (taskParts.length == 2) {
                Intent complete = new Intent(context, GoogleTasksActionActivity.class);
                complete.putExtra(GoogleTasksActionActivity.EXTRA_LIST_ID, taskParts[0]);
                complete.putExtra(GoogleTasksActionActivity.EXTRA_TASK_ID, taskParts[1]);
                PendingIntent taskPi = PendingIntent.getActivity(context, 9000 + id.hashCode(), complete,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                if ("first".equals(checkPosition)) row.setOnClickPendingIntent(R.id.agenda_check, taskPi);
                else if ("last".equals(checkPosition)) row.setOnClickPendingIntent(R.id.agenda_check_last, taskPi);
            }
        } else if ("event".equals(type)) {
            Intent hide = new Intent(context, AgendaActionReceiver.class);
            hide.setAction(AgendaActionReceiver.ACTION_HIDE_EVENT);
            hide.putExtra("event_id", id);
            PendingIntent pi = PendingIntent.getBroadcast(context, 7000 + id.hashCode(), hide,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            if ("first".equals(checkPosition)) row.setOnClickPendingIntent(R.id.agenda_check, pi);
            else if ("last".equals(checkPosition)) row.setOnClickPendingIntent(R.id.agenda_check_last, pi);
        }
        agenda.addView(containerId, row);
    }

    private static int readIntPreference(android.content.SharedPreferences prefs, String key, int fallback) {
        try { return prefs.getInt(key, fallback); }
        catch (ClassCastException ignored) {
            try { return Integer.parseInt(prefs.getString(key, String.valueOf(fallback))); }
            catch (Exception ignoredAgain) { return fallback; }
        }
    }

    private static int agendaLayout(String face, boolean shadow) {
        if ("sans".equals(face)) return shadow ? R.layout.widget_agenda_item_sans_shadow : R.layout.widget_agenda_item_sans;
        if ("serif".equals(face)) return shadow ? R.layout.widget_agenda_item_serif_shadow : R.layout.widget_agenda_item_serif;
        if ("monospace".equals(face)) return shadow ? R.layout.widget_agenda_item_monospace_shadow : R.layout.widget_agenda_item_monospace;
        return shadow ? R.layout.widget_agenda_item_default_shadow : R.layout.widget_agenda_item_default;
    }

    private static RemoteViews buildCalendar(
            Context context,
            android.content.SharedPreferences prefs) {

        RemoteViews calendar = new RemoteViews(
                context.getPackageName(), R.layout.widget_calendar);
        applyCardBackground(calendar, R.id.calendar_card, prefs);

        boolean useMonthlyBackground =
                prefs.getBoolean(MONTHLY_BACKGROUND, false);

        int transparency = Math.max(0, Math.min(100,
                prefs.getInt(BACKGROUND_TRANSPARENCY, 25)));

        if (useMonthlyBackground && !prefs.getBoolean(TRANSPARENT_BACKGROUND, false)) {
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
            dayView.setTextColor(R.id.calendar_date, 0xFF343A40);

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
