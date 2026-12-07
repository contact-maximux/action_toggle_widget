
package com.notepad.actiontoggle;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.RadioGroup;
import android.widget.RadioButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SettingsActivity extends Activity {

    private final List<String> order = new ArrayList<>();

    private LinearLayout orderBox;
    private int iconSize;

    private static final int ABOVE_ID = 101;
    private static final int BELOW_ID = 102;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        android.content.SharedPreferences prefs =
                getSharedPreferences(
                        ToggleWidgetProvider.PREFS, MODE_PRIVATE);

        String saved = prefs.getString(
                ToggleWidgetProvider.ORDER,
                "brightness,flashlight,bluetooth,mobile_data,location");

        order.addAll(Arrays.asList(saved.split(",")));

        for (String id : ToggleWidgetProvider.IDS) {
            if (!order.contains(id)) order.add(id);
        }

        iconSize = prefs.getInt(
                ToggleWidgetProvider.SIZE, 32);

        buildScreen();
    }

    private void buildScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(20));
        root.setBackgroundColor(0xFFFAFAFA);

        TextView title = new TextView(this);
        title.setText("Widget settings");
        title.setTextSize(22);
        title.setTextColor(0xFF222222);
        root.addView(title);

        // Calendar position setting.
        TextView calendarLabel = new TextView(this);
        calendarLabel.setText("Calendar position");
        calendarLabel.setTextSize(16);
        calendarLabel.setTextColor(0xFF222222);
        calendarLabel.setPadding(0, dp(20), 0, dp(8));
        root.addView(calendarLabel);

        RadioGroup calendarPosition = new RadioGroup(this);
        calendarPosition.setOrientation(RadioGroup.VERTICAL);

        RadioButton above = new RadioButton(this);
        above.setId(ABOVE_ID);
        above.setText("Above toggle icons");

        RadioButton below = new RadioButton(this);
        below.setId(BELOW_ID);
        below.setText("Below toggle icons");

        calendarPosition.addView(above);
        calendarPosition.addView(below);

        String savedPosition = getSharedPreferences(
                ToggleWidgetProvider.PREFS, MODE_PRIVATE)
                .getString(
                        ToggleWidgetProvider.CALENDAR_POSITION,
                        "above");

        calendarPosition.check(
                "below".equals(savedPosition)
                        ? BELOW_ID : ABOVE_ID);

        calendarPosition.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    String position =
                            checkedId == BELOW_ID
                                    ? "below" : "above";

                    getSharedPreferences(
                            ToggleWidgetProvider.PREFS,
                            MODE_PRIVATE)
                            .edit()
                            .putString(
                                    ToggleWidgetProvider.CALENDAR_POSITION,
                                    position)
                            .apply();

                    ToggleWidgetProvider.updateAll(this);
                });

        root.addView(calendarPosition);

        // Existing icon size setting.
        TextView sizeLabel = new TextView(this);
        sizeLabel.setText("Icon size: " + iconSize + " dp");
        sizeLabel.setTextSize(16);
        sizeLabel.setPadding(0, dp(18), 0, 0);
        root.addView(sizeLabel);

        SeekBar size = new SeekBar(this);
        size.setMax(28);
        size.setProgress(iconSize - 20);

        root.addView(size, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        size.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

            @Override
            public void onProgressChanged(
                    SeekBar bar, int progress, boolean user) {

                iconSize = progress + 20;
                sizeLabel.setText(
                        "Icon size: " + iconSize + " dp");

                saveAndUpdate();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) { }

            @Override
            public void onStopTrackingTouch(SeekBar bar) { }
        });

        // Existing icon ordering.
        TextView orderLabel = new TextView(this);
        orderLabel.setText(
                "Icon sequence (move controls up or down)");
        orderLabel.setTextSize(16);
        orderLabel.setPadding(0, dp(20), 0, dp(8));
        root.addView(orderLabel);

        orderBox = new LinearLayout(this);
        orderBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(orderBox);

        renderOrder();

        TextView note = new TextView(this);
        note.setText(
                "Some actions open Android settings because Android restricts apps from changing them directly.");
        note.setTextSize(13);
        note.setTextColor(0xFF666666);
        note.setPadding(0, dp(18), 0, dp(12));
        root.addView(note);

        Button done = new Button(this);
        done.setText("Done");
        done.setOnClickListener(v -> finish());
        root.addView(done);

        setContentView(root);
    }

    private void renderOrder() {

        orderBox.removeAllViews();

        for (int i = 0; i < order.size(); i++) {

            final int index = i;

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView label = new TextView(this);
            label.setText(
                    ToggleWidgetProvider.labelFor(order.get(i)));
            label.setTextSize(15);

            row.addView(label,
                    new LinearLayout.LayoutParams(
                            0, dp(48), 1));

            Button up = new Button(this);
            up.setText("↑");
            up.setEnabled(i > 0);
            up.setMinWidth(dp(48));
            up.setOnClickListener(v -> move(index, -1));
            row.addView(up);

            Button down = new Button(this);
            down.setText("↓");
            down.setEnabled(i < order.size() - 1);
            down.setMinWidth(dp(48));
            down.setOnClickListener(v -> move(index, 1));
            row.addView(down);

            orderBox.addView(row);
        }
    }

    private void move(int index, int delta) {

        String item = order.remove(index);
        order.add(index + delta, item);

        renderOrder();
        saveAndUpdate();
    }

    private void saveAndUpdate() {

        getSharedPreferences(
                ToggleWidgetProvider.PREFS, MODE_PRIVATE)
                .edit()
                .putString(
                        ToggleWidgetProvider.ORDER,
                        String.join(",", order))
                .putInt(
                        ToggleWidgetProvider.SIZE,
                        iconSize)
                .apply();

        ToggleWidgetProvider.updateAll(this);
    }

    private int dp(int value) {
        return Math.round(
                value * getResources()
                        .getDisplayMetrics().density);
    }
}
