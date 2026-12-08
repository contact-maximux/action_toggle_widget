package com.notepad.actiontoggle;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SettingsActivity extends Activity {

    private final List<String> order = new ArrayList<>();
    private LinearLayout orderBox;
    private int iconSize;

    private static final int ABOVE_ID = 101;
    private static final int BELOW_ID = 102;
    private static final int CALENDAR_ONLY_ID = 201;
    private static final int ACTIONS_ONLY_ID = 202;
    private static final int BOTH_ID = 203;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        android.content.SharedPreferences prefs =
                getSharedPreferences(ToggleWidgetProvider.PREFS, MODE_PRIVATE);

        String saved = prefs.getString(
                ToggleWidgetProvider.ORDER,
                "brightness,flashlight,bluetooth,mobile_data,location");

        order.addAll(Arrays.asList(saved.split(",")));
        for (String id : ToggleWidgetProvider.IDS) {
            if (!order.contains(id)) order.add(id);
        }

        iconSize = Math.max(20, Math.min(48,
                prefs.getInt(ToggleWidgetProvider.SIZE, 32)));

        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(20));
        root.setBackgroundColor(0xFFFAFAFA);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Widget settings");
        title.setTextSize(22);
        title.setTextColor(0xFF222222);
        root.addView(title);

        // Display mode.
        addSectionTitle(root, "Show in widget");

        RadioGroup displayMode = new RadioGroup(this);
        displayMode.setOrientation(RadioGroup.VERTICAL);

        RadioButton calendarOnly = new RadioButton(this);
        calendarOnly.setId(CALENDAR_ONLY_ID);
        calendarOnly.setText("Calendar only");
        displayMode.addView(calendarOnly);

        RadioButton actionsOnly = new RadioButton(this);
        actionsOnly.setId(ACTIONS_ONLY_ID);
        actionsOnly.setText("Action buttons only");
        displayMode.addView(actionsOnly);

        RadioButton both = new RadioButton(this);
        both.setId(BOTH_ID);
        both.setText("Calendar and action buttons");
        displayMode.addView(both);

        String savedMode = getPrefs().getString(
                ToggleWidgetProvider.DISPLAY_MODE, "both");

        displayMode.check("calendar".equals(savedMode)
                ? CALENDAR_ONLY_ID
                : "actions".equals(savedMode)
                ? ACTIONS_ONLY_ID : BOTH_ID);

        displayMode.setOnCheckedChangeListener((group, checkedId) -> {
            String mode = checkedId == CALENDAR_ONLY_ID
                    ? "calendar"
                    : checkedId == ACTIONS_ONLY_ID ? "actions" : "both";

            getPrefs().edit()
                    .putString(ToggleWidgetProvider.DISPLAY_MODE, mode)
                    .apply();
            ToggleWidgetProvider.updateAll(this);
        });
        root.addView(displayMode);

        // Calendar position.
        addSectionTitle(root, "Calendar position");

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

        String savedPosition = getPrefs().getString(
                ToggleWidgetProvider.CALENDAR_POSITION, "above");

        calendarPosition.check("below".equals(savedPosition)
                ? BELOW_ID : ABOVE_ID);

        calendarPosition.setOnCheckedChangeListener((group, checkedId) -> {
            String position = checkedId == BELOW_ID ? "below" : "above";
            getPrefs().edit()
                    .putString(ToggleWidgetProvider.CALENDAR_POSITION, position)
                    .apply();
            ToggleWidgetProvider.updateAll(this);
        });
        root.addView(calendarPosition);

        // Monthly illustrated background.
        addSectionTitle(root, "Calendar background");

        CheckBox monthlyBackground = new CheckBox(this);
        monthlyBackground.setText("Use illustrated background for each month");
        monthlyBackground.setTextSize(14);
        monthlyBackground.setTextColor(0xFF333333);
        monthlyBackground.setChecked(getPrefs().getBoolean(
                ToggleWidgetProvider.MONTHLY_BACKGROUND, false));

        monthlyBackground.setOnCheckedChangeListener((button, checked) -> {
            getPrefs().edit()
                    .putBoolean(ToggleWidgetProvider.MONTHLY_BACKGROUND, checked)
                    .apply();
            ToggleWidgetProvider.updateAll(this);
        });
        root.addView(monthlyBackground);

        int transparencyValue = getPrefs().getInt(
                ToggleWidgetProvider.BACKGROUND_TRANSPARENCY, 25);

        TextView transparencyLabel = new TextView(this);
        transparencyLabel.setText(
                "Background image transparency: " + transparencyValue + "%");
        transparencyLabel.setTextSize(14);
        transparencyLabel.setTextColor(0xFF333333);
        transparencyLabel.setPadding(0, dp(8), 0, 0);
        root.addView(transparencyLabel);

        SeekBar transparency = new SeekBar(this);
        transparency.setMax(100);
        transparency.setProgress(transparencyValue);
        root.addView(transparency, fullWidth());

        transparency.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            SeekBar bar, int progress, boolean fromUser) {
                        transparencyLabel.setText(
                                "Background image transparency: " + progress + "%");
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar bar) { }

                    @Override
                    public void onStopTrackingTouch(SeekBar bar) {
                        getPrefs().edit()
                                .putInt(
                                        ToggleWidgetProvider.BACKGROUND_TRANSPARENCY,
                                        bar.getProgress())
                                .apply();
                        ToggleWidgetProvider.updateAll(SettingsActivity.this);
                    }
                });

        TextView transparencyNote = new TextView(this);
        transparencyNote.setText(
                "0% = fully visible image; 100% = image invisible.");
        transparencyNote.setTextSize(12);
        transparencyNote.setTextColor(0xFF777777);
        root.addView(transparencyNote);

        // Existing icon size setting.
        TextView sizeLabel = new TextView(this);
        sizeLabel.setText("Icon size: " + iconSize + " dp");
        sizeLabel.setTextSize(16);
        sizeLabel.setTextColor(0xFF222222);
        sizeLabel.setPadding(0, dp(20), 0, 0);
        root.addView(sizeLabel);

        SeekBar size = new SeekBar(this);
        size.setMax(28);
        size.setProgress(iconSize - 20);
        root.addView(size, fullWidth());

        size.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            SeekBar bar, int progress, boolean user) {
                        iconSize = progress + 20;
                        sizeLabel.setText("Icon size: " + iconSize + " dp");
                        if (user) saveAndUpdate();
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar bar) { }

                    @Override
                    public void onStopTrackingTouch(SeekBar bar) { }
                });

        // Existing icon ordering.
        TextView orderLabel = new TextView(this);
        orderLabel.setText("Icon sequence (move controls up or down)");
        orderLabel.setTextSize(16);
        orderLabel.setTextColor(0xFF222222);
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

        setContentView(scroll);
    }

    private void addSectionTitle(LinearLayout root, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(16);
        label.setTextColor(0xFF222222);
        label.setPadding(0, dp(20), 0, dp(8));
        root.addView(label);
    }

    private android.content.SharedPreferences getPrefs() {
        return getSharedPreferences(ToggleWidgetProvider.PREFS, MODE_PRIVATE);
    }

    private void renderOrder() {
        orderBox.removeAllViews();

        for (int i = 0; i < order.size(); i++) {
            final int index = i;

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView label = new TextView(this);
            label.setText(ToggleWidgetProvider.labelFor(order.get(i)));
            label.setTextSize(15);
            label.setTextColor(0xFF222222);

            row.addView(label, new LinearLayout.LayoutParams(0, dp(48), 1));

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
        getPrefs().edit()
                .putString(ToggleWidgetProvider.ORDER, String.join(",", order))
                .putInt(ToggleWidgetProvider.SIZE, iconSize)
                .apply();
        ToggleWidgetProvider.updateAll(this);
    }

    private LinearLayout.LayoutParams fullWidth() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
