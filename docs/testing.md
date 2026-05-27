# Testing

Use these commands from the project root.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebugAndroidTest
```

## Current Coverage

- Unit tests cover adherence calculation and cycle prediction.
- Instrumented test source includes an in-memory Room DAO round-trip test.

Run instrumented tests on a connected emulator or device:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```
