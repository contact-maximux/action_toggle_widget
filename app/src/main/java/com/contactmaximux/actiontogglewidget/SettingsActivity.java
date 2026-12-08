package com.notepad.actiontoggle;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import com.google.android.gms.auth.api.identity.AuthorizationClient;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.Scope;
import java.util.*;

public class SettingsActivity extends Activity {
    private final List<String> toggleOrder = new ArrayList<>();
    private final List<String> sectionOrder = new ArrayList<>(Arrays.asList("calendar", "controls", "agenda"));
    private LinearLayout toggleOrderBox, sectionOrderBox, hiddenEventsBox;
    private int iconSize;
    private static final int CALENDAR_PERMISSION_REQUEST = 620;
    private static final int GOOGLE_TASKS_AUTH_REQUEST = 621;
    private static final int FONT_PICKER_REQUEST = 622;
    private TextView customFontStatus;
    private AuthorizationClient googleAuthorizationClient;
    private TextView googleTasksStatus;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        android.content.SharedPreferences prefs = prefs();
        if (!prefs.getBoolean("things_theme_defaults_migrated", false)) {
            android.content.SharedPreferences.Editor migration = prefs.edit();
            migration.putInt(ToggleWidgetProvider.AGENDA_FONT_COLOR, Color.WHITE);
            if (!prefs.contains(ToggleWidgetProvider.AGENDA_FONT_SIZE)) migration.putInt(ToggleWidgetProvider.AGENDA_FONT_SIZE, 13);
            if (!prefs.contains(ToggleWidgetProvider.AGENDA_DAYS)) migration.putInt(ToggleWidgetProvider.AGENDA_DAYS, 2);
            if (!prefs.contains(ToggleWidgetProvider.CALENDAR_FONT_SIZE)) migration.putInt(ToggleWidgetProvider.CALENDAR_FONT_SIZE, 12);
            if (!prefs.contains(ToggleWidgetProvider.SUMMARY_TIME_SIZE)) migration.putInt(ToggleWidgetProvider.SUMMARY_TIME_SIZE, 23);
            if (!prefs.contains(ToggleWidgetProvider.SUMMARY_DAY_SIZE)) migration.putInt(ToggleWidgetProvider.SUMMARY_DAY_SIZE, 14);
            if (!prefs.contains(ToggleWidgetProvider.SUMMARY_DATE_SIZE)) migration.putInt(ToggleWidgetProvider.SUMMARY_DATE_SIZE, 13);
            if (!prefs.contains("margin_calendar")) migration.putInt("margin_calendar", 0);
            if (!prefs.contains("margin_controls")) migration.putInt("margin_controls", 0);
            if (!prefs.contains("margin_agenda")) migration.putInt("margin_agenda", 0);
            migration.putBoolean("things_theme_defaults_migrated", true).apply();
        }
        if (!prefs.getBoolean("v9_compact_defaults_migrated", false)) {
            android.content.SharedPreferences.Editor e = prefs.edit();
            if (prefs.getInt(ToggleWidgetProvider.AGENDA_DAYS, 7) == 7) e.putInt(ToggleWidgetProvider.AGENDA_DAYS, 2);
            if (prefs.getInt(ToggleWidgetProvider.AGENDA_FONT_SIZE, 18) == 18 || prefs.getInt(ToggleWidgetProvider.AGENDA_FONT_SIZE, 24) == 24) e.putInt(ToggleWidgetProvider.AGENDA_FONT_SIZE, 13);
            if (prefs.getInt(ToggleWidgetProvider.CALENDAR_FONT_SIZE, 16) == 16) e.putInt(ToggleWidgetProvider.CALENDAR_FONT_SIZE, 12);
            if (prefs.getInt(ToggleWidgetProvider.SUMMARY_FONT_SIZE, 17) == 17) e.putInt(ToggleWidgetProvider.SUMMARY_TIME_SIZE, 23);
            if (!prefs.contains(ToggleWidgetProvider.SUMMARY_DAY_SIZE)) e.putInt(ToggleWidgetProvider.SUMMARY_DAY_SIZE, 14);
            if (!prefs.contains(ToggleWidgetProvider.SUMMARY_DATE_SIZE)) e.putInt(ToggleWidgetProvider.SUMMARY_DATE_SIZE, 13);
            if (prefs.getInt("margin_calendar", 6) == 6) e.putInt("margin_calendar", 0);
            if (prefs.getInt("margin_controls", 6) == 6) e.putInt("margin_controls", 0);
            if (prefs.getInt("margin_agenda", 6) == 6) e.putInt("margin_agenda", 0);
            e.putBoolean("v9_compact_defaults_migrated", true).apply();
        }
        Object savedOrderValue = prefs.getAll().get(ToggleWidgetProvider.ORDER);
        String saved = savedOrderValue == null ? "brightness,flashlight,bluetooth,mobile_data,location" : String.valueOf(savedOrderValue);
        toggleOrder.addAll(Arrays.asList(saved.split(",")));
        for (String id : ToggleWidgetProvider.IDS) if (!toggleOrder.contains(id)) toggleOrder.add(id);
        Object savedSectionValue = prefs.getAll().get(ToggleWidgetProvider.SECTION_ORDER);
        String savedSections = savedSectionValue == null ? "calendar,controls,agenda" : String.valueOf(savedSectionValue);
        sectionOrder.clear();
        for (String id : savedSections.split(",")) if (Arrays.asList("calendar", "controls", "agenda").contains(id) && !sectionOrder.contains(id)) sectionOrder.add(id);
        for (String id : Arrays.asList("calendar", "controls", "agenda")) if (!sectionOrder.contains(id)) sectionOrder.add(id);
        // V17: keep calendar artwork independent from the transparent widget/card setting.
        // Enable the monthly illustration by default only when the user has never chosen a value.
        if (!prefs.getBoolean("v17_calendar_artwork_defaults_migrated", false)) {
            android.content.SharedPreferences.Editor e = prefs.edit();
            if (!prefs.contains(ToggleWidgetProvider.MONTHLY_BACKGROUND)) {
                e.putBoolean(ToggleWidgetProvider.MONTHLY_BACKGROUND, true);
            }
            e.putBoolean("v17_calendar_artwork_defaults_migrated", true).apply();
        }
        // V15: apply the requested widget defaults once, including for existing installs.
        if (!prefs.getBoolean("v15_widget_defaults_migrated", false)) {
            prefs.edit()
                    .putBoolean(ToggleWidgetProvider.TRANSPARENT_BACKGROUND, true)
                    .putInt(ToggleWidgetProvider.AGENDA_FONT_SIZE, 16)
                    .putString(ToggleWidgetProvider.AGENDA_FONT_FACE, "roboto_condensed")
                    .putInt(ToggleWidgetProvider.AGENDA_FONT_COLOR, Color.WHITE)
                    .putInt(ToggleWidgetProvider.LATER_FONT_SIZE, 16)
                    .putString(ToggleWidgetProvider.LATER_FONT_FACE, "roboto_condensed")
                    .putInt(ToggleWidgetProvider.LATER_FONT_COLOR, Color.WHITE)
                    .putInt(ToggleWidgetProvider.LATER_HEADER_SIZE, 24)
                    .putInt(ToggleWidgetProvider.CALENDAR_FONT_SIZE, 13)
                    .putInt(ToggleWidgetProvider.AGENDA_DAYS, 2)
                    .putInt(ToggleWidgetProvider.MAX_TASK_ITEMS, 5)
                    .putInt(ToggleWidgetProvider.MAX_EVENT_ITEMS, 5)
                    .putBoolean(ToggleWidgetProvider.HIDE_MARKER, true)
                    .putInt(ToggleWidgetProvider.MARKER_SIZE, 24)
                    .putInt(ToggleWidgetProvider.ITEM_VERTICAL_PADDING, 4)
                    .putBoolean(ToggleWidgetProvider.HIDE_COMPLETED_TASKS, true)
                    .putBoolean(ToggleWidgetProvider.WIDGET_TEXT_SHADOW, false)
                    .putBoolean(ToggleWidgetProvider.AGENDA_SHADOW, false)
                    .putBoolean("v15_widget_defaults_migrated", true)
                    .apply();
            ToggleWidgetProvider.updateAll(this);
        }
        iconSize = Math.max(20, Math.min(48, prefs.getInt(ToggleWidgetProvider.SIZE, 32)));
        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(16), dp(18), dp(24)); root.setBackgroundColor(0xFFF5F6F7);
        scroll.addView(root);
        TextView title = text("Widget settings", 23, 0xFF20262B, true); root.addView(title);
        TextView subtitle = text("Calendar · Controls · Agenda", 13, 0xFF68747D, false); root.addView(subtitle);

        section(root, "Widget sections");
        addCheck(root, "Show calendar", ToggleWidgetProvider.SHOW_CALENDAR,
                !"actions".equals(prefs().getString(ToggleWidgetProvider.DISPLAY_MODE, "both")));
        addCheck(root, "Show five toggle controls", ToggleWidgetProvider.SHOW_CONTROLS,
                !"calendar".equals(prefs().getString(ToggleWidgetProvider.DISPLAY_MODE, "both")));
        addCheck(root, "Show agenda (tasks and events)", ToggleWidgetProvider.SHOW_AGENDA, true);
        sectionOrderBox = new LinearLayout(this); sectionOrderBox.setOrientation(LinearLayout.VERTICAL); root.addView(sectionOrderBox);
        renderOrder(sectionOrder, sectionOrderBox, new String[]{"Calendar", "Toggle controls", "Agenda"}, "section_order");

        section(root, "Widget appearance · Things-inspired light style");
        addCheck(root, "Make widget background completely transparent", ToggleWidgetProvider.TRANSPARENT_BACKGROUND, true);
        section(root, "Calendar appearance");
        addCheck(root, "Use illustrated background for each month", ToggleWidgetProvider.MONTHLY_BACKGROUND, true);
        addSeek(root, "Calendar image transparency", ToggleWidgetProvider.BACKGROUND_TRANSPARENCY, 100, 25, "%");
        addSeekRange(root, "Calendar date font size", ToggleWidgetProvider.CALENDAR_FONT_SIZE, 10, 23, 13, " sp");
        addSeekRange(root, "Calendar weekday name font size", ToggleWidgetProvider.CALENDAR_WEEKDAY_SIZE, 8, 28, 10, " sp");
        addChoice(root, "Time format", new String[]{"12-hour (AM / PM)", "24-hour"}, ToggleWidgetProvider.CLOCK_TIME_FORMAT, new String[]{"12", "24"}, "12");
        addSeekRange(root, "Clock font size", ToggleWidgetProvider.SUMMARY_TIME_SIZE, 10, 72, 23, " sp");
        addSeekRange(root, "Day font size", ToggleWidgetProvider.SUMMARY_DAY_SIZE, 10, 28, 14, " sp");
        addSeekRange(root, "Date font size", ToggleWidgetProvider.SUMMARY_DATE_SIZE, 10, 28, 13, " sp");
        addChoice(root, "Time · day · date font face", new String[]{"Default", "Sans", "Serif", "Monospace", "Roboto Condensed", "Work Sans Light", "Work Sans Regular", "Gobold Blocky (system equivalent)", "Roboto Condensed Light"}, ToggleWidgetProvider.SUMMARY_FONT_FACE, new String[]{"default", "sans", "serif", "monospace", "roboto_condensed", "worksans_light", "worksans_regular", "gobold_blocky", "roboto_condensed_light"}, "default");
        addColorChoice(root, "Time · day · date font colour", ToggleWidgetProvider.SUMMARY_FONT_COLOR, Color.WHITE);
        addCheck(root, "Hide clock / day / date line", ToggleWidgetProvider.HIDE_SUMMARY_LINE, false);
        addSeek(root, "Space between clock and day/date", ToggleWidgetProvider.SUMMARY_GAP, 32, 8, " dp");
        addSeek(root, "Calendar grid area transparency", ToggleWidgetProvider.CALENDAR_AREA_ALPHA, 100, 100, "%");
        TextView calendarLayoutNote = text("Time, day and date now appear together in one horizontal line above the calendar", 12, 0xFF68747D, false); root.addView(calendarLayoutNote);

        section(root, "Agenda range and refresh");
        addChoice(root, "Show events in next", new String[]{"Today only", "2 days", "3 days", "7 days", "14 days", "30 days"}, ToggleWidgetProvider.AGENDA_DAYS, new String[]{"1","2","3","7","14","30"}, "2");
        addChoice(root, "Maximum Google Tasks shown", new String[]{"Unlimited", "3", "5", "10", "15", "20"}, ToggleWidgetProvider.MAX_TASK_ITEMS, new String[]{"-1","3","5","10","15","20"}, "5");
        addChoice(root, "Maximum calendar events shown", new String[]{"Unlimited", "3", "5", "10", "15", "20"}, ToggleWidgetProvider.MAX_EVENT_ITEMS, new String[]{"-1","3","5","10","15","20"}, "5");
        addChoice(root, "Refresh interval", new String[]{"Every 6 hours", "Every 12 hours", "Every 24 hours"}, ToggleWidgetProvider.REFRESH_HOURS, new String[]{"6","12","24"}, "6");
        section(root, "Section spacing");
        addSeek(root, "Calendar bottom margin", "margin_calendar", 20, 0, " dp");
        addSeek(root, "Toggle controls bottom margin", "margin_controls", 20, 0, " dp");
        addSeek(root, "Agenda bottom margin", "margin_agenda", 20, 0, " dp");
        Button refresh = new Button(this); refresh.setText("Refresh widget now"); refresh.setOnClickListener(v -> ToggleWidgetProvider.updateAll(this)); root.addView(refresh);
        Button calendarPermission = new Button(this); calendarPermission.setText("Grant calendar access");
        calendarPermission.setOnClickListener(v -> requestCalendarPermission()); root.addView(calendarPermission);
        section(root, "Google Tasks");
        googleTasksStatus = text(GoogleTasksManager.isConnected(this)
                ? "Google Tasks connected · cached tasks shown in the agenda"
                : "Not connected · connect your Google account to load tasks", 13, 0xFF69757D, false);
        root.addView(googleTasksStatus);
        Button googleTasksButton = new Button(this);
        googleTasksButton.setText("Connect / refresh Google Tasks");
        googleTasksButton.setOnClickListener(v -> connectGoogleTasks());
        root.addView(googleTasksButton, fullWidth());

        section(root, "Custom font file");
        customFontStatus = text(customFontLabel(), 13, 0xFF68747D, false); root.addView(customFontStatus);
        Button chooseFont = new Button(this); chooseFont.setText("Choose .TTF / .OTF font file");
        chooseFont.setOnClickListener(v -> chooseCustomFont()); root.addView(chooseFont, fullWidth());
        Button resetFont = new Button(this); resetFont.setText("Use built-in font");
        resetFont.setOnClickListener(v -> { save(ToggleWidgetProvider.CUSTOM_FONT_URI, ""); deleteCustomFontCache(); customFontStatus.setText("Using built-in font"); }); root.addView(resetFont, fullWidth());

        section(root, "Agenda item style");
        addChoice(root, "Calendar/task-list colour circle position", new String[]{"Before title", "After title"}, ToggleWidgetProvider.MARKER_POSITION, new String[]{"first","last"}, "first");
        addCheck(root, "Hide filled colour circle", ToggleWidgetProvider.HIDE_MARKER, true);
        addSeekRange(root, "Filled colour circle size", ToggleWidgetProvider.MARKER_SIZE, 12, 64, 24, " dp");
        addChoice(root, "Checkbox position", new String[]{"Before item name", "After item name", "Hidden"}, ToggleWidgetProvider.CHECK_POSITION, new String[]{"first","last","hidden"}, "first");
        addSeekRange(root, "Today task / event font size", ToggleWidgetProvider.AGENDA_FONT_SIZE, 10, 23, 16, " sp");
        addChoice(root, "Font face", new String[]{"Default", "Sans", "Serif", "Monospace", "Roboto Condensed", "Work Sans Light", "Work Sans Regular", "Gobold Blocky (system equivalent)", "Roboto Condensed Light"}, ToggleWidgetProvider.AGENDA_FONT_FACE, new String[]{"default", "sans", "serif", "monospace", "roboto_condensed", "worksans_light", "worksans_regular", "gobold_blocky", "roboto_condensed_light"}, "roboto_condensed");
        addColorChoice(root, "Today task / event font colour", ToggleWidgetProvider.AGENDA_FONT_COLOR, Color.WHITE);
        addColorChoice(root, "Overdue task font colour", ToggleWidgetProvider.OVERDUE_FONT_COLOR, 0xFFFF5252);
        section(root, "Later section style");
        addSeekRange(root, "Later heading font size", ToggleWidgetProvider.LATER_HEADER_SIZE, 10, 28, 24, " sp");
        addChoice(root, "Later heading font face", new String[]{"Default", "Sans", "Serif", "Monospace", "Roboto Condensed", "Work Sans Light", "Work Sans Regular", "Gobold Blocky (system equivalent)", "Roboto Condensed Light"}, ToggleWidgetProvider.LATER_HEADER_FACE, new String[]{"default", "sans", "serif", "monospace", "roboto_condensed", "worksans_light", "worksans_regular", "gobold_blocky", "roboto_condensed_light"}, "default");
        addColorChoice(root, "Later heading font colour", ToggleWidgetProvider.LATER_HEADER_COLOR, Color.WHITE);
        addSeekRange(root, "Later task / event font size", ToggleWidgetProvider.LATER_FONT_SIZE, 10, 23, 16, " sp");
        addChoice(root, "Later section font face", new String[]{"Default", "Sans", "Serif", "Monospace", "Roboto Condensed", "Work Sans Light", "Work Sans Regular", "Gobold Blocky (system equivalent)", "Roboto Condensed Light"}, ToggleWidgetProvider.LATER_FONT_FACE, new String[]{"default", "sans", "serif", "monospace", "roboto_condensed", "worksans_light", "worksans_regular", "gobold_blocky", "roboto_condensed_light"}, "roboto_condensed");
        addColorChoice(root, "Later section font colour", ToggleWidgetProvider.LATER_FONT_COLOR, Color.WHITE);
        addCheck(root, "Common text shadow (entire widget)", ToggleWidgetProvider.WIDGET_TEXT_SHADOW, false);
        addSeek(root, "Text shadow strength", ToggleWidgetProvider.TEXT_SHADOW_STRENGTH, 100, 60, "%");
        addDecimalSeek(root, "Text shadow blur", ToggleWidgetProvider.TEXT_SHADOW_BLUR, 200, 40, " dp");
        addDecimalSeek(root, "Text shadow spread", ToggleWidgetProvider.TEXT_SHADOW_SPREAD, 100, 10, " dp");
        addSeek(root, "Vertical padding around task / event text", ToggleWidgetProvider.ITEM_VERTICAL_PADDING, 8, 4, " dp");
        addCheck(root, "Keep each task / event on one line (truncate with …)", ToggleWidgetProvider.AGENDA_SINGLE_LINE, false);
        addCheck(root, "Hide date / time beside tasks and events", ToggleWidgetProvider.HIDE_AGENDA_DATES, false);
        addCheck(root, "Hide completed Google Tasks", ToggleWidgetProvider.HIDE_COMPLETED_TASKS, true);
        addCheck(root, "Capitalize first letter of task/event", ToggleWidgetProvider.CAPITALIZE_ITEMS, true);
        addSeek(root, "Task / event box transparency", ToggleWidgetProvider.ITEM_BOX_ALPHA, 100, 100, "%");
        addSeek(root, "Task / event box roundness", ToggleWidgetProvider.ITEM_BOX_ROUNDNESS, 4, 3, " / 4");
        addCheck(root, "Strikethrough completed Google Tasks", ToggleWidgetProvider.STRIKE_CHECKED_ITEMS, true);

        section(root, "Toggle controls");
        addColorChoice(root, "Toggle icon colour (off)", ToggleWidgetProvider.TOGGLE_ICON_COLOR, Color.WHITE);
        addColorChoice(root, "Toggle highlight colour (on)", ToggleWidgetProvider.TOGGLE_ACTIVE_COLOR, 0xFF4CAF50);
        addCheck(root, "Show subtle divider lines above and below controls", ToggleWidgetProvider.TOGGLE_DIVIDERS, true);
        TextView sizeLabel = text("Icon size: " + iconSize + " dp", 14, 0xFF333333, false); root.addView(sizeLabel);
        SeekBar size = new SeekBar(this); size.setMax(28); size.setProgress(iconSize - 20); root.addView(size, fullWidth());
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int p,boolean u){iconSize=p+20;sizeLabel.setText("Icon size: "+iconSize+" dp");if(u) saveToggleOrder();}
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        });
        toggleOrderBox = new LinearLayout(this); toggleOrderBox.setOrientation(LinearLayout.VERTICAL); root.addView(text("Toggle button order", 14, 0xFF333333, true)); root.addView(toggleOrderBox); renderToggleOrder();

        section(root, "Hidden calendar events");
        hiddenEventsBox = new LinearLayout(this); hiddenEventsBox.setOrientation(LinearLayout.VERTICAL); root.addView(hiddenEventsBox); renderHiddenEvents();

        TextView note = text("Android widgets have rendering and refresh limits. Calendar access is required for events. Google Tasks are cached for widget display; use Connect / refresh to sync and tap a task checkbox to complete it in Google Tasks.", 12, 0xFF69757D, false);
        note.setPadding(0, dp(16), 0, dp(10)); root.addView(note);
        Button done = new Button(this); done.setText("Done"); done.setOnClickListener(v -> finish()); root.addView(done);
        setContentView(scroll);
    }


    private void chooseCustomFont() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"});
        startActivityForResult(intent, FONT_PICKER_REQUEST);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        // Custom font picker result.
        if (requestCode == FONT_PICKER_REQUEST) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                Uri uri = data.getData();
                try {
                    try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) { }
                    try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                        if (in == null) throw new IllegalArgumentException("Unable to open font file");
                        android.graphics.Typeface.createFromFile(copyFontToCache(in));
                    }
                    save(ToggleWidgetProvider.CUSTOM_FONT_URI, uri.toString());
                    if (customFontStatus != null) {
                        customFontStatus.setText("Selected: " + (uri.getLastPathSegment() == null ? "Custom font" : uri.getLastPathSegment()));
                    }
                } catch (Exception e) {
                    Toast.makeText(this, "Could not load this font. Choose a valid TTF or OTF file.", Toast.LENGTH_LONG).show();
                }
            }
            return;
        }

        // Google Tasks authorization result.
        if (requestCode == GOOGLE_TASKS_AUTH_REQUEST) {
            if (resultCode != RESULT_OK || data == null || googleAuthorizationClient == null) {
                Toast.makeText(this, "Google Tasks permission was cancelled.", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                handleGoogleAuthorization(googleAuthorizationClient.getAuthorizationResultFromIntent(data));
            } catch (Exception e) {
                Toast.makeText(this, "Google authorization failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private java.io.File copyFontToCache(java.io.InputStream in) throws Exception {
        java.io.File f = new java.io.File(getFilesDir(), "widget_custom_font.ttf");
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) {
            byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) out.write(b,0,n);
        }
        return f;
    }
    private void deleteCustomFontCache() { new java.io.File(getFilesDir(), "widget_custom_font.ttf").delete(); }
    private String customFontLabel() {
        String uri = prefs().getString(ToggleWidgetProvider.CUSTOM_FONT_URI, "");
        return uri.isEmpty() ? "No custom font selected" : "Custom font selected · tap to choose another";
    }

    private void connectGoogleTasks() {
        googleAuthorizationClient = Identity.getAuthorizationClient(this);
        AuthorizationRequest request = AuthorizationRequest.builder()
                .setRequestedScopes(Collections.singletonList(new Scope(GoogleTasksManager.SCOPE)))
                .build();
        googleAuthorizationClient.authorize(request)
                .addOnSuccessListener(this, this::handleGoogleAuthorization)
                .addOnFailureListener(this, error -> Toast.makeText(this,
                        "Google authorization failed: " + error.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void handleGoogleAuthorization(AuthorizationResult result) {
        if (result.hasResolution()) {
            try {
                startIntentSenderForResult(result.getPendingIntent().getIntentSender(),
                        GOOGLE_TASKS_AUTH_REQUEST, null, 0, 0, 0);
            } catch (Exception e) {
                Toast.makeText(this, "Could not open Google permission screen: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
            return;
        }
        String token = result.getAccessToken();
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "Google did not return an access token.", Toast.LENGTH_LONG).show();
            return;
        }
        googleTasksStatus.setText("Syncing Google Tasks…");
        GoogleTasksManager.sync(this, token, (count, error) -> runOnUiThread(() -> {
            if (error != null) {
                googleTasksStatus.setText("Google Tasks sync failed: " + error.getMessage());
                Toast.makeText(this, "Google Tasks sync failed", Toast.LENGTH_LONG).show();
            } else {
                googleTasksStatus.setText("Connected · " + count + " open tasks cached in Today and Later");
                Toast.makeText(this, "Google Tasks synced: " + count + " open tasks", Toast.LENGTH_LONG).show();
            }
        }));
    }

    private void requestCalendarPermission() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, CALENDAR_PERMISSION_REQUEST);
        else { Toast.makeText(this, "Calendar access is already granted", Toast.LENGTH_SHORT).show(); ToggleWidgetProvider.updateAll(this); }
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==CALENDAR_PERMISSION_REQUEST){ToggleWidgetProvider.updateAll(this);Toast.makeText(this,g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED?"Calendar access granted":"Calendar access not granted",Toast.LENGTH_SHORT).show();}}

    private void addCheck(LinearLayout root,String label,String key,boolean def){CheckBox c=new CheckBox(this);c.setText(label);c.setTextColor(0xFF30383D);c.setTextSize(14);c.setChecked(prefs().getBoolean(key,def));c.setOnCheckedChangeListener((b,v)->save(key,v));root.addView(c);}
    private void addSeek(LinearLayout root,String label,String key,int max,int def,String suffix){int value=prefs().getInt(key,def);TextView t=text(label+": "+value+suffix,14,0xFF30383D,false);root.addView(t);SeekBar b=new SeekBar(this);b.setMax(max);b.setProgress(Math.max(0,Math.min(max,value)));root.addView(b,fullWidth());b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){t.setText(label+": "+p+suffix);if(u){save(key,p);}}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});}
    private void addSeekRange(LinearLayout root,String label,String key,int min,int max,int def,String suffix){
        int value=Math.max(min,Math.min(max,prefs().getInt(key,def)));
        TextView t=text(label+": "+value+suffix,14,0xFF30383D,false);root.addView(t);
        SeekBar b=new SeekBar(this);b.setMax(max-min);b.setProgress(value-min);root.addView(b,fullWidth());
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){int v=p+min;t.setText(label+": "+v+suffix);if(u)save(key,v);}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
    }
    private void addDecimalSeek(LinearLayout root, String label, String key, int maxTenths, int defTenths, String suffix) {
        int value = Math.max(0, Math.min(maxTenths, prefs().getInt(key, defTenths)));
        TextView t = text(label + ": " + String.format(Locale.US, "%.1f", value / 10f) + suffix, 14, 0xFF30383D, false); root.addView(t);
        SeekBar b = new SeekBar(this); b.setMax(maxTenths); b.setProgress(value); root.addView(b, fullWidth());
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { t.setText(label + ": " + String.format(Locale.US, "%.1f", p / 10f) + suffix); if (u) save(key, p); }
            public void onStartTrackingTouch(SeekBar s) {} public void onStopTrackingTouch(SeekBar s) {}
        });
    }

    private void addChoice(LinearLayout root, String label, String[] labels, String key, String[] values, String def) {
        TextView t = text(label, 14, 0xFF30383D, true);
        root.addView(t);
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels);
        sp.setAdapter(adapter);

        Object stored = prefs().getAll().get(key);
        String current = stored == null ? def : String.valueOf(stored);
        int index = Arrays.asList(values).indexOf(current);
        if (index < 0) index = Math.max(0, Arrays.asList(values).indexOf(def));
        sp.setSelection(index);
        sp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String selected = values[position];
                boolean integerPreference = stored instanceof Integer
                        || ToggleWidgetProvider.AGENDA_DAYS.equals(key)
                        || ToggleWidgetProvider.REFRESH_HOURS.equals(key)
                        || ToggleWidgetProvider.MAX_TASK_ITEMS.equals(key)
                        || ToggleWidgetProvider.MAX_EVENT_ITEMS.equals(key);
                if (integerPreference) {
                    try { prefs().edit().putInt(key, Integer.parseInt(selected)).apply(); }
                    catch (NumberFormatException e) { prefs().edit().putString(key, selected).apply(); }
                    if (ToggleWidgetProvider.REFRESH_HOURS.equals(key)) ToggleWidgetProvider.scheduleRefresh(SettingsActivity.this);
                    ToggleWidgetProvider.updateAll(SettingsActivity.this);
                } else {
                    save(key, selected);
                }
            }
        });
        root.addView(sp);
    }
    private void addRadio(LinearLayout root,String label,String[] labels,String key,String[] values,String def){addChoice(root,label,labels,key,values,def);}
    private void addColorChoice(LinearLayout root,String label,String key,int def){
        root.addView(text(label,14,0xFF30383D,true));
        String[] labels={"Charcoal","Soft black","Blue","Slate","White","Red","Orange","Green","Light grey"};
        int[] colors={0xFF292D32,0xFF454B52,0xFF3478F6,0xFF737B85,Color.WHITE,0xFFFF5252,0xFFFF9800,0xFF69D391,0xFFCCCCCC};
        Spinner sp=new Spinner(this);sp.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,labels));
        int current=prefs().getInt(key,def),idx=0;for(int i=0;i<colors.length;i++)if(colors[i]==current)idx=i;sp.setSelection(idx);
        sp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?>p){}public void onItemSelected(android.widget.AdapterView<?>p,View v,int pos,long id){prefs().edit().putInt(key,colors[pos]).apply();ToggleWidgetProvider.updateAll(SettingsActivity.this);}});root.addView(sp);
    }
    private void save(String key,Object value){android.content.SharedPreferences.Editor e=prefs().edit();if(value instanceof Boolean)e.putBoolean(key,(Boolean)value);else if(value instanceof Integer)e.putInt(key,(Integer)value);else e.putString(key,String.valueOf(value));e.apply();if(ToggleWidgetProvider.REFRESH_HOURS.equals(key))ToggleWidgetProvider.scheduleRefresh(this);ToggleWidgetProvider.updateAll(this);}
    private void renderToggleOrder(){toggleOrderBox.removeAllViews();for(int i=0;i<toggleOrder.size();i++){final int n=i;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);TextView t=text(ToggleWidgetProvider.labelFor(toggleOrder.get(i)),14,0xFF333333,false);row.addView(t,new LinearLayout.LayoutParams(0,dp(42),1));Button up=new Button(this);up.setText("↑");up.setEnabled(i>0);up.setOnClickListener(v->move(toggleOrder,n,-1,true));row.addView(up);Button down=new Button(this);down.setText("↓");down.setEnabled(i<toggleOrder.size()-1);down.setOnClickListener(v->move(toggleOrder,n,1,true));row.addView(down);toggleOrderBox.addView(row);}}
    private void renderOrder(List<String> list, LinearLayout box, String[] labels, String key) {
        if (box == null) return;
        box.removeAllViews();
        String[] ids = {"calendar", "controls", "agenda"};
        for (int i = 0; i < list.size(); i++) {
            final int n = i;
            int labelIndex = Arrays.asList(ids).indexOf(list.get(i));
            if (labelIndex < 0) continue;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView t = text(labels[labelIndex], 14, 0xFF333333, false);
            row.addView(t, new LinearLayout.LayoutParams(0, dp(42), 1));
            Button up = new Button(this); up.setText("↑"); up.setEnabled(i > 0);
            up.setOnClickListener(v -> move(list, n, -1, false)); row.addView(up);
            Button down = new Button(this); down.setText("↓"); down.setEnabled(i < list.size() - 1);
            down.setOnClickListener(v -> move(list, n, 1, false)); row.addView(down);
            box.addView(row);
        }
    }

    private void move(List<String> list,int i,int d,boolean toggle){String x=list.remove(i);list.add(i+d,x);if(toggle){renderToggleOrder();saveToggleOrder();}else{renderOrder(sectionOrder,sectionOrderBox,new String[]{"Calendar","Toggle controls","Agenda"},ToggleWidgetProvider.SECTION_ORDER);save(ToggleWidgetProvider.SECTION_ORDER,android.text.TextUtils.join(",",sectionOrder));}}
    private void saveToggleOrder(){prefs().edit().putString(ToggleWidgetProvider.ORDER,android.text.TextUtils.join(",",toggleOrder)).putInt(ToggleWidgetProvider.SIZE,iconSize).apply();ToggleWidgetProvider.updateAll(this);}
    private void renderHiddenEvents(){hiddenEventsBox.removeAllViews();String saved=prefs().getString(ToggleWidgetProvider.HIDDEN_EVENTS,"");if(saved.isEmpty()){hiddenEventsBox.addView(text("No hidden events",13,0xFF68747D,false));return;}for(String id:saved.split(",")){if(id.isEmpty())continue;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.addView(text(hiddenEventTitle(id),12,0xFF333333,false),new LinearLayout.LayoutParams(0,dp(42),1));Button restore=new Button(this);restore.setText("Show again");restore.setOnClickListener(v->{Set<String> ids=new LinkedHashSet<>(Arrays.asList(prefs().getString(ToggleWidgetProvider.HIDDEN_EVENTS,"").split(",")));ids.remove(id);prefs().edit().putString(ToggleWidgetProvider.HIDDEN_EVENTS,android.text.TextUtils.join(",",ids)).apply();renderHiddenEvents();ToggleWidgetProvider.updateAll(this);});row.addView(restore);hiddenEventsBox.addView(row);}}
    private String hiddenEventTitle(String id) {
        if (Build.VERSION.SDK_INT < 23 || checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return "Hidden calendar event";
        android.database.Cursor c = null;
        try {
            c = getContentResolver().query(android.provider.CalendarContract.Events.CONTENT_URI,
                    new String[]{android.provider.CalendarContract.Events.TITLE},
                    android.provider.CalendarContract.Events._ID + "=?", new String[]{id}, null);
            if (c != null && c.moveToFirst()) {
                String title = c.getString(0);
                return title == null ? "Untitled calendar event" : title;
            }
        } catch (Exception ignored) { } finally { if (c != null) c.close(); }
        return "Hidden calendar event (" + id + ")";
    }
    private void section(LinearLayout root,String label){
        TextView t=text(label,16,0xFF243447,true);
        t.setPadding(dp(14),dp(12),dp(14),dp(12));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xFFDCE7F2); bg.setCornerRadius(dp(9));
        bg.setStroke(dp(1), 0xFFC5D3E0); t.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=dp(16); lp.bottomMargin=dp(7);
        root.addView(t,lp);
    }
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,android.graphics.Typeface.BOLD);return t;}
    private android.content.SharedPreferences prefs(){return getSharedPreferences(ToggleWidgetProvider.PREFS,MODE_PRIVATE);}
    private LinearLayout.LayoutParams fullWidth(){return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
}
