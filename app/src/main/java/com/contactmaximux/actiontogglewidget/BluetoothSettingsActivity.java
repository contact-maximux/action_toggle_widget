package com.notepad.actiontoggle;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** A small Settings-style navigation flow for Connected devices > Connection preferences > Bluetooth. */
public class BluetoothSettingsActivity extends Activity {
    static final String EXTRA_INITIAL_PAGE = "initial_page";
    static final int PAGE_CONNECTED_DEVICES = 0;
    static final int PAGE_CONNECTION_PREFERENCES = 1;
    static final int PAGE_BLUETOOTH = 2;
    private static final int REQUEST_BLUETOOTH_PERMISSION = 43;
    private int page = PAGE_CONNECTED_DEVICES;
    private LinearLayout content;
    private Switch bluetoothSwitch;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            page = state.getInt("page", PAGE_CONNECTED_DEVICES);
        } else {
            int initialPage = getIntent().getIntExtra(EXTRA_INITIAL_PAGE, PAGE_CONNECTED_DEVICES);
            page = initialPage >= PAGE_CONNECTED_DEVICES && initialPage <= PAGE_BLUETOOTH
                    ? initialPage : PAGE_CONNECTED_DEVICES;
        }
        renderPage();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putInt("page", page);
        super.onSaveInstanceState(out);
    }

    @Override protected void onResume() {
        super.onResume();
        if (page == PAGE_BLUETOOTH && bluetoothSwitch != null) refreshBluetoothState();
    }

    @Override public void onBackPressed() {
        if (page > PAGE_CONNECTED_DEVICES) {
            page--;
            renderPage();
        } else {
            super.onBackPressed();
        }
    }

    private void renderPage() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(248, 249, 255));

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(8), dp(8), dp(20), dp(8));
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(36);
        back.setTextColor(Color.rgb(30, 31, 40));
        back.setGravity(Gravity.CENTER);
        toolbar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        back.setOnClickListener(v -> onBackPressed());
        TextView toolbarTitle = new TextView(this);
        toolbarTitle.setText("Settings");
        toolbarTitle.setTextSize(20);
        toolbarTitle.setTextColor(Color.rgb(30, 31, 36));
        toolbar.addView(toolbarTitle);
        root.addView(toolbar);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(20), dp(24), dp(24));
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        if (page == PAGE_CONNECTED_DEVICES) renderConnectedDevices();
        else if (page == PAGE_CONNECTION_PREFERENCES) renderConnectionPreferences();
        else renderBluetooth();
        setContentView(root);
    }

    private void renderConnectedDevices() {
        addPageTitle("Connected devices");
        addSubtitle("Manage connected devices and connection settings.");
        addRow("Connection preferences", "Bluetooth, driving mode, and other connection options", "›", () -> {
            page = PAGE_CONNECTION_PREFERENCES;
            renderPage();
        });
    }

    private void renderConnectionPreferences() {
        addPageTitle("Connection preferences");
        addSubtitle("Manage how your device connects to other devices.");
        addRow("Bluetooth", "Connect to nearby Bluetooth devices", "›", () -> {
            page = PAGE_BLUETOOTH;
            renderPage();
        });
    }

    private void renderBluetooth() {
        addPageTitle("Bluetooth");
        addSubtitle("Connection preferences  ›  Bluetooth");
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(20), dp(14), dp(18), dp(14));
        card.setBackground(roundBackground(Color.WHITE, 24));
        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        TextView label = new TextView(this);
        label.setText("Use Bluetooth");
        label.setTextSize(17);
        label.setTextColor(Color.rgb(30, 31, 36));
        textColumn.addView(label);
        TextView detail = new TextView(this);
        detail.setText("Turn Bluetooth on or off");
        detail.setTextSize(14);
        detail.setTextColor(Color.rgb(95, 98, 105));
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(4);
        textColumn.addView(detail, detailParams);
        card.addView(textColumn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bluetoothSwitch = new Switch(this);
        card.addView(bluetoothSwitch);
        content.addView(card, fullWidth());
        bluetoothSwitch.setOnCheckedChangeListener((button, checked) -> setBluetoothEnabled(checked));
        refreshBluetoothState();
    }

    private void setBluetoothEnabled(boolean enabled) {
        if (Build.VERSION.SDK_INT >= 33) {
            // Android 13+ does not allow ordinary apps to change the Bluetooth adapter state.
            bluetoothSwitch.setOnCheckedChangeListener(null);
            refreshBluetoothState();
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));
            } catch (Exception e) {
                Toast.makeText(this, "Open Bluetooth from system settings to change it.", Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            bluetoothSwitch.setOnCheckedChangeListener(null);
            refreshBluetoothState();
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQUEST_BLUETOOTH_PERMISSION);
            return;
        }
        BluetoothAdapter adapter = getBluetoothAdapter();
        if (adapter == null) {
            Toast.makeText(this, "Bluetooth is not available on this device.", Toast.LENGTH_SHORT).show();
            refreshBluetoothState();
            return;
        }
        try {
            boolean accepted = enabled ? adapter.enable() : adapter.disable();
            if (!accepted) Toast.makeText(this, "Could not change Bluetooth state.", Toast.LENGTH_SHORT).show();
        } catch (SecurityException e) {
            Toast.makeText(this, "Bluetooth permission is required.", Toast.LENGTH_SHORT).show();
        }
        bluetoothSwitch.postDelayed(this::refreshBluetoothState, 700);
    }

    private void refreshBluetoothState() {
        if (bluetoothSwitch == null) return;
        boolean enabled = false;
        BluetoothAdapter adapter = getBluetoothAdapter();
        try {
            if (adapter != null && (Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED)) {
                enabled = adapter.isEnabled();
            }
        } catch (SecurityException ignored) { }
        bluetoothSwitch.setOnCheckedChangeListener(null);
        bluetoothSwitch.setChecked(enabled);
        bluetoothSwitch.setEnabled(adapter != null);
        bluetoothSwitch.setOnCheckedChangeListener((button, checked) -> setBluetoothEnabled(checked));
    }

    private BluetoothAdapter getBluetoothAdapter() {
        BluetoothManager manager = (BluetoothManager) getSystemService(BLUETOOTH_SERVICE);
        return manager == null ? null : manager.getAdapter();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_BLUETOOTH_PERMISSION) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) setBluetoothEnabled(true);
            else refreshBluetoothState();
        }
    }

    private void addPageTitle(String value) {
        TextView title = new TextView(this);
        title.setText(value);
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
        title.setTextColor(Color.rgb(28, 29, 34));
        content.addView(title, fullWidth());
    }

    private void addSubtitle(String value) {
        TextView subtitle = new TextView(this);
        subtitle.setText(value);
        subtitle.setTextSize(14);
        subtitle.setTextColor(Color.rgb(95, 98, 105));
        LinearLayout.LayoutParams params = fullWidth();
        params.topMargin = dp(8);
        params.bottomMargin = dp(24);
        content.addView(subtitle, params);
    }

    private void addRow(String titleText, String summaryText, String trailing, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(16), dp(18), dp(16));
        row.setBackground(roundBackground(Color.WHITE, 24));
        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextSize(17);
        title.setTextColor(Color.rgb(30, 31, 36));
        textColumn.addView(title);
        TextView summary = new TextView(this);
        summary.setText(summaryText);
        summary.setTextSize(14);
        summary.setTextColor(Color.rgb(95, 98, 105));
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = dp(5);
        textColumn.addView(summary, summaryParams);
        row.addView(textColumn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView arrow = new TextView(this);
        arrow.setText(trailing);
        arrow.setTextSize(28);
        arrow.setTextColor(Color.rgb(90, 94, 103));
        row.addView(arrow);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params = fullWidth();
        params.bottomMargin = dp(10);
        content.addView(row, params);
    }

    private GradientDrawable roundBackground(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private LinearLayout.LayoutParams fullWidth() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
