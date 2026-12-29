# CarLauncher

Original Compose car launcher modelled on the structure observed in CarWebGuru 3.7.0 R5 (package com.softartstudio.carwebguru).

## RE findings (from the APK)
- Entry points: MainActivity, CarDock, FakeLauncherActivity (HOME-style), ThemesActivity, ThemeEditorActivity, WidgetLabActivity.
- Services: MusicService, LocationService, CWGNotificationListener, overlay services.
- UI is a custom widget engine, not stock layouts: only colour resources in res/; everything else in assets/ (skin/, widgets/*.cwgs Processing-style scripts, themes_thumbs, fonts).
- Themes ship as .theme zip containers with obfuscated payloads; not decoded here.
- Theme families seen in thumbnails: launcher/grid, dashboard, racer, vinyl/music, night city, aviator, map, 3d seasons.

## Build
Open in Android Studio (Ladybug+), let it sync, run on a landscape device/emulator. Set as Home app to use as launcher.
Speed/rpm and the music card are demo data; wire LocationManager and MediaSessionManager for real data.
