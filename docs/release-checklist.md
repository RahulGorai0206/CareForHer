# Care for Her Release Checklist

Use this before sharing the app outside a small test group.

## Firebase

- Publish `firebase.rules`.
- Deploy Functions:

  ```powershell
  npm --prefix functions install
  npx firebase-tools login
  npx firebase-tools deploy --only functions,firestore:rules
  ```

- Confirm these Functions exist in Firebase Console:
  - `createPairingCode`
  - `joinPairingCode`
  - `sendBuzzNotification`
  - `updateStats`

## App QA

- Test patient account creation.
- Test partner account creation.
- Test pairing with a fresh code.
- Confirm patient task changes appear on partner phone.
- Confirm partner buzz creates an FCM notification on patient phone.
- Confirm period start logging updates cycle prediction.
- Run:

  ```powershell
  .\gradlew.bat assembleDebug
  .\gradlew.bat testDebugUnitTest
  .\gradlew.bat assembleDebugAndroidTest
  ```

## Privacy and Compliance

- Add doctor-reviewed medical disclaimers.
- Add privacy policy and terms.
- Complete Google Play Data Safety form.
- Avoid third-party marketing SDKs.
- Confirm users explicitly understand what is shared with their partner.
- Add account deletion and data export before public launch.

## Branding

- Replace default launcher icon.
- Add screenshots.
- Add short app description.
- Add support email.
