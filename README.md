# Action Toggle Widget

A minimal Android home-screen widget with a transparent background and a single row of controls for automatic brightness, flashlight, Bluetooth, mobile data, and location.

## Build

Open this project in Android Studio (or run it with Gradle) and build the `app` module. The project uses Android Gradle Plugin 8.7.3, compile SDK 35, and supports Android 6.0 (API 23) and newer.

Add **Action toggles** from the Android home-screen widget picker. Launch **Action Toggle Widget** to set the icon size (20–48 dp) and reorder icons with the up/down controls.

## Android platform limitations

Android restricts ordinary apps from changing some system controls directly. Automatic brightness asks the user to grant the app “Modify system settings” access. Flashlight asks for camera permission. Bluetooth can be switched directly only on older Android versions; Android 13 and newer open Bluetooth settings. Mobile data opens Android's internet connectivity panel, and location opens location settings, where the user can change the setting.
