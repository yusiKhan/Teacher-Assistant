# AI Teacher Assistant: Lesson Plan (Native Android)

Native Kotlin + Jetpack Compose educational assistant built for teachers in Pakistan supporting Punjab Curriculum, Single National Curriculum (SNC), Student Learning Outcomes (SLOs), bilingual English (LTR) and Urdu (RTL) workflows, printable A4 PDF exports, offline Room caching, Cloud Firestore sync, Google Sign-In, and Gemini AI via Firebase AI Logic.

## Implemented & Provisioned Components
- **Android UI & Architecture**: Kotlin, Jetpack Compose, Material 3 (`#142B4D` Deep Navy, `#2563EB` Blue, `#14B8A6` Teal, Light & Dark themes, RTL Urdu layout with bundled `NotoSansArabic`, `PlusJakartaSans`, and `Inter` fonts), MVVM (`MainViewModel`), Navigation Compose, Room offline cache, DataStore preferences, and WorkManager reminders.
- **Firebase Integration (Provisioned)**:
  - Project ID: `gen-lang-client-0555891423`
  - Firestore Named Database: `ai-studio-android-aiteache-7a1650a5-d9c0-43bd-a09d-d972147dae1d`
  - Authentication: Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption` + `GetGoogleIdOption`)
  - AI: Gemini (`gemini-3.8-flash`) via **Firebase AI Logic** (`Firebase.ai`) with structured JSON schemas and Firebase App Check (`DebugAppCheckProviderFactory` in debug, `RecaptchaAppCheckProviderFactory` in release).
  - Security Rules: Verified via Firestore Emulator (`firestore.test.js`, 5/5 passing) and deployed via `DeployRules`.
- **Curriculum Accuracy Guardrail**:
  - AI-generated lesson plans, worksheets, quizzes, and weekly assessments are clearly labeled as AI-generated drafts requiring teacher verification.
  - Official curriculum/SLO data is never fabricated; teachers and admins can import verified JSON/CSV SLO datasets directly via **Curriculum & SLOs**.

## Additional Console / Release Setup (Outside Local App Build)
1. **Google Play Billing & Cloud Functions** (reference template in `docs/firebase/functions_index.ts`):
   - Enable Firebase Blaze plan, configure Google Play Console subscription products (`teacher_pro_monthly`, `teacher_pro_annual`, `school_package`), and deploy `verifyPlaySubscription`.
2. **Firebase Storage & FCM** (reference rules in `docs/firebase/storage.rules`):
   - Enable Cloud Storage and Firebase Cloud Messaging in the Firebase Console if remote file uploads or server-pushed notifications are desired alongside local Photo Picker & WorkManager reminders.
3. **Play Store Release**:
   - Configure Play App Signing upload key environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`), register Play App Signing SHA-1/SHA-256 in Firebase Console, and export the release AAB (`gradle :app:bundleRelease`).
