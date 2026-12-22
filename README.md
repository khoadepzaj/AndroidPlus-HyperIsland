# Android+ HyperIsland

An independent, public Android+ development fork of [HyperBridge](https://github.com/D4vidDf/HyperBridge) by D4vidDf, based on commit `91e3250a1bbace34640f53a324cb4e7a22751124`. Not affiliated with Xiaomi or HyperFlow.

**Development checkpoint — not a verified 1.0 release. No APK is published until compilation and device testing succeed.**

## Intent

Native Xiaomi HyperIsland notifications, Android Live Updates for eligible ongoing activities, and an original GPU-styled Android+ interface. No root, no accessibility service, no floating-window permission and no Shizuku dependency.

## Changes

- Independent application ID `com.androidplus.hyperisland`, app label, original launcher artwork, version metadata.
- Removed Shizuku binder/workaround source, permissions and dependencies. Existing dispatch paths use ordinary notifications.
- Replaced overlay reply editor with a secure, non-exported Activity, using the original notification's user-initiated reply action.
- Removed overlay onboarding/health requirements and added a manually triggered native Focus notification probe.
- Added procedural AGSL material to the phone navigation bar (not yet a full backdrop refraction engine).
- Preserved upstream notification translation, templates, configurable source rules, call/media/progress/navigation/charging/VPN state handling and lifecycle controls.
- Added conservative Android Live Update eligibility and unit tests.
- Removed raw Focus payload logging and upstream diagnostics submission UI; logs/diagnostics export disabled by default.
- Partial Vietnamese resources; remaining strings use upstream English fallback.
- Static native-only audit and public CI.

## Build

JDK 21, Android SDK platform android-37.0, Build Tools 37.0.0.
```sh
python3 scripts/audit_androidplus.py
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

See [BUILD-STATUS.md](BUILD-STATUS.md) for verification limits. The release signing key is not part of this repository.

## License and attribution

Apache License 2.0; upstream code and attribution remain under their original license. See [LICENSE](LICENSE) and [NOTICE](NOTICE). Android+ modifications are available under Apache 2.0. Original upstream README is retained for provenance, not as a claim that this fork implements or tests every feature.
