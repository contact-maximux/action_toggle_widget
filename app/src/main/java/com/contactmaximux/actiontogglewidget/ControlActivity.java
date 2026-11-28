package com.notepad.actiontoggle;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

public class ControlActivity extends Activity {
    static final String EXTRA_CONTROL = "control";
    private static final int REQUEST_CAMERA = 41;
    private static final int REQUEST_PHONE_STATE = 44;
    private static final int REQUEST_SETTINGS = 45;
    private String control;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        overridePendingTransition(0, 0);
        control = getIntent().getStringExtra(EXTRA_CONTROL);
        if (control == null) { finishWithoutAnimation(); return; }
        runControl();
    }

    private void runControl() {
        switch (control) {
            case "brightness": toggleBrightness(); break;
            case "flashlight": toggleFlashlight(); break;
            case "bluetooth": openBluetoothSettings(); break;
            case "mobile_data": openMobileDataControls(); break;
            case "location": openLocationControls(); break;
            default: finishWithoutAnimation();
        }
    }

    private void toggleBrightness() {
        if (!Settings.System.canWrite(this)) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivityForResult(permission, REQUEST_SETTINGS);
            overridePendingTransition(0, 0);
            return;
        }

        try {
            int mode = Settings.System.getInt(
                    getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE);

            int next = mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                    ? Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                    : Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;

            boolean wrote = Settings.System.putInt(
                    getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    next);

            // Refresh repeatedly in case the Settings provider applies the mode asynchronously.
            if (wrote) {
                scheduleWidgetRefresh(50);
                scheduleWidgetRefresh(250);
                scheduleWidgetRefresh(700);
                scheduleWidgetRefresh(1200);
            }
        } catch (SecurityException ignored) {
            // Refresh the widget from the actual system state rather than assuming success.
        } catch (RuntimeException ignored) {
            // Ignore provider/runtime failures.
        }

        refreshAndFinish();
    }

    private void scheduleWidgetRefresh(long delayMillis) {
        android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
        handler.postDelayed(() -> ToggleWidgetProvider.updateAll(this), delayMillis);
    }

    private void toggleFlashlight() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
            return;
        }
        try {
            CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
            String cameraId = null;
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics info = manager.getCameraCharacteristics(id);
                Boolean flash = info.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = info.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(flash) && (facing == null || facing == CameraCharacteristics.LENS_FACING_BACK)) { cameraId = id; break; }
            }
            if (cameraId != null) {
                boolean enabled = !getSharedPreferences(ToggleWidgetProvider.PREFS, MODE_PRIVATE).getBoolean(ToggleWidgetProvider.FLASH_STATE, false);
                manager.setTorchMode(cameraId, enabled);
                getSharedPreferences(ToggleWidgetProvider.PREFS, MODE_PRIVATE).edit().putBoolean(ToggleWidgetProvider.FLASH_STATE, enabled).apply();
            }
        } catch (Exception ignored) { }
        refreshAndFinish();
    }

    private void openBluetoothSettings() {
        Intent bluetooth = new Intent(this, BluetoothSettingsActivity.class);
        bluetooth.putExtra(BluetoothSettingsActivity.EXTRA_INITIAL_PAGE,
                BluetoothSettingsActivity.PAGE_BLUETOOTH);
        startActivity(bluetooth);
        finishWithoutAnimation();
    }

    private void openMobileDataControls() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE}, REQUEST_PHONE_STATE);
            return;
        }
        Intent panel;
        if (Build.VERSION.SDK_INT >= 29) {
            panel = new Intent("android.settings.panel.action.INTERNET_CONNECTIVITY");
        } else {
            panel = new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS);
        }
        startActivityForResult(panel, REQUEST_SETTINGS);
    }

    private void openLocationControls() {
        startActivityForResult(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), REQUEST_SETTINGS);
    }

    @Override public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SETTINGS) {
            if (Settings.System.canWrite(this) && "brightness".equals(control)) {
                toggleBrightness();
            } else {
                refreshAndFinish();
                if ("mobile_data".equals(control)) {
                    scheduleWidgetRefresh(300);
                    scheduleWidgetRefresh(1000);
                }
            }
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_CAMERA) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) toggleFlashlight();
            else refreshAndFinish();
        } else if (requestCode == REQUEST_PHONE_STATE) {
            openConnectivityPanel();
        }
    }

    private void openConnectivityPanel() {
        Intent panel = Build.VERSION.SDK_INT >= 29
                ? new Intent("android.settings.panel.action.INTERNET_CONNECTIVITY")
                : new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS);
        startActivityForResult(panel, REQUEST_SETTINGS);
    }

    private void refreshAndFinish() {
        ToggleWidgetProvider.updateAll(this);
        finishWithoutAnimation();
    }

    private void finishWithoutAnimation() {
        finish();
        overridePendingTransition(0, 0);
    }
}
