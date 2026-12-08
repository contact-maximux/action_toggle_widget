package com.notepad.actiontoggle;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import java.io.InputStream;
import java.io.File;
import java.io.FileOutputStream;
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
    static final String CALENDAR_FONT_SIZE = "calendar_font_size";
    static final String CLOCK_TIME_FORMAT = "clock_time_format";
    static final String CLOCK_FONT_FACE = "clock_font_face";
    static final String CLOCK_HOUR_SIZE = "clock_hour_size";
    static final String CLOCK_MINUTE_SIZE = "clock_minute_size";
    static final String CLOCK_WIDTH = "clock_width";
    static final String DAY_LINE_SIZE = "day_line_size";
    static final String DATE_LINE_SIZE = "date_line_size";
    static final String CLOCK_AREA_ALPHA = "clock_area_alpha";
    static final String DATE_AREA_ALPHA = "date_area_alpha";
    static final String CALENDAR_AREA_ALPHA = "calendar_area_alpha";
    static final String PENDING_TASK_ID = "pending_google_task_id";
    static final String AGENDA_FONT_COLOR = "agenda_font_color";
    static final String AGENDA_FONT_FACE = "agenda_font_face";
    static final String AGENDA_SHADOW = "agenda_shadow";
    static final String AGENDA_LINE_SPACING = "agenda_line_spacing";
    static final String CAPITALIZE_ITEMS = "capitalize_items";
    static final String CHECK_POSITION = "check_position";
    static final String CALENDAR_EVENT_COLOR = "calendar_event_color";
    static final String TRANSPARENT_BACKGROUND = "transparent_background";
    static final String TOGGLE_ICON_COLOR = "toggle_icon_color";
    static final String TOGGLE_ACTIVE_COLOR = "toggle_active_color";
    static final String CALENDAR_WEEKDAY_SIZE = "calendar_weekday_size";
    static final String ITEM_BOX_ALPHA = "item_box_alpha";
    static final String ITEM_BOX_ROUNDNESS = "item_box_roundness";
    static final String STRIKE_CHECKED_ITEMS = "strike_checked_items";
    static final String TOGGLE_DIVIDERS = "toggle_dividers";
    static final String LATER_FONT_SIZE = "later_font_size";
    static final String LATER_FONT_FACE = "later_font_face";
    static final String LATER_FONT_COLOR = "later_font_color";
    static final String OVERDUE_FONT_COLOR = "overdue_font_color";
    static final String WIDGET_TEXT_SHADOW = "widget_text_shadow";
    static final String AGENDA_SINGLE_LINE = "agenda_single_line";
    static final String HIDE_AGENDA_DATES = "hide_agenda_dates";
    static final String HIDE_COMPLETED_TASKS = "hide_completed_tasks";
    static final String LATER_HEADER_SIZE = "later_header_size";
    static final String LATER_HEADER_FACE = "later_header_face";
    static final String LATER_HEADER_COLOR = "later_header_color";
    static final String SUMMARY_FONT_SIZE = "summary_font_size";
    static final String SUMMARY_FONT_FACE = "summary_font_face";
    static final String SUMMARY_FONT_COLOR = "summary_font_color";
    static final String SUMMARY_GAP = "summary_gap";
    static final String CUSTOM_FONT_URI = "custom_font_uri";
    static final String ITEM_VERTICAL_PADDING = "item_vertical_padding";
    static final String OVERDUE_BELL_POSITION = "overdue_bell_position";
    static final String MARKER_SIZE = "agenda_marker_size";
    static final String HIDE_MARKER = "hide_filled_marker";
    static final String MAX_TASK_ITEMS = "max_task_items";
    static final String MAX_EVENT_ITEMS = "max_event_items";
    static final String SUMMARY_TIME_SIZE = "summary_time_size";
    static final String SUMMARY_DAY_SIZE = "summary_day_size";
    static final String SUMMARY_DATE_SIZE = "summary_date_size";
    static final String HIDE_SUMMARY_LINE = "hide_summary_line";
    static final String TEXT_SHADOW_STRENGTH = "text_shadow_strength";
    static final String TEXT_SHADOW_BLUR = "text_shadow_blur";
    static final String TEXT_SHADOW_SPREAD = "text_shadow_spread";
    private static final java.util.concurrent.ExecutorService WIDGET_UPDATE_EXECUTOR =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "Widget-Render-Worker"); t.setDaemon(true); return t;
            });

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
        updateAll(context);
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

        if (ids.length == 0) return;
        Context appContext = context.getApplicationContext();
        WIDGET_UPDATE_EXECUTOR.execute(() -> {
            AppWidgetManager workerManager = AppWidgetManager.getInstance(appContext);
            for (int id : ids) updateWidget(appContext, workerManager, id);
        });
    }

    static void updateWidget(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews root = new RemoteViews(context.getPackageName(), R.layout.widget);
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        root.removeAllViews(R.id.widget_sections);
        root.setViewPadding(R.id.widget_root, 0, 0, 0, 0);
        root.setViewPadding(R.id.widget_sections, 0, 0, 0, 0);
        Intent refreshIntent = new Intent(context, WidgetRefreshActivity.class);
        PendingIntent refreshPending = PendingIntent.getActivity(context, 8810, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        boolean showCalendar = prefs.getBoolean(SHOW_CALENDAR,
                !"actions".equals(prefs.getString(DISPLAY_MODE, "both")));
        boolean showControls = prefs.getBoolean(SHOW_CONTROLS,
                !"calendar".equals(prefs.getString(DISPLAY_MODE, "both")));
        boolean showAgenda = prefs.getBoolean(SHOW_AGENDA, true);
        String order = prefs.getString(SECTION_ORDER, "calendar,controls,agenda");
        for (String section : order.split(",")) {
            if ("calendar".equals(section) && showCalendar) {
                RemoteViews calendar = buildCalendar(context, prefs);
                calendar.setOnClickPendingIntent(R.id.calendar_card, refreshPending);
                root.addView(R.id.widget_sections, calendar);
                addSpacer(root, context, prefs.getInt("margin_calendar", 0));
            } else if ("controls".equals(section) && showControls) {
                root.addView(R.id.widget_sections, buildControls(context, prefs));
                addSpacer(root, context, prefs.getInt("margin_controls", 0));
            } else if ("agenda".equals(section) && showAgenda) {
                root.addView(R.id.widget_sections, buildAgenda(context, prefs));
                addSpacer(root, context, prefs.getInt("margin_agenda", 0));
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
        int dividerVisibility = prefs.getBoolean(TOGGLE_DIVIDERS, true) ? android.view.View.VISIBLE : android.view.View.GONE;
        capsule.setViewVisibility(R.id.controls_divider_top, dividerVisibility);
        capsule.setViewVisibility(R.id.controls_divider_bottom, dividerVisibility);
        List<String> order = readOrder(prefs.getString(ORDER, ""));
        int size = Math.max(20, Math.min(48, prefs.getInt(SIZE, 32)));
        for (int index = 0; index < order.size(); index++) {
            String key = order.get(index);
            RemoteViews item = new RemoteViews(context.getPackageName(), R.layout.widget_toggle_item);
            item.setImageViewResource(R.id.toggle_icon, iconFor(key));
            boolean enabled = isEnabled(context, key);
            boolean controlEnabled = isEnabled(context, key);
            int iconColor = prefs.getInt(controlEnabled ? TOGGLE_ACTIVE_COLOR : TOGGLE_ICON_COLOR,
                    controlEnabled ? 0xFF4CAF50 : Color.WHITE);
            item.setInt(R.id.toggle_icon, "setColorFilter", iconColor);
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
        boolean widgetShadow = prefs.getBoolean(WIDGET_TEXT_SHADOW, prefs.getBoolean(AGENDA_SHADOW, false));
        RemoteViews agenda = new RemoteViews(context.getPackageName(), widgetShadow ? R.layout.widget_agenda_shadow : R.layout.widget_agenda);
        applyCardBackground(agenda, R.id.agenda_card, prefs);
        migrateAgendaThemeDefaults(prefs);
        int days = Math.max(1, Math.min(30, readIntPreference(prefs, AGENDA_DAYS, 2)));
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0); start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0); start.set(Calendar.MILLISECOND, 0);
        Calendar nextDay = (Calendar) start.clone(); nextDay.add(Calendar.DAY_OF_YEAR, 1);
        Calendar end = (Calendar) start.clone(); end.add(Calendar.DAY_OF_YEAR, days);
        String hidden = prefs.getString(HIDDEN_EVENTS, "");
        java.util.Set<String> hiddenIds = new java.util.HashSet<>(java.util.Arrays.asList(hidden.split(",")));
        int todayCount = 0;
        int laterCount = 0;
        int taskCount = 0; // eligible unfinished/completed task candidates (after hide-completed preference)
        int eventCount = 0; // eligible visible calendar event candidates
        int shownTodayTaskCount = 0;
        int shownLaterTaskCount = 0;
        int shownUnfinishedTaskCount = 0;
        int shownEventCount = 0;
        int maxTasks = readIntPreference(prefs, MAX_TASK_ITEMS, -1);
        int maxEvents = readIntPreference(prefs, MAX_EVENT_ITEMS, -1);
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
            boolean completed = "completed".equals(task.optString("status", ""));
            if (completed && prefs.getBoolean(HIDE_COMPLETED_TASKS, false)) continue;
            // Tasks with no due date belong in Later, not Today.
            boolean hasDueDate = due != null && due.length() >= 10;
            boolean isToday = hasDueDate && GoogleTasksManager.isTodayOrOverdue(due);
            boolean isLater = !isToday && days > 1 && GoogleTasksManager.isWithinAgendaRange(due, days);
            if (!isToday && !isLater) continue;
            int shownInSection = isToday ? shownTodayTaskCount : shownLaterTaskCount;
            if (maxTasks >= 0 && shownInSection >= maxTasks) continue;
            if (isToday) shownTodayTaskCount++; else shownLaterTaskCount++;
            taskCount++;
            if (!completed) shownUnfinishedTaskCount++;
            boolean pastDue = GoogleTasksManager.isOverdue(due);
            boolean overdue = !completed && pastDue;
            String taskType = completed ? "completed_task" : "task";
            String when = pastDue ? GoogleTasksManager.taskDueDateLabel(due)
                    : GoogleTasksManager.taskWhenLabel(due);
            if (isToday) {
                addAgendaItem(context, agenda, R.id.agenda_today_items, taskType, listId + "|" + taskId,
                        title, when, 0xFFFFFFFF, prefs, todayCount++, overdue);
            } else if (isLater) {
                addAgendaItem(context, agenda, R.id.agenda_later_items, taskType, listId + "|" + taskId,
                        title, when, 0xFFFFFFFF, prefs, laterCount++, false);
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
                        // Apply the selected day range explicitly, even if the provider
                        // returns an out-of-window instance at a boundary.
                        if (begin < start.getTimeInMillis() || begin >= end.getTimeInMillis()) continue;
                        eventCount++;
                        if (maxEvents >= 0 && shownEventCount >= maxEvents) continue;
                        shownEventCount++;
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
        agenda.setViewVisibility(R.id.agenda_title, android.view.View.GONE);
        agenda.setViewVisibility(R.id.agenda_today_header, android.view.View.GONE);
        agenda.setViewVisibility(R.id.agenda_later_header, days > 1 ? android.view.View.VISIBLE : android.view.View.GONE);
        int laterHeaderSize = Math.max(10, Math.min(28, prefs.getInt(LATER_HEADER_SIZE, 24)));
        int laterHeaderColor = prefs.getInt(LATER_HEADER_COLOR, Color.WHITE);
        String laterFace = prefs.getString(LATER_HEADER_FACE, "default");
        String laterLayoutFace = "roboto_condensed".equals(laterFace) ? "sans" : laterFace;
        int[] laterHeaderIds = {R.id.agenda_later_header_default, R.id.agenda_later_header_sans,
                R.id.agenda_later_header_serif, R.id.agenda_later_header_monospace};
        String[] laterFaces = {"default", "sans", "serif", "monospace"};
        String customFontUri = prefs.getString(CUSTOM_FONT_URI, "");
        boolean shadow = prefs.getBoolean(WIDGET_TEXT_SHADOW, prefs.getBoolean(AGENDA_SHADOW, false));
        Bitmap laterHeaderBitmap = customFontUri != null && !customFontUri.isEmpty()
                ? renderCustomFont(context, customFontUri, "Later", laterHeaderSize, laterHeaderColor)
                : (isExtraTypeface(laterFace)
                    ? renderTypefaceText(context, "Later", laterHeaderSize, laterHeaderColor, selectedTypeface(context, laterFace, ""))
                    : ("roboto_condensed".equals(laterFace) ? renderTypefaceText(context, "Later", laterHeaderSize, laterHeaderColor, Typeface.create("sans-serif-condensed", Typeface.NORMAL)) : null));
        if (laterHeaderBitmap != null) {
            agenda.setImageViewBitmap(R.id.agenda_later_header_custom, laterHeaderBitmap);
            agenda.setViewVisibility(R.id.agenda_later_header_custom, android.view.View.VISIBLE);
            for (int id : laterHeaderIds) agenda.setViewVisibility(id, android.view.View.GONE);
        } else {
            agenda.setViewVisibility(R.id.agenda_later_header_custom, android.view.View.GONE);
            for (int i = 0; i < laterHeaderIds.length; i++) {
                agenda.setTextViewTextSize(laterHeaderIds[i], 2, laterHeaderSize);
                agenda.setTextColor(laterHeaderIds[i], laterHeaderColor);
                agenda.setViewVisibility(laterHeaderIds[i], laterFaces[i].equals(laterLayoutFace) ? android.view.View.VISIBLE : android.view.View.GONE);
            }
        }
        agenda.setViewVisibility(R.id.agenda_later_items, days > 1 ? android.view.View.VISIBLE : android.view.View.GONE);
        int moreTasks = Math.max(0, unfinishedTaskCount(cachedTasks, prefs) - shownUnfinishedTaskCount);
        int moreEvents = Math.max(0, eventCount - shownEventCount);
        // Keep the label intentionally generic: overflow can include tasks and/or events.
        String moreLabel = (moreTasks > 0 || moreEvents > 0) ? "more..." : "";
        agenda.setTextViewText(R.id.agenda_more_items, moreLabel);
        agenda.setViewVisibility(R.id.agenda_more_items_shadow, android.view.View.GONE);
        agenda.setViewVisibility(R.id.agenda_more_items, moreLabel.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
        return agenda;
    }

    private static int unfinishedTaskCount(org.json.JSONArray tasks, android.content.SharedPreferences prefs) {
        int count = 0;
        int days = Math.max(1, Math.min(30, readIntPreference(prefs, AGENDA_DAYS, 2)));
        for (int i = 0; i < tasks.length(); i++) {
            org.json.JSONObject task = tasks.optJSONObject(i);
            if (task == null || "completed".equals(task.optString("status", ""))) continue;
            String due = task.optString("due", "");
            if (due.isEmpty() || GoogleTasksManager.isTodayOrOverdue(due)
                    || (days > 1 && GoogleTasksManager.isWithinAgendaRange(due, days))) count++;
        }
        return count;
    }

    private static void applyCardBackground(RemoteViews views, int viewId, android.content.SharedPreferences prefs) {
        boolean transparent = prefs.getBoolean(TRANSPARENT_BACKGROUND, false);
        views.setInt(viewId, "setBackgroundResource", transparent ? R.drawable.widget_card_transparent : R.drawable.widget_card_light);
    }

    private static void migrateAgendaThemeDefaults(android.content.SharedPreferences prefs) {
        if (!prefs.getBoolean("things_theme_defaults_migrated", false)) {
            android.content.SharedPreferences.Editor editor = prefs.edit();
            // Keep legacy preferences compatible; widget text is now consistently white.
            editor.putInt(AGENDA_FONT_COLOR, Color.WHITE);
            if (!prefs.contains(AGENDA_FONT_SIZE)) {
                editor.putInt(AGENDA_FONT_SIZE, 18);
            }
            editor.putBoolean("things_theme_defaults_migrated", true).apply();
        }
    }

    private static void addAgendaItem(Context context, RemoteViews agenda, int containerId, String type, String id,
                                      String title, String time, int color,
                                      android.content.SharedPreferences prefs, int index) {
        addAgendaItem(context, agenda, containerId, type, id, title, time, color, prefs, index, false);
    }

    private static void addAgendaItem(Context context, RemoteViews agenda, int containerId, String type, String id,
                                      String title, String time, int color,
                                      android.content.SharedPreferences prefs, int index, boolean overdue) {
        boolean isLater = containerId == R.id.agenda_later_items;
        String face = prefs.getString(isLater ? LATER_FONT_FACE : AGENDA_FONT_FACE, "default");
        boolean shadow = prefs.getBoolean(WIDGET_TEXT_SHADOW, prefs.getBoolean(AGENDA_SHADOW, false));
        int layout = agendaLayout(face, shadow);
        RemoteViews row = new RemoteViews(context.getPackageName(), layout);
        int alpha = Math.max(0, Math.min(100, prefs.getInt(ITEM_BOX_ALPHA, 100)));
        int radius = Math.max(0, Math.min(4, prefs.getInt(ITEM_BOX_ROUNDNESS, 3)));
        int boxDrawable = itemBoxDrawable(alpha, radius);
        row.setInt(R.id.agenda_item_root, "setBackgroundResource", boxDrawable);
        String display = title == null || title.trim().isEmpty() ? "Untitled event" : title;
        if (prefs.getBoolean(CAPITALIZE_ITEMS, true) && display.length() > 0)
            display = display.substring(0,1).toUpperCase(Locale.getDefault()) + display.substring(1);
        boolean markerLast = "last".equals(prefs.getString(MARKER_POSITION, "first"));
        int markerColor = color;
        if ("task".equals(type) || "completed_task".equals(type)) {
            String listId = id.contains("|") ? id.substring(0, id.indexOf('|')) : id;
            markerColor = taskListColor(listId);
        }
        int markerSize = Math.max(12, Math.min(64, prefs.getInt(MARKER_SIZE, 22)));
        boolean hideMarker = prefs.getBoolean(HIDE_MARKER, false);
        row.setImageViewResource(R.id.agenda_marker, R.drawable.agenda_marker_circle);
        row.setInt(R.id.agenda_marker, "setColorFilter", markerColor);
        row.setImageViewResource(R.id.agenda_marker_last, R.drawable.agenda_marker_circle);
        row.setInt(R.id.agenda_marker_last, "setColorFilter", markerColor);
        row.setViewLayoutWidth(R.id.agenda_marker, markerSize, 1);
        row.setViewLayoutHeight(R.id.agenda_marker, markerSize, 1);
        row.setViewLayoutWidth(R.id.agenda_marker_last, markerSize, 1);
        row.setViewLayoutHeight(R.id.agenda_marker_last, markerSize, 1);
        boolean hasMarker = "event".equals(type) || "task".equals(type) || "completed_task".equals(type);
        row.setViewVisibility(R.id.agenda_marker, hasMarker && !hideMarker && !markerLast ? android.view.View.VISIBLE : android.view.View.GONE);
        row.setViewVisibility(R.id.agenda_marker_last, hasMarker && !hideMarker && markerLast ? android.view.View.VISIBLE : android.view.View.GONE);
        String checkPosition = prefs.getString(CHECK_POSITION, "first");
        boolean showOverdueBell = overdue && "task".equals(type) && !"hidden".equals(checkPosition);
        boolean bellBefore = "first".equals(checkPosition);
        row.setImageViewResource(R.id.agenda_overdue_bell, R.drawable.ic_bell_minimal);
        row.setInt(R.id.agenda_overdue_bell, "setColorFilter", 0xFFFF5252);
        row.setViewLayoutWidth(R.id.agenda_overdue_bell, markerSize, 1);
        row.setViewLayoutHeight(R.id.agenda_overdue_bell, markerSize, 1);
        row.setViewLayoutWidth(R.id.agenda_overdue_bell_last, markerSize, 1);
        row.setViewLayoutHeight(R.id.agenda_overdue_bell_last, markerSize, 1);
        row.setViewVisibility(R.id.agenda_overdue_bell, showOverdueBell && bellBefore ? android.view.View.VISIBLE : android.view.View.GONE);
        row.setImageViewResource(R.id.agenda_overdue_bell_last, R.drawable.ic_bell_minimal);
        row.setInt(R.id.agenda_overdue_bell_last, "setColorFilter", 0xFFFF5252);
        row.setViewVisibility(R.id.agenda_overdue_bell_last, showOverdueBell && !bellBefore ? android.view.View.VISIBLE : android.view.View.GONE);
        row.setTextViewText(R.id.agenda_text, display);
        String customFontUri = prefs.getString(CUSTOM_FONT_URI, "");
        int renderSize = Math.max(10, Math.min(23, prefs.getInt(isLater ? LATER_FONT_SIZE : AGENDA_FONT_SIZE, 16)));
        int renderColor = overdue ? prefs.getInt(OVERDUE_FONT_COLOR, 0xFFFF5252) : prefs.getInt(isLater ? LATER_FONT_COLOR : AGENDA_FONT_COLOR, Color.WHITE);
        Bitmap customBitmap = null;
        if (customFontUri != null && !customFontUri.isEmpty()) {
            customBitmap = renderCustomFont(context, customFontUri, display, renderSize, renderColor);
        } else {
            String selectedFace = prefs.getString(isLater ? LATER_FONT_FACE : AGENDA_FONT_FACE, "default");
            if (selectedFace.startsWith("worksans_") || "gobold_blocky".equals(selectedFace)
                    || "roboto_condensed_light".equals(selectedFace)) {
                customBitmap = renderTypefaceText(context, display, renderSize, renderColor,
                        selectedTypeface(context, selectedFace, ""));
            }
        }
        if (customBitmap != null) {
            row.setImageViewBitmap(R.id.agenda_text_custom, customBitmap);
            row.setViewVisibility(R.id.agenda_text, android.view.View.GONE);
            row.setViewVisibility(R.id.agenda_text_custom, android.view.View.VISIBLE);
        } else row.setViewVisibility(R.id.agenda_text_custom, android.view.View.GONE);
        boolean hideDates = prefs.getBoolean(HIDE_AGENDA_DATES, false);
        row.setTextViewText(R.id.agenda_time, time);
        boolean showTime = !hideDates && time != null && !time.isEmpty();
        row.setViewVisibility(R.id.agenda_time_shadow, android.view.View.GONE);
        row.setViewVisibility(R.id.agenda_time, showTime ? android.view.View.VISIBLE : android.view.View.GONE);
        row.setInt(R.id.agenda_text, "setMaxLines", prefs.getBoolean(AGENDA_SINGLE_LINE, false) ? 1 : 3);
        int spacing = Math.max(0, Math.min(16, prefs.getInt(ITEM_VERTICAL_PADDING, 0)));
        int spacingPx = Math.round(spacing * context.getResources().getDisplayMetrics().density);
        row.setViewPadding(R.id.agenda_text, 0, spacingPx, 0, spacingPx);
        row.setViewPadding(R.id.agenda_text_custom, 0, spacingPx, 0, spacingPx);
        // RemoteViews unit 2 is SP. Unit 0 is PX and made the slider appear ineffective on high-density phones.
        int itemSize = Math.max(10, Math.min(23, prefs.getInt(isLater ? LATER_FONT_SIZE : AGENDA_FONT_SIZE, 16)));
        row.setTextViewTextSize(R.id.agenda_text, 2, itemSize);
        // Bitmap-backed text must have a bounded height. With adjustViewBounds on,
        // RemoteViews could derive a very tall row from the bitmap's wide aspect ratio.
        float shadowBlurDp = shadow ? Math.max(0f, Math.min(20f, prefs.getInt(TEXT_SHADOW_BLUR, 40) / 10f)) : 0f;
        float shadowSpreadDp = shadow ? Math.max(0f, Math.min(10f, prefs.getInt(TEXT_SHADOW_SPREAD, 10) / 10f)) : 0f;
        int bitmapTextHeightDp = Math.max(24, (int)Math.ceil(itemSize + 2f * Math.min(shadowBlurDp, 4f)
                + 2f * Math.min(shadowSpreadDp, 2f) + 4f));
        row.setViewLayoutHeight(R.id.agenda_text_custom, bitmapTextHeightDp, 1);
        int itemColor = prefs.getInt(isLater ? LATER_FONT_COLOR : AGENDA_FONT_COLOR, Color.WHITE);
        if (overdue) itemColor = prefs.getInt(OVERDUE_FONT_COLOR, 0xFFFF5252);
        row.setTextColor(R.id.agenda_text, itemColor);
        if ("completed_task".equals(type) && prefs.getBoolean(STRIKE_CHECKED_ITEMS, true)) {
            row.setInt(R.id.agenda_text, "setPaintFlags", 0x10);
        }
        row.setTextColor(R.id.agenda_time, Color.WHITE);
        row.setTextViewTextSize(R.id.agenda_time, 2, 16);
        String pendingTask = prefs.getString(PENDING_TASK_ID, "");
        boolean isPendingTask = "task".equals(type) && id.equals(pendingTask);
        int checkIcon = "completed_task".equals(type) ? R.drawable.ic_check_minimal
                : (isPendingTask ? R.drawable.ic_pending_dot : R.drawable.ic_checkbox_minimal);
        int checkColor = "completed_task".equals(type) ? 0xFF70D6A0
                : (isPendingTask || overdue ? 0xFFFF1744 : Color.WHITE);
        boolean showCheck = "event".equals(type) || "task".equals(type) || "completed_task".equals(type);
        row.setImageViewResource(R.id.agenda_check, checkIcon);
        row.setInt(R.id.agenda_check, "setColorFilter", checkColor);
        row.setImageViewResource(R.id.agenda_check_last, checkIcon);
        row.setInt(R.id.agenda_check_last, "setColorFilter", checkColor);
        if (shadow) {
            row.setImageViewBitmap(R.id.agenda_marker, renderIconShadow(context, R.drawable.agenda_marker_circle, markerSize, markerColor, prefs));
            row.setImageViewBitmap(R.id.agenda_marker_last, renderIconShadow(context, R.drawable.agenda_marker_circle, markerSize, markerColor, prefs));
            row.setImageViewBitmap(R.id.agenda_check, renderIconShadow(context, "completed_task".equals(type) ? R.drawable.ic_check_minimal : (isPendingTask || overdue ? R.drawable.ic_pending_dot : R.drawable.ic_checkbox_minimal), markerSize, checkColor, prefs));
            row.setImageViewBitmap(R.id.agenda_check_last, renderIconShadow(context, "completed_task".equals(type) ? R.drawable.ic_check_minimal : (isPendingTask || overdue ? R.drawable.ic_pending_dot : R.drawable.ic_checkbox_minimal), markerSize, checkColor, prefs));
            row.setImageViewBitmap(R.id.agenda_overdue_bell, renderIconShadow(context, R.drawable.ic_bell_minimal, markerSize, 0xFFFF5252, prefs));
            row.setImageViewBitmap(R.id.agenda_overdue_bell_last, renderIconShadow(context, R.drawable.ic_bell_minimal, markerSize, 0xFFFF5252, prefs));
        }

        row.setViewLayoutWidth(R.id.agenda_check, markerSize, 1);
        row.setViewLayoutHeight(R.id.agenda_check, markerSize, 1);
        row.setViewLayoutWidth(R.id.agenda_check_last, markerSize, 1);
        row.setViewLayoutHeight(R.id.agenda_check_last, markerSize, 1);
        row.setViewPadding(R.id.agenda_marker, 0, 0, 0, 0);
        row.setViewPadding(R.id.agenda_marker_last, 0, 0, 0, 0);
        int iconGap = Math.round(6 * context.getResources().getDisplayMetrics().density);
        row.setViewPadding(R.id.agenda_check, 0, 0, "first".equals(checkPosition) ? iconGap : 0, 0);
        row.setViewPadding(R.id.agenda_check_last, 0, 0, 0, 0);
        row.setViewPadding(R.id.agenda_overdue_bell, 0, 0, "first".equals(checkPosition) ? iconGap : 0, 0);
        row.setViewPadding(R.id.agenda_overdue_bell_last, 0, 0, 0, 0);
        row.setViewVisibility(R.id.agenda_check, showCheck && !showOverdueBell && "first".equals(checkPosition) ? android.view.View.VISIBLE : android.view.View.GONE);
        row.setViewVisibility(R.id.agenda_check_last, showCheck && !showOverdueBell && "last".equals(checkPosition) ? android.view.View.VISIBLE : android.view.View.GONE);
        if ("task".equals(type)) {
            String[] taskParts = id.split("\\|", 2);
            if (taskParts.length == 2) {
                Intent complete = new Intent(context, GoogleTasksActionActivity.class);
                complete.putExtra(GoogleTasksActionActivity.EXTRA_LIST_ID, taskParts[0]);
                complete.putExtra(GoogleTasksActionActivity.EXTRA_TASK_ID, taskParts[1]);
                complete.putExtra(GoogleTasksActionActivity.EXTRA_TITLE, display);
                complete.putExtra(GoogleTasksActionActivity.EXTRA_TIME, time == null ? "" : time);
                PendingIntent taskPi = PendingIntent.getActivity(context, 9000 + id.hashCode(), complete,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                if ("first".equals(checkPosition)) row.setOnClickPendingIntent(showOverdueBell ? R.id.agenda_overdue_bell : R.id.agenda_check, taskPi);
                else if ("last".equals(checkPosition)) row.setOnClickPendingIntent(showOverdueBell ? R.id.agenda_overdue_bell_last : R.id.agenda_check_last, taskPi);
            }
        } else if ("event".equals(type)) {
            Intent hide = new Intent(context, AgendaConfirmationActivity.class);
            hide.putExtra(AgendaConfirmationActivity.EXTRA_EVENT_ID, id);
            hide.putExtra(AgendaConfirmationActivity.EXTRA_TITLE, display);
            hide.putExtra(AgendaConfirmationActivity.EXTRA_TIME, time == null ? "" : time);
            PendingIntent pi = PendingIntent.getActivity(context, 7000 + id.hashCode(), hide,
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



    private static int taskListColor(String listId) {
        int[] palette = {0xFF4F8EF7, 0xFF20A779, 0xFFB06CE8, 0xFFE08B3E,
                0xFFDB5B79, 0xFF27A6B5, 0xFF8C9B3C, 0xFF8875D8};
        return palette[Math.floorMod(listId == null ? 0 : listId.hashCode(), palette.length)];
    }

    private static Bitmap renderCustomFont(Context context, String uriString, String text, int sp, int color) {
        try {
            File fontFile = new File(context.getFilesDir(), "widget_custom_font.ttf");
            if (!fontFile.exists() || fontFile.length() == 0) {
                try (InputStream in = context.getContentResolver().openInputStream(Uri.parse(uriString));
                     FileOutputStream out = new FileOutputStream(fontFile)) {
                    if (in == null) return null;
                    byte[] buffer = new byte[8192]; int n;
                    while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
                }
            }
            Typeface typeface = Typeface.createFromFile(fontFile);
            float density = context.getResources().getDisplayMetrics().scaledDensity;
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); paint.setTypeface(typeface);
            paint.setTextSize(sp * density); paint.setColor(color);
            String drawText = text == null ? "" : text.replace("\n", " ");
            float maxWidth = 1100f;
            if (paint.measureText(drawText) > maxWidth) {
                String ellipsis = "…";
                while (drawText.length() > 1 && paint.measureText(drawText + ellipsis) > maxWidth)
                    drawText = drawText.substring(0, drawText.length() - 1);
                drawText = drawText.trim() + ellipsis;
            }
            float width = Math.max(24f, Math.min(maxWidth + 4f, paint.measureText(drawText) + 4f));
            Paint.FontMetrics fm = paint.getFontMetrics();
            int height = Math.max(1, (int)Math.ceil(fm.descent - fm.ascent + 4f));
            Bitmap bitmap = Bitmap.createBitmap(Math.min(1800, (int)Math.ceil(width)), height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap); canvas.drawText(drawText, 2f, 2f - fm.ascent, paint);
            return bitmap;
        } catch (Exception e) { return null; }
    }


    private static Bitmap renderIconShadow(Context context, int drawableId, int sizeDp, int tint, android.content.SharedPreferences prefs) {
        try {
            float density = context.getResources().getDisplayMetrics().density;
            int size = Math.max(1, Math.round(sizeDp * density));
            android.graphics.drawable.Drawable drawable = context.getDrawable(drawableId).mutate();
            drawable.setTint(tint); drawable.setBounds(0, 0, size, size);
            Bitmap original = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            drawable.draw(new Canvas(original));
            float blur = Math.max(0f, Math.min(20f, prefs.getInt(TEXT_SHADOW_BLUR, 40) / 10f)) * density;
            float spread = Math.max(0f, Math.min(10f, prefs.getInt(TEXT_SHADOW_SPREAD, 10) / 10f)) * density;
            int strength = Math.max(0, Math.min(100, prefs.getInt(TEXT_SHADOW_STRENGTH, 60)));
            // Keep the rendered bitmap exactly the same size as the ImageView.
            // A padded shadow bitmap was being center-fit into the fixed marker/bell
            // bounds by ImageView, shrinking the actual icon and changing row spacing.
            // Draw the shadow inside the existing bounds instead, then draw the full-size
            // original icon over it. The shadow may softly clip at the outer edge, but
            // the configured icon dimensions and layout footprint never change.
            Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(output);
            if (strength > 0 && (blur > 0f || spread > 0f)) {
                Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                maskPaint.setMaskFilter(new android.graphics.BlurMaskFilter(Math.max(0.5f, blur + spread), android.graphics.BlurMaskFilter.Blur.NORMAL));
                int[] offset = new int[2];
                Bitmap alpha = original.extractAlpha(maskPaint, offset);
                Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                shadowPaint.setColor(Color.argb(Math.round(255f * strength / 100f), 0, 0, 0));
                canvas.drawBitmap(alpha, offset[0], offset[1] + Math.max(1, Math.round(density)), shadowPaint);
                alpha.recycle();
            }
            canvas.drawBitmap(original, 0f, 0f, null);
            original.recycle();
            return output;
        } catch (Exception e) { return null; }
    }

    private static Bitmap renderTypefaceText(Context context, String text, int sp, int color, Typeface typeface) {
        try {
            float density = context.getResources().getDisplayMetrics().scaledDensity;
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); paint.setTypeface(typeface); paint.setTextSize(sp * density); paint.setColor(color);
            String value = text == null ? "" : text; Paint.FontMetrics fm = paint.getFontMetrics();
            int width = Math.max(1, (int)Math.ceil(paint.measureText(value) + 8));
            int height = Math.max(1, (int)Math.ceil(fm.descent - fm.ascent + 4));
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            new Canvas(bitmap).drawText(value, 2, 2 - fm.ascent, paint); return bitmap;
        } catch (Exception e) { return null; }
    }

    private static Bitmap renderShadowText(Context context, String text, int sp, int color, Typeface typeface, android.content.SharedPreferences prefs) {
        try {
            float density = context.getResources().getDisplayMetrics().scaledDensity;
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTypeface(typeface == null ? Typeface.DEFAULT : typeface);
            paint.setTextSize(sp * density); paint.setColor(color);
            String value = text == null ? "" : text.replace("\n", " ");
            float measured = Math.min(1500f, Math.max(24f, paint.measureText(value) + 8f));
            Paint.FontMetrics fm = paint.getFontMetrics();
            float blur = Math.max(0, Math.min(20, prefs.getInt(TEXT_SHADOW_BLUR, 40) / 10f));
            float spread = Math.max(0, Math.min(10, prefs.getInt(TEXT_SHADOW_SPREAD, 10) / 10f));
            int strength = Math.max(0, Math.min(100, prefs.getInt(TEXT_SHADOW_STRENGTH, 60)));
            int shadowColor = Color.argb(Math.round(255f * strength / 100f), 0, 0, 0);
            float pad = (blur + spread + 4) * density;
            int width = Math.max(1, (int)Math.ceil(measured + pad * 2));
            int height = Math.max(1, (int)Math.ceil(fm.descent - fm.ascent + pad * 2));
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            if (strength > 0) {
                Paint shadow = new Paint(paint); shadow.setColor(Color.BLACK);
                shadow.setStyle(Paint.Style.STROKE); shadow.setStrokeWidth(spread * density * 2f);
                shadow.setShadowLayer(blur * density, 0f, density, shadowColor);
                canvas.drawText(value, pad + 2f, pad - fm.ascent, shadow);
                shadow.clearShadowLayer();
            }
            canvas.drawText(value, pad + 2f, pad - fm.ascent, paint);
            return bitmap;
        } catch (Exception e) { return null; }
    }

    private static Typeface selectedTypeface(Context context, String face, String customUri) {
        try {
            if (customUri != null && !customUri.isEmpty()) {
                File f = new File(context.getFilesDir(), "widget_custom_font.ttf");
                if (!f.exists()) {
                    try (InputStream in = context.getContentResolver().openInputStream(Uri.parse(customUri));
                         FileOutputStream out = new FileOutputStream(f)) {
                        if (in != null) { byte[] b = new byte[8192]; int n; while ((n=in.read(b))>0) out.write(b,0,n); }
                    }
                }
                if (f.exists() && f.length()>0) return Typeface.createFromFile(f);
            }
        } catch (Exception ignored) { }
        if ("serif".equals(face)) return Typeface.SERIF;
        if ("monospace".equals(face)) return Typeface.MONOSPACE;
        if ("roboto_condensed".equals(face)) return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
        if ("roboto_condensed_light".equals(face)) return Typeface.create("sans-serif-condensed-light", Typeface.NORMAL);
        if ("worksans_light".equals(face)) return Typeface.create("sans-serif-light", Typeface.NORMAL);
        if ("worksans_regular".equals(face)) return Typeface.create("sans-serif", Typeface.NORMAL);
        if ("gobold_blocky".equals(face)) return Typeface.create("sans-serif-black", Typeface.NORMAL);
        return Typeface.create("sans-serif", Typeface.NORMAL);
    }

    private static boolean isExtraTypeface(String face) {
        return face != null && (face.startsWith("worksans_") || "gobold_blocky".equals(face)
                || "roboto_condensed_light".equals(face));
    }

    private static int agendaLayout(String face, boolean shadow) {
        if ("sans".equals(face)) return shadow ? R.layout.widget_agenda_item_sans_shadow : R.layout.widget_agenda_item_sans;
        if ("serif".equals(face)) return shadow ? R.layout.widget_agenda_item_serif_shadow : R.layout.widget_agenda_item_serif;
        if ("monospace".equals(face)) return shadow ? R.layout.widget_agenda_item_monospace_shadow : R.layout.widget_agenda_item_monospace;
        if ("roboto_condensed".equals(face)) return shadow ? R.layout.widget_agenda_item_condensed_shadow : R.layout.widget_agenda_item_condensed;
        return shadow ? R.layout.widget_agenda_item_default_shadow : R.layout.widget_agenda_item_default;
    }

    private static RemoteViews buildCalendar(
            Context context,
            android.content.SharedPreferences prefs) {

        boolean widgetShadow = prefs.getBoolean(WIDGET_TEXT_SHADOW, prefs.getBoolean(AGENDA_SHADOW, false));
        RemoteViews calendar = new RemoteViews(
                context.getPackageName(), widgetShadow ? R.layout.widget_calendar_shadow : R.layout.widget_calendar);
        applyCardBackground(calendar, R.id.calendar_card, prefs);
        Calendar displayNow = Calendar.getInstance();
        boolean use24Hour = "24".equals(prefs.getString(CLOCK_TIME_FORMAT, "12"));
        java.text.DateFormat clockFormat = new SimpleDateFormat(use24Hour ? "HH\u202Fmm" : "h\u202Fmm a", Locale.getDefault());
        String summaryTime = clockFormat.format(displayNow.getTime());
        String summaryDay = new SimpleDateFormat("EEEE", Locale.getDefault()).format(displayNow.getTime());
        String summaryDate = new SimpleDateFormat("dd MMMM", Locale.getDefault()).format(displayNow.getTime());
        int[] summarySizes = {
                Math.max(10, Math.min(72, prefs.getInt(SUMMARY_TIME_SIZE, prefs.getInt(SUMMARY_FONT_SIZE, 23)))),
                Math.max(10, Math.min(28, prefs.getInt(SUMMARY_DAY_SIZE, 14))),
                Math.max(10, Math.min(28, prefs.getInt(SUMMARY_DATE_SIZE, 13)))
        };
        int summaryColor = prefs.getInt(SUMMARY_FONT_COLOR, Color.WHITE);
        String summaryFace = prefs.getString(SUMMARY_FONT_FACE, "default");
        String summaryTypefaceFace = summaryFace;
        if ("roboto_condensed".equals(summaryFace)) summaryFace = "sans";
        if (isExtraTypeface(summaryFace)) summaryFace = "default";
        int gap = Math.max(0, Math.min(32, prefs.getInt(SUMMARY_GAP, 8)));
        String[] summaryFaces = {"default", "sans", "serif", "monospace"};
        int[] summaryRows = {R.id.calendar_summary_default, R.id.calendar_summary_sans,
                R.id.calendar_summary_serif, R.id.calendar_summary_monospace};
        int[][] summaryTextIds = {
                {R.id.calendar_summary_time, R.id.calendar_summary_day, R.id.calendar_summary_date},
                {R.id.calendar_summary_time_sans, R.id.calendar_summary_day_sans, R.id.calendar_summary_date_sans},
                {R.id.calendar_summary_time_serif, R.id.calendar_summary_day_serif, R.id.calendar_summary_date_serif},
                {R.id.calendar_summary_time_mono, R.id.calendar_summary_day_mono, R.id.calendar_summary_date_mono}
        };
        int[][] summaryImageIds = {
                {R.id.calendar_summary_time_custom, R.id.calendar_summary_day_custom, R.id.calendar_summary_date_custom},
                {R.id.calendar_summary_time_custom_sans, R.id.calendar_summary_day_custom_sans, R.id.calendar_summary_date_custom_sans},
                {R.id.calendar_summary_time_custom_serif, R.id.calendar_summary_day_custom_serif, R.id.calendar_summary_date_custom_serif},
                {R.id.calendar_summary_time_custom_mono, R.id.calendar_summary_day_custom_mono, R.id.calendar_summary_date_custom_mono}
        };
        boolean hideSummaryLine = prefs.getBoolean(HIDE_SUMMARY_LINE, false);
        // The summary container also owns the calendar grid. Never hide this parent;
        // hide only the individual clock/day/date rows below.
        calendar.setViewVisibility(R.id.calendar_summary_container, android.view.View.VISIBLE);
        String customFontUri = prefs.getString(CUSTOM_FONT_URI, "");
        String[] summaryValues = {summaryTime, summaryDay, summaryDate};
        for (int i = 0; i < summaryRows.length; i++) {
            boolean selected = summaryFaces[i].equals(summaryFace);
            calendar.setViewVisibility(summaryRows[i], selected && !hideSummaryLine ? android.view.View.VISIBLE : android.view.View.GONE);
            for (int j = 0; j < 3; j++) {
                int textId = summaryTextIds[i][j], imageId = summaryImageIds[i][j];
                calendar.setTextViewText(textId, summaryValues[j]);
                calendar.setTextViewTextSize(textId, 2, summarySizes[j]);
                calendar.setTextColor(textId, summaryColor);
                calendar.setViewPadding(textId, 0, 0, j == 0 ? Math.round(gap * context.getResources().getDisplayMetrics().density) : 0, 0);
                Bitmap customSummary = customFontUri != null && !customFontUri.isEmpty()
                        ? renderCustomFont(context, customFontUri, summaryValues[j], summarySizes[j], summaryColor)
                        : (isExtraTypeface(summaryTypefaceFace)
                            ? renderTypefaceText(context, summaryValues[j], summarySizes[j], summaryColor, selectedTypeface(context, summaryTypefaceFace, ""))
                            : ("roboto_condensed".equals(summaryTypefaceFace)
                                ? renderTypefaceText(context, summaryValues[j], summarySizes[j], summaryColor, Typeface.create("sans-serif-condensed", Typeface.NORMAL)) : null));
                if (customSummary != null) {
                    calendar.setImageViewBitmap(imageId, customSummary);
                    calendar.setViewVisibility(textId, android.view.View.GONE);
                    calendar.setViewVisibility(imageId, selected && !hideSummaryLine ? android.view.View.VISIBLE : android.view.View.GONE);
                    calendar.setViewPadding(imageId, 0, 0, j == 0 ? Math.round(gap * context.getResources().getDisplayMetrics().density) : 0, 0);
                } else {
                    calendar.setViewVisibility(textId, android.view.View.VISIBLE);
                    calendar.setViewVisibility(imageId, android.view.View.GONE);
                }
            }
        }
        float density = context.getResources().getDisplayMetrics().density;
        // No artificial inset at the top of the widget. The calendar starts flush
        // with the widget host; retain only a small bottom breathing space.
        calendar.setViewPadding(R.id.calendar_content, 0, 0, 0,
                hideSummaryLine ? 0 : Math.round(2 * density));
        calendar.setInt(R.id.calendar_grid_area, "setBackgroundResource", alphaPanelDrawable(100 - prefs.getInt(CALENDAR_AREA_ALPHA, 100)));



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
                    widgetShadow ? R.layout.widget_calendar_weekday_shadow : R.layout.widget_calendar_weekday);
            weekdayView.setTextViewText(R.id.calendar_weekday, weekday);
            weekdayView.setTextColor(R.id.calendar_weekday, Color.WHITE);
            int calendarTextSize = Math.max(10, Math.min(23, prefs.getInt(CALENDAR_FONT_SIZE, 13)));
            int weekdaySize = Math.max(8, Math.min(28, prefs.getInt(CALENDAR_WEEKDAY_SIZE, Math.max(9, calendarTextSize - 3))));
            weekdayView.setTextViewTextSize(R.id.calendar_weekday, 2, weekdaySize);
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
                    widgetShadow ? R.layout.widget_calendar_days_shadow : R.layout.widget_calendar_days);

            dayView.setTextViewText(
                    R.id.calendar_date,
                    String.valueOf(date.get(Calendar.DAY_OF_MONTH)));
            dayView.setTextColor(R.id.calendar_date, Color.WHITE);
            int dateSize = Math.max(10, Math.min(23, prefs.getInt(CALENDAR_FONT_SIZE, 13)));
            dayView.setTextViewTextSize(R.id.calendar_date, 2, dateSize);

            boolean isToday =
                    date.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                    && date.get(Calendar.DAY_OF_YEAR)
                    == today.get(Calendar.DAY_OF_YEAR);

            if (isToday) {
                dayView.setInt(R.id.calendar_date, "setBackgroundResource", R.drawable.calendar_today_bg);
                dayView.setInt(R.id.calendar_date_shadow, "setBackgroundResource", R.drawable.calendar_today_bg);
            }

            int row = i < 7
                    ? R.id.calendar_row_one
                    : R.id.calendar_row_two;

            calendar.addView(row, dayView);
        }

        return calendar;
    }




    private static int alphaPanelDrawable(int alphaPercent) {
        int bucket = Math.max(0, Math.min(10, Math.round(alphaPercent / 10f)));
        switch (bucket) {
            case 0: return R.drawable.panel_alpha_00;
            case 1: return R.drawable.panel_alpha_10;
            case 2: return R.drawable.panel_alpha_20;
            case 3: return R.drawable.panel_alpha_30;
            case 4: return R.drawable.panel_alpha_40;
            case 5: return R.drawable.panel_alpha_50;
            case 6: return R.drawable.panel_alpha_60;
            case 7: return R.drawable.panel_alpha_70;
            case 8: return R.drawable.panel_alpha_80;
            case 9: return R.drawable.panel_alpha_90;
            default: return R.drawable.panel_alpha_100;
        }
    }

    private static int itemBoxDrawable(int alpha, int radius) {
        int a = alpha <= 9 ? 4 : alpha <= 29 ? 3 : alpha <= 49 ? 2 : alpha <= 74 ? 1 : 0;
        int[][] ids = {
            {R.drawable.item_box_a0_r0,R.drawable.item_box_a0_r1,R.drawable.item_box_a0_r2,R.drawable.item_box_a0_r3,R.drawable.item_box_a0_r4},
            {R.drawable.item_box_a1_r0,R.drawable.item_box_a1_r1,R.drawable.item_box_a1_r2,R.drawable.item_box_a1_r3,R.drawable.item_box_a1_r4},
            {R.drawable.item_box_a2_r0,R.drawable.item_box_a2_r1,R.drawable.item_box_a2_r2,R.drawable.item_box_a2_r3,R.drawable.item_box_a2_r4},
            {R.drawable.item_box_a3_r0,R.drawable.item_box_a3_r1,R.drawable.item_box_a3_r2,R.drawable.item_box_a3_r3,R.drawable.item_box_a3_r4},
            {R.drawable.item_box_a4_r0,R.drawable.item_box_a4_r1,R.drawable.item_box_a4_r2,R.drawable.item_box_a4_r3,R.drawable.item_box_a4_r4}
        };
        return ids[a][radius];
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
