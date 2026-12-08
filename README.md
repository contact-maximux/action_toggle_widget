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

## Google Tasks integration

- Google authorization uses the Google Play services Authorization API and requests the Tasks scope.
- Settings provides a Connect / refresh Google Tasks action. It fetches the user's task lists and open tasks from the Google Tasks REST API and caches task metadata for launcher-safe RemoteViews rendering.
- Tasks due today and overdue tasks appear under Today; future tasks within the selected agenda range and undated tasks appear under Later.
- Tapping a task checkbox opens a small authorization/action activity, obtains a fresh access token when needed, marks that task completed through the API, refreshes the cache, and redraws the widget.
- Access tokens are not persisted. Background refresh displays the most recently cached task data; tap Connect / refresh in Settings to refresh the cache. A task completion tap performs a live API update.

The Android OAuth client is registered by package name and signing-certificate SHA-1; no client secret is embedded in the APK. For debug builds, use the debug SHA-1 registered in Google Cloud. Register the release signing SHA-1 separately before using a release-signed APK.

## Build

Open the project in Android Studio or run `gradle assembleDebug` with Android SDK Platform 35 installed. The repository's GitHub Actions workflow installs Gradle 8.9 and Android SDK 35, generates a Gradle wrapper, builds the debug APK, and uploads it as an artifact.

The project uses Android Gradle Plugin 8.7.3, compile SDK 35, min SDK 23, and target SDK 35.

## Permissions and platform limits

Calendar events require the Android Calendar permission, requested from the app's Settings screen. Existing controls retain their prior behavior. Android restricts third-party apps from directly changing some connectivity and system settings, so those controls may open Android settings panels instead.


UI update: agenda is split into Today and Later, uses larger default typography, and has a completely transparent widget-background option. Google Tasks API is not yet integrated; this project currently only reads Android Calendar events. A real Google Tasks connection requires OAuth consent and a Google Cloud OAuth client for this application.
