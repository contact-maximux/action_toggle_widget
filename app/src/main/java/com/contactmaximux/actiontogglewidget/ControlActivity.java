package com.contactmaximux.actiontogglewidget;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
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
    private static final int REQUEST_BLUETOOTH = 42;
    private String control;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        control = getIntent().getStringExtra(EXTRA_CONTROL);
        if (control == null) { finish(); return; }
        runControl();
    }

    private void runControl() {
        switch (control) {
            case "brightness": toggleBrightness(); break;
            case "flashlight": toggleFlashlight(); break;
            case "bluetooth": toggleBluetooth(); break;
            case "mobile_data": openMobileDataControls(); break;
            case "location": openLocationControls(); break;
            default: finish();
        }
    }

    private void toggleBrightness() {
        if (!Settings.System.canWrite(this)) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(permission);
            finish();
            return;
        }
        try {
            int mode = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE);
            int next = mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                    ? Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL : Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
            Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, next);
        } catch (Exception ignored) { }
        refreshAndFinish();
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

    private void toggleBluetooth() {
        if (Build.VERSION.SDK_INT >= 33) {
            startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
            finish();
            return;
        }
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQUEST_BLUETOOTH);
            return;
        }
        try {
            BluetoothManager manager = (BluetoothManager) getSystemService(BLUETOOTH_SERVICE);
            BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
            if (adapter != null) {
                if (adapter.isEnabled()) adapter.disable(); else adapter.enable();
            }
        } catch (Exception ignored) { }
        refreshAndFinish();
    }

    private void openMobileDataControls() {
        if (Build.VERSION.SDK_INT >= 29) startActivity(new Intent("android.settings.panel.action.INTERNET_CONNECTIVITY"));
        else startActivity(new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS));
        finish();
    }

    private void openLocationControls() {
        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        finish();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) runControl();
        else refreshAndFinish();
    }

    private void refreshAndFinish() {
        ToggleWidgetProvider.updateAll(this);
        finish();
    }
}
