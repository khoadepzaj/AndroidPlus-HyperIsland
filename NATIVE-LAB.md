# Android+ Native Lab — development checkpoint 2

This is an independent Android+ dashboard and transport comparison, not a stable feature-complete release.
The new start screen uses a dark instrument-panel layout and displays actual BatteryManager/ActivityManager data.
Power is only a raw, plausible positive battery-side estimate; unsupported measurements show a missing value.
The dashboard exposes permissions, charging enablement, configuration and upstream advanced tools.
The original design screens remain available under Nâng cao. No overlay/accessibility/root added.

## Four real notification probes

In Native Lab choose A standard, B Android Live Update, C Xiaomi Focus, or D both.
Each starts a 60-second timer with one unique notification ID shared between modes.
The probe updates at about two-second intervals, is user initiated, cancels when stopped or completed,
and attempts to observe the app's own active notification and promotion flag.
It never reads other apps or private notifications. The result is not proof of physical Island rendering.
Focus uses Toolkit-built compact content, circular progress and selected accent.
The user must observe the home screen and record which mode appears. Check alongside native music.
On unsupported or restricted ROMs, no native Island may appear. Live mode requires Android 16+.

## Device acceptance checklist

- Install debug APK and verify the package/version. CI debug signing may differ from earlier artifacts.
- Grant notification access as needed, enable live updates/featured notifications and ensure OEM support.
- Test A/B/C/D independently; return to launcher, expand/collapse, confirm countdown and ending.
- Test parallel system music, lock screen, unplugging charger, permission revocation and stop button.
- Do not claim success based on notification post alone. Capture screen evidence.
- Automated build, tests and lint are tracked by GitHub Actions; native behavior and visual rendering still need device confirmation.

Existing modules are retained but not revalidated. Screen recording menu configures the system recorder integration,
not a newly built HEVC recording engine. Full Liquid Glass refraction, new full Studio, complete localization,
all requested modules and stable signing are not completed at this checkpoint.
