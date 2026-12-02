---
trigger: model_decision
globs: 'app/build.gradle.kts'
description: 'Version bumps, signed release builds and GitHub releases.'
applyTo: 'app/build.gradle.kts'
---

# Releases

- Each release bumps `versionCode` and `versionName` in `app/build.gradle.kts`
  in its own commit: `chore: version X.Y.Z`.
- Build from main: `./gradlew assembleRelease`. The release build is minified,
  so keep the R8 mapping file with the APK to retrace crashes.
- Signing reads `~/Documents/boopbox/keys/keystore.properties` (or
  `$BOOPBOX_KEYSTORE_PROPERTIES`). Every build that goes on the phone uses the
  same key so updates install over each other. Never commit the key.
- Copy the APK and mapping to `~/Documents/boopbox/releases/`, tag `vX.Y.Z`,
  and create the GitHub release with the APK and its sha256.
- After installing a release on the phone, check `versionName`, that lock task
  is on, that the app is still device owner, and that the crash log is empty.
- Releasing needs the owner's yes.
