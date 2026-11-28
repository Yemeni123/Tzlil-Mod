# Modification scope
Only the custom lock screen and floating player UI may be changed; preserve the main app and existing playback behavior. Minimal integration changes only as required.

## Lock screen
- Automatically show on screen wake during playback, subject to Android permissions; never bypass secure keyguard.
- Modern compact Hebrew RTL design suitable for Jelly Star.
- Force the transport controls to LTR even in Hebrew RTL UI: previous track at physical left with left-pointing icon, next track at physical right with right-pointing icon; rewind 10 seconds left, forward 10 seconds right. Verify physical order and action mapping.
- Expandable live playback queue, highlight current track, select another queued track without unlocking if supported safely by existing playback API.
- Live seek bar showing actual current playback position and total duration, with elapsed and remaining time; tap or drag to seek to any supported position, synchronized with actual playback. Album art, shuffle, repeat, favorites, sleep timer where existing mechanisms support them.

## Floating player
- Compact draggable overlay with minimize and close; playback controls and +/-10 seconds. User-granted overlay permission, no root.

## Verification
Preserve original main UI and features. Inspect decoded APK first; confirm actual integration points, build and sign, and test on Android. No completed implementation yet.

- Sleep timer: retain presets and allow arbitrary custom duration in hours, minutes and seconds; validate input, display remaining countdown, allow cancellation, and pause playback on expiry. Keep controls accessible from the lock screen.

- Sleep timer alternative mode: stop after a user-entered positive number of completed tracks, counting the currently playing track as the first when it ends. Display remaining track count, allow cancellation or editing, and pause at the final track boundary before the next track begins. Manual skips do not count as completed tracks. Preserve existing queue behavior outside this mode.
