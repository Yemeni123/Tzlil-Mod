# Modification scope
Only the custom lock screen and floating player UI may be changed; preserve the main app and existing playback behavior. Minimal integration changes only as required.

## Lock screen
- Automatically show on screen wake during playback, subject to Android permissions; never bypass secure keyguard.
- Modern compact Hebrew RTL design suitable for Jelly Star.
- Previous track on right, next track on left; mirrored track icons and correct action mapping. Seek +/-10 seconds with explicit labels.
- Expandable live playback queue, highlight current track, select another queued track without unlocking if supported safely by existing playback API.
- Seek bar, remaining time, album art, shuffle, repeat, favorites, sleep timer where existing mechanisms support them.

## Floating player
- Compact draggable overlay with minimize and close; playback controls and +/-10 seconds. User-granted overlay permission, no root.

## Verification
Preserve original main UI and features. Inspect decoded APK first; confirm actual integration points, build and sign, and test on Android. No completed implementation yet.
