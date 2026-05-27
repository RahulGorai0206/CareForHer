# Care for Her Firebase Setup

The app now runs locally with Room. Firebase is the next integration step because it needs your project credentials.

## What you need to do

1. Create a Firebase project named `Care for Her`.
2. Add an Android app with package name `com.myapp.careforher`.
3. Download `google-services.json`.
4. Place it in:

   `app/google-services.json`

5. Enable Firebase Authentication.
   - Sign-in method: enable `Email/Password`.
6. Enable Cloud Firestore.
7. Enable Firebase Cloud Messaging.

## Planned Firestore Shape

```text
couples/{coupleId}
couples/{coupleId}/daily_logs/{yyyy-MM-dd}
couples/{coupleId}/cycle_logs/{cycleLogId}
couples/{coupleId}/love_notes/{noteId}
couples/{coupleId}/statistics/current
pairing_codes/{code}
```

## Demo Security Rule

During the current single-device demo phase, publish the rules from:

`firebase.rules`

These rules allow a signed-in user to write:

- `users/{theirUid}`
- `couples/demo_{theirUid}/...`

Later, when real partner pairing is implemented, replace this with custom-claim or membership based rules.

## Future Pairing Security Rule

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /couples/{coupleId}/{document=**} {
      allow read, write: if request.auth != null
        && request.auth.token.coupleId == coupleId;
    }
  }
}
```

## Current App State

- Local storage: implemented with Room.
- Offline daily tracking: implemented.
- Cycle prediction: implemented locally.
- Partner buzz counter: implemented locally.
- Medicine reminder notifications: implemented locally.
- Firebase Email/Password auth: implemented.
- Firebase sync: implemented for signed-in users through `FirebaseSyncGateway`.
- Firebase Cloud Messaging: token registration and incoming buzz notification service are implemented.

## What to verify after running the app

1. Open the app and create an account with email/password.
2. In Firebase Console, go to Authentication > Users and confirm the user appears.
3. Tap a care task in the app.
4. In Firestore, confirm data appears under:

   `couples/demo_{firebaseUid}/daily_logs/{yyyy-MM-dd}`

5. Send a love note and confirm it appears under:

   `couples/demo_{firebaseUid}/love_notes/{noteId}`

## Pairing Test

Publish the latest `firebase.rules` before testing pairing. For production-style pairing and real buzz push notifications, deploy Cloud Functions too:

```powershell
npm --prefix functions install
npm --prefix functions run lint
firebase deploy --only functions,firestore:rules
```

1. On the patient device/account, sign in.
2. Tap `Create code` in the Pairing card.
3. Share the 6-character code.
4. On the partner device/account, sign in with a different email.
5. Enter the code and tap `Join partner space`.
6. In Firestore, confirm the couple document now has both UIDs in:

   `couples/{coupleId}.memberUids`

7. Tap a patient care task on the patient account.
8. Confirm the partner account sees the update after Firestore mirrors it back into Room.

The Android app now prefers callable Cloud Functions for pairing. If Functions are not deployed yet, it falls back to the older client-side MVP pairing so local testing can continue.

## Cloud Functions Included

- `createPairingCode`: securely creates a couple and 24-hour pairing code.
- `joinPairingCode`: securely claims a code and links the partner account.
- `sendBuzzNotification`: sends the patient an FCM push when the partner buzzes.
- `updateStats`: recalculates aggregate adherence statistics when daily logs change.

## Buzz Notification Test

1. Deploy Functions after the latest change:

   ```powershell
   firebase deploy --only functions,firestore:rules
   ```

2. Open the app on the patient phone at least once after installing the latest build.
   This creates the `partner_buzzes` notification channel with vibration.
3. Grant notification permission on the patient phone.
4. Pair patient and partner accounts.
5. On the partner account, tap `Buzz` in the app or the home-screen widget.
6. The patient phone should receive a high-priority notification with vibration.

If the patient phone does not vibrate, check Android system settings for the `Partner buzzes` notification channel. Some devices let users disable vibration per channel.

## Home-Screen Widget

Add the `Care for Her` widget from the Android launcher widget picker.

- Patient role: shows progress and buzz count.
- Partner role: shows progress, buzz count, and a `Buzz` button.
- `Refresh` reloads the latest local Room data.
- The widget updates after checklist changes and when Firestore mirrors remote changes.
