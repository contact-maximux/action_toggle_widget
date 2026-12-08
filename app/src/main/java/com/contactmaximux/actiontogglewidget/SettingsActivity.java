package com.notepad.actiontoggle;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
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
    private AuthorizationClient googleAuthorizationClient;
    private TextView googleTasksStatus;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        android.content.SharedPreferences prefs = prefs();
        if (!prefs.getBoolean("things_theme_defaults_migrated", false)) {
            android.content.SharedPreferences.Editor migration = prefs.edit();
            migration.putInt(ToggleWidgetProvider.AGENDA_FONT_COLOR, Color.WHITE);
            if (prefs.getInt(ToggleWidgetProvider.AGENDA_FONT_SIZE, 13) < 22)
                migration.putInt(ToggleWidgetProvider.AGENDA_FONT_SIZE, 24);
            migration.putBoolean("things_theme_defaults_migrated", true).apply();
        }
        String saved = prefs.getString(ToggleWidgetProvider.ORDER, "brightness,flashlight,bluetooth,mobile_data,location");
        toggleOrder.addAll(Arrays.asList(saved.split(",")));
        for (String id : ToggleWidgetProvider.IDS) if (!toggleOrder.contains(id)) toggleOrder.add(id);
        String savedSections = prefs.getString(ToggleWidgetProvider.SECTION_ORDER, "calendar,controls,agenda");
        sectionOrder.clear(); sectionOrder.addAll(Arrays.asList(savedSections.split(",")));
        for (String id : Arrays.asList("calendar", "controls", "agenda")) if (!sectionOrder.contains(id)) sectionOrder.add(id);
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
        addCheck(root, "Make widget background completely transparent", ToggleWidgetProvider.TRANSPARENT_BACKGROUND, false);
        section(root, "Calendar appearance");
        addCheck(root, "Use illustrated background for each month", ToggleWidgetProvider.MONTHLY_BACKGROUND, false);
        addSeek(root, "Calendar image transparency", ToggleWidgetProvider.BACKGROUND_TRANSPARENCY, 100, 25, "%");
        addSeekRange(root, "Calendar date font size", ToggleWidgetProvider.CALENDAR_FONT_SIZE, 10, 23, 16, " sp");
        addChoice(root, "Clock time format", new String[]{"12-hour (AM / PM)", "24-hour"}, ToggleWidgetProvider.CLOCK_TIME_FORMAT, new String[]{"12", "24"}, "12");
        addChoice(root, "Clock font face", new String[]{"Default", "Sans", "Serif", "Monospace"}, ToggleWidgetProvider.CLOCK_FONT_FACE, new String[]{"default", "sans", "serif", "monospace"}, "default");
        addSeekRange(root, "Clock hour font size", ToggleWidgetProvider.CLOCK_HOUR_SIZE, 10, 23, 23, " sp");
        addSeekRange(root, "Clock minute font size", ToggleWidgetProvider.CLOCK_MINUTE_SIZE, 10, 23, 23, " sp");
        addSeekRange(root, "Day name (line 1) font size", ToggleWidgetProvider.DAY_LINE_SIZE, 10, 23, 16, " sp");
        addSeekRange(root, "Date (line 2) font size", ToggleWidgetProvider.DATE_LINE_SIZE, 10, 23, 18, " sp");
        addSeekRange(root, "Clock column width", ToggleWidgetProvider.CLOCK_WIDTH, 60, 140, 92, " dp");
        addSeek(root, "Clock area transparency", ToggleWidgetProvider.CLOCK_AREA_ALPHA, 100, 100, "%");
        addSeek(root, "Day / date area transparency", ToggleWidgetProvider.DATE_AREA_ALPHA, 100, 100, "%");
        addSeek(root, "Calendar grid area transparency", ToggleWidgetProvider.CALENDAR_AREA_ALPHA, 100, 100, "%");
        TextView calendarLayoutNote = text("Two-column layout · vertical clock on the left, today and month above the calendar on the right", 12, 0xFF68747D, false); root.addView(calendarLayoutNote);

        section(root, "Agenda range and refresh");
        addChoice(root, "Show events in next", new String[]{"Today only", "2 days", "3 days", "7 days", "14 days", "30 days"}, ToggleWidgetProvider.AGENDA_DAYS, new String[]{"1","2","3","7","14","30"}, "7");
        addChoice(root, "Refresh interval", new String[]{"Every 6 hours", "Every 12 hours", "Every 24 hours"}, ToggleWidgetProvider.REFRESH_HOURS, new String[]{"6","12","24"}, "6");
        section(root, "Section spacing");
        addSeek(root, "Calendar bottom margin", "margin_calendar", 20, 6, " dp");
        addSeek(root, "Toggle controls bottom margin", "margin_controls", 20, 6, " dp");
        addSeek(root, "Agenda bottom margin", "margin_agenda", 20, 6, " dp");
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

        section(root, "Agenda item style");
        addChoice(root, "Marker shape", new String[]{"Circle", "Rounded rectangle", "Pie"}, ToggleWidgetProvider.MARKER_SHAPE, new String[]{"circle","rectangle","pie"}, "circle");
        addChoice(root, "Marker position", new String[]{"Before text", "After text"}, ToggleWidgetProvider.MARKER_POSITION, new String[]{"first","last"}, "first");
        addChoice(root, "Checkbox position", new String[]{"Before item name", "After item name", "Hidden"}, ToggleWidgetProvider.CHECK_POSITION, new String[]{"first","last","hidden"}, "first");
        addSeekRange(root, "Today task / event font size", ToggleWidgetProvider.AGENDA_FONT_SIZE, 10, 23, 18, " sp");
        addChoice(root, "Font face", new String[]{"Default", "Sans", "Serif", "Monospace"}, ToggleWidgetProvider.AGENDA_FONT_FACE, new String[]{"default","sans","serif","monospace"}, "default");
        addColorChoice(root, "Today task / event font colour", ToggleWidgetProvider.AGENDA_FONT_COLOR, Color.WHITE);
        addColorChoice(root, "Overdue task font colour", ToggleWidgetProvider.OVERDUE_FONT_COLOR, 0xFFFF5252);
        section(root, "Later section style");
        addSeekRange(root, "Later task / event font size", ToggleWidgetProvider.LATER_FONT_SIZE, 10, 23, 18, " sp");
        addChoice(root, "Later section font face", new String[]{"Default", "Sans", "Serif", "Monospace"}, ToggleWidgetProvider.LATER_FONT_FACE, new String[]{"default","sans","serif","monospace"}, "default");
        addColorChoice(root, "Later section font colour", ToggleWidgetProvider.LATER_FONT_COLOR, Color.WHITE);
        addCheck(root, "Common text shadow (entire widget)", ToggleWidgetProvider.WIDGET_TEXT_SHADOW, false);
        addSeek(root, "Line spacing", ToggleWidgetProvider.AGENDA_LINE_SPACING, 16, 2, " dp");
        addCheck(root, "Capitalize first letter of task/event", ToggleWidgetProvider.CAPITALIZE_ITEMS, true);
        addSeek(root, "Task / event box transparency", ToggleWidgetProvider.ITEM_BOX_ALPHA, 100, 100, "%");
        addSeek(root, "Task / event box roundness", ToggleWidgetProvider.ITEM_BOX_ROUNDNESS, 4, 3, " / 4");
        addCheck(root, "Strikethrough completed Google Tasks", ToggleWidgetProvider.STRIKE_CHECKED_ITEMS, true);

        section(root, "Toggle controls");
        addColorChoice(root, "Toggle icon colour", ToggleWidgetProvider.TOGGLE_ICON_COLOR, Color.WHITE);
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

    @Override protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == GOOGLE_TASKS_AUTH_REQUEST) {
            if (resultCode != RESULT_OK || data == null || googleAuthorizationClient == null) {
                Toast.makeText(this, "Google Tasks permission was cancelled.", Toast.LENGTH_SHORT).show();
                return;
            }
            try { handleGoogleAuthorization(googleAuthorizationClient.getAuthorizationResultFromIntent(data)); }
            catch (Exception e) { Toast.makeText(this, "Google authorization failed: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
        }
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
    private void addChoice(LinearLayout root,String label,String[] labels,String key,String[] values,String def){TextView t=text(label,14,0xFF30383D,true);root.addView(t);Spinner sp=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,labels);sp.setAdapter(a);String v=prefs().getString(key,def);int idx=Arrays.asList(values).indexOf(v);sp.setSelection(Math.max(0,idx));sp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?>p){}public void onItemSelected(android.widget.AdapterView<?>p,View v,int pos,long id){save(key,values[pos]);}});root.addView(sp);}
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
    private void renderOrder(List<String> list,LinearLayout box,String[] labels,String key){box.removeAllViews();for(int i=0;i<list.size();i++){final int n=i;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);TextView t=text(labels[Arrays.asList("calendar","controls","agenda").indexOf(list.get(i))],14,0xFF333333,false);row.addView(t,new LinearLayout.LayoutParams(0,dp(42),1));Button up=new Button(this);up.setText("↑");up.setEnabled(i>0);up.setOnClickListener(v->move(list,n,-1,false));row.addView(up);Button down=new Button(this);down.setText("↓");down.setEnabled(i<list.size()-1);down.setOnClickListener(v->move(list,n,1,false));row.addView(down);box.addView(row);}}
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
    private void section(LinearLayout root,String label){TextView t=text(label,17,0xFF263238,true);t.setPadding(0,dp(20),0,dp(6));root.addView(t);}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,android.graphics.Typeface.BOLD);return t;}
    private android.content.SharedPreferences prefs(){return getSharedPreferences(ToggleWidgetProvider.PREFS,MODE_PRIVATE);}
    private LinearLayout.LayoutParams fullWidth(){return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
}
