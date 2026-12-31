# Firebase account setup

The app uses Firebase Authentication for credentials and Cloud Firestore for private account profiles. It does not store account passwords in the app or in Firestore.

## Enable providers and database

1. In the Firebase Console, open **Authentication → Sign-in method** and enable **Email/Password** and **Google**.
2. Add the Android app's SHA-1 and SHA-256 fingerprints in **Project settings → Your apps**. Refresh the Android `google-services.json` after enabling Google sign-in, then update the repository's `GOOGLE_SERVICES_JSON` Actions secret.
3. Create the Cloud Firestore database.
4. Publish the repository's `firestore.rules` in **Firestore Database → Rules**. These rules limit profile reads to the signed-in owner and prevent changing or reusing usernames.
5. Use the Web OAuth client generated for the Firebase Android app. The Google sign-in button reads its `default_web_client_id` from `google-services.json`.
6. For repeatable Google sign-in and APK updates, create a debug keystore with alias `androiddebugkey` and password `android`, run `base64 -w 0 debug.keystore`, and save the output directly as the `ANDROID_DEBUG_KEYSTORE_BASE64` Actions secret. Do not commit or share the keystore or its Base64 value. Register the keystore's SHA-1 fingerprint in Firebase. Without this secret, the workflow creates a temporary key for each build, so Google sign-in fingerprints and install signatures change.

Email/password accounts must verify their email before creating a profile. On the first verified login, the user completes their name and unique username. Google accounts can create their profile during Google sign-in.

Friends, groups, channels, and message synchronization are not part of this account foundation yet; add them only after the account and profile rules are deployed and verified.

This stage does not enable two-factor authentication or server-authoritative stars/gifts yet. Existing chat history remains on the device, separated by Firebase account; it is not uploaded to Firestore.
