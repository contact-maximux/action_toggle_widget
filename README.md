# Action Toggle Widget

A configurable Android home-screen widget with three independently configurable rounded sections: a two-row calendar, the existing five quick controls, and an agenda capsule for calendar events and Google Tasks.

## Implemented in this source package

- Preserves the existing five controls, their order and icon-size settings.
- Rounded translucent calendar, controls, and agenda capsules.
- Calendar-only, controls-only, agenda-only, any two sections, or all sections; each section can be reordered.
- Existing monthly illustrated calendar backgrounds and image transparency control.
- Reads calendar events across the selected date range (including all-day and timed events) after the user grants calendar permission.
- An event can be hidden from the widget using its circular control and restored from Settings.
- Agenda appearance controls for marker shape and position, checkbox position, font face, font size, font color, text shadow, line spacing, capitalization, and per-section bottom spacing.
- Scheduled refresh every 6, 12, or 24 hours, plus date/time change refresh and manual refresh.
- Refresh schedule is restored after device reboot.

## Google Tasks setup is a follow-up step

The agenda capsule currently includes a Google Tasks connection placeholder. Google sign-in, Tasks API authorization, task retrieval, task completion, and carry-forward indicators are not active yet; these require Google Cloud OAuth/API configuration and will be connected after the account setup step. Calendar event display and hide/restore work independently of Google Tasks.

## Build

Open the project in Android Studio or run `gradle assembleDebug` with Android SDK Platform 35 installed. The repository's GitHub Actions workflow installs Gradle 8.9 and Android SDK 35, generates a Gradle wrapper, builds the debug APK, and uploads it as an artifact.

The project uses Android Gradle Plugin 8.7.3, compile SDK 35, min SDK 23, and target SDK 35.

## Permissions and platform limits

Calendar events require the Android Calendar permission, requested from the app's Settings screen. Existing controls retain their prior behavior. Android restricts third-party apps from directly changing some connectivity and system settings, so those controls may open Android settings panels instead.
