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
import java.util.*;

public class SettingsActivity extends Activity {
    private final List<String> toggleOrder = new ArrayList<>();
    private final List<String> sectionOrder = new ArrayList<>(Arrays.asList("calendar", "controls", "agenda"));
    private LinearLayout toggleOrderBox, sectionOrderBox, hiddenEventsBox;
    private int iconSize;
    private static final int CALENDAR_PERMISSION_REQUEST = 620;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        android.content.SharedPreferences prefs = prefs();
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

        section(root, "Calendar appearance");
        addCheck(root, "Use illustrated background for each month", ToggleWidgetProvider.MONTHLY_BACKGROUND, false);
        addSeek(root, "Calendar image transparency", ToggleWidgetProvider.BACKGROUND_TRANSPARENCY, 100, 25, "%");

        section(root, "Agenda range and refresh");
        addChoice(root, "Show events in next", new String[]{"Today only", "2 days", "3 days", "7 days", "14 days", "30 days"}, ToggleWidgetProvider.AGENDA_DAYS, new String[]{"1","2","3","7","14","30"}, "1");
        addChoice(root, "Refresh interval", new String[]{"Every 6 hours", "Every 12 hours", "Every 24 hours"}, ToggleWidgetProvider.REFRESH_HOURS, new String[]{"6","12","24"}, "6");
        section(root, "Section spacing");
        addSeek(root, "Calendar bottom margin", "margin_calendar", 20, 6, " dp");
        addSeek(root, "Toggle controls bottom margin", "margin_controls", 20, 6, " dp");
        addSeek(root, "Agenda bottom margin", "margin_agenda", 20, 6, " dp");
        Button refresh = new Button(this); refresh.setText("Refresh widget now"); refresh.setOnClickListener(v -> ToggleWidgetProvider.updateAll(this)); root.addView(refresh);
        Button calendarPermission = new Button(this); calendarPermission.setText("Grant calendar access");
        calendarPermission.setOnClickListener(v -> requestCalendarPermission()); root.addView(calendarPermission);
        TextView googleNote = text("Google Tasks connection will be configured in a later step. This build includes the agenda area and integration placeholder.", 12, 0xFF69757D, false); root.addView(googleNote);

        section(root, "Agenda item style");
        addChoice(root, "Marker shape", new String[]{"Circle", "Rounded rectangle", "Pie"}, ToggleWidgetProvider.MARKER_SHAPE, new String[]{"circle","rectangle","pie"}, "circle");
        addChoice(root, "Marker position", new String[]{"Before text", "After text"}, ToggleWidgetProvider.MARKER_POSITION, new String[]{"first","last"}, "first");
        addChoice(root, "Checkbox position", new String[]{"Before item name", "After item name", "Hidden"}, ToggleWidgetProvider.CHECK_POSITION, new String[]{"first","last","hidden"}, "first");
        addSeekRange(root, "Agenda font size", ToggleWidgetProvider.AGENDA_FONT_SIZE, 10, 22, 13, " sp");
        addChoice(root, "Font face", new String[]{"Default", "Sans", "Serif", "Monospace"}, ToggleWidgetProvider.AGENDA_FONT_FACE, new String[]{"default","sans","serif","monospace"}, "default");
        addColorChoice(root, "Font color", ToggleWidgetProvider.AGENDA_FONT_COLOR, Color.WHITE);
        addCheck(root, "Text shadow", ToggleWidgetProvider.AGENDA_SHADOW, false);
        addSeek(root, "Line spacing", ToggleWidgetProvider.AGENDA_LINE_SPACING, 16, 2, " dp");
        addCheck(root, "Capitalize first letter of task/event", ToggleWidgetProvider.CAPITALIZE_ITEMS, true);

        section(root, "Toggle controls");
        TextView sizeLabel = text("Icon size: " + iconSize + " dp", 14, 0xFF333333, false); root.addView(sizeLabel);
        SeekBar size = new SeekBar(this); size.setMax(28); size.setProgress(iconSize - 20); root.addView(size, fullWidth());
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int p,boolean u){iconSize=p+20;sizeLabel.setText("Icon size: "+iconSize+" dp");if(u) saveToggleOrder();}
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        });
        toggleOrderBox = new LinearLayout(this); toggleOrderBox.setOrientation(LinearLayout.VERTICAL); root.addView(text("Toggle button order", 14, 0xFF333333, true)); root.addView(toggleOrderBox); renderToggleOrder();

        section(root, "Hidden calendar events");
        hiddenEventsBox = new LinearLayout(this); hiddenEventsBox.setOrientation(LinearLayout.VERTICAL); root.addView(hiddenEventsBox); renderHiddenEvents();

        TextView note = text("Android widgets have rendering and refresh limits. Calendar access is required to read events. Google Tasks sign-in and task completion will be connected after this UI build.", 12, 0xFF69757D, false);
        note.setPadding(0, dp(16), 0, dp(10)); root.addView(note);
        Button done = new Button(this); done.setText("Done"); done.setOnClickListener(v -> finish()); root.addView(done);
        setContentView(scroll);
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
        String[] labels={"White","Soft white","Mint","Blue","Amber"};
        int[] colors={Color.WHITE,0xFFFFF5F5,0xFF66CDAA,0xFF6699CC,0xFFFFC107};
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
