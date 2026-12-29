# Brevo Mobile

Android client source for Brevo Mobile.

Current app version: `0.8.2.117` (version code `221`).
Android application ID: `com.brevo.louncher`.

## Build

Use Android SDK platform 34, NDK 27.2.12479018, CMake 3.22.1, and run:

```sh
./gradlew :app:assembleDebug
```

The launcher downloads its game cache from the URL configured in
`DownloadFilesFragment.URL`. The installer validates the archive and flattens
its `files/` root into the app's game-data directory before checking the
required cache marker.

Pushing a `v*` tag runs unit tests and builds the native client for the supported
ABIs before publishing the debug-signed APK as a GitHub release asset.