# DiaCare — implementation plan (Android + Firebase)

Build the 22-screen DiaCare design (see `docs/design-spec.md`) as a Kotlin + Jetpack Compose app backed by Firebase on the free **Spark** plan.
Target: a working student project for **$0**, with no credit card and no server code.

As of 2026-10-06. Library versions below were checked against Google Maven and work with the project's current `compileSdk 36.1`.

---

## 1. Decisions

| Topic | Decision | Why |
|---|---|---|
| UI | Jetpack Compose + Material 3, custom theme from the design tokens | Already set up in the project |
| Architecture | Single module, MVVM: `Screen` → `ViewModel` → `Repository` → Firebase | Simple, standard, easy to explain in a viva |
| Dependency injection | Manual `AppContainer` (no Hilt) | Less setup, fewer build issues |
| Navigation | Navigation Compose with type-safe `@Serializable` routes | Compile-checked arguments |
| Auth | Firebase Auth, **email + password only** | Phone/SMS sign-in costs money |
| Database | Cloud Firestore, live listeners (`snapshotFlow`) | Free tier; live updates replace push notifications |
| Server code | **None** (no Cloud Functions) | Functions need the paid Blaze plan |
| Images | None. Initials avatars as in the design | Cloud Storage now needs Blaze |
| AI assistant | Firebase AI Logic → Gemini Developer API | Has a free tier on Spark, no backend needed |
| Reminders | Local `AlarmManager` notifications | Free, works offline |
| Charts | Hand-drawn with Compose `Canvas` | Matches the design, no extra library |
| Glucose units | mg/dL only | As designed |

### Glucose status rules

Default target is 70–180 mg/dL. The patient can change it in Reminders & goals.

| Status | Rule | Colour (fg / tint / dot) |
|---|---|---|
| Needs attention | `< 54` or `> 250` | `#B4232A` / `#FDECEC` / `#E5484D` |
| Below target | `54 ≤ v < targetLow` | `#8F5A00` / `#FEF3E2` / `#F5A623` |
| Above target | `targetHigh < v ≤ 250` | same amber |
| Within range | `targetLow ≤ v ≤ targetHigh` | `#1E7A52` / `#E8F6EF` / `#36B37E` |

54 and 250 mg/dL are common clinical alert levels (assumed; change them in one place: `GlucoseClassifier`).

---

## 2. Firebase project setup (one-time, about 10 minutes)

1. Go to https://console.firebase.google.com → **Add project** → name `DiaCare` → you can turn Google Analytics off.
2. **Add app → Android**. Package name: `com.example.diabetescare`. Download `google-services.json` into `app/`.
3. **Build → Authentication → Get started → Sign-in method → Email/Password → Enable.**
4. **Build → Firestore Database → Create database →** production mode, pick the nearest region (for Bangladesh: `asia-south1`). The region can't be changed later.
5. **Build → AI Logic → Get started → Gemini Developer API** (free tier). Do not choose Vertex AI, which needs Blaze.
6. Stay on the **Spark** plan. If you ever upgrade, set a $1 budget alert first.
7. Add `google-services.json` to `.gitignore` if the repo will be public. The keys aren't secret, but it's tidier and avoids quota abuse.

---

## 3. Gradle changes

### `gradle/libs.versions.toml` (add)

```toml
[versions]
lifecycle = "2.10.0"            # replaces lifecycleRuntimeKtx 2.6.1
navigationCompose = "2.9.7"      # 2.10+ needs compileSdk 37
firebaseBom = "34.19.0"
googleServices = "4.5.0"
coroutinesPlayServices = "1.11.0"
serializationJson = "1.9.0"
materialIconsExtended = "1.7.8"

[libraries]
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended", version.ref = "materialIconsExtended" }
firebase-bom = { group = "com.google.firebase", name = "firebase-bom", version.ref = "firebaseBom" }
firebase-auth = { group = "com.google.firebase", name = "firebase-auth" }
firebase-firestore = { group = "com.google.firebase", name = "firebase-firestore" }
firebase-ai = { group = "com.google.firebase", name = "firebase-ai" }
kotlinx-coroutines-play-services = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-play-services", version.ref = "coroutinesPlayServices" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "serializationJson" }

[plugins]
google-services = { id = "com.google.gms.google-services", version.ref = "googleServices" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
```

> If you later install SDK Platform 37 and set `compileSdk` to 37, you can move to navigation 2.10.x, lifecycle 2.11.x and core-ktx 1.19.0.

### Root `build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.google.services) apply false
}
```

### `app/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
}

dependencies {
    // existing compose deps …
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.ai)
    implementation(libs.kotlinx.coroutines.play.services)
}
```

Fonts: the design uses Roboto, which is Android's default. Use `FontFamily.Default` and no font files are needed.

---

## 4. Package structure

```
com.example.diabetescare
├── DiaCareApp.kt                 // Application: creates AppContainer, notification channel
├── MainActivity.kt               // setContent { DiaCareTheme { AppNavHost() } }
├── di/AppContainer.kt            // builds repositories once
├── data
│   ├── model/                    // User, PatientProfile, DoctorProfile, GlucoseReading, …
│   ├── repo/
│   │   ├── AuthRepository.kt
│   │   ├── PatientRepository.kt  // profile, readings, meals, activity, reminders
│   │   ├── DoctorRepository.kt   // doctor list, own profile
│   │   ├── AppointmentRepository.kt
│   │   └── AssistantRepository.kt
│   └── FirestoreExt.kt           // Query.snapshotFlow(), DocumentReference.snapshotFlow()
├── domain
│   ├── GlucoseClassifier.kt
│   └── Stats.kt                  // averages, daily/weekly buckets for charts
├── reminders
│   ├── ReminderScheduler.kt      // AlarmManager wrapper
│   ├── ReminderReceiver.kt       // shows notification, reschedules next day
│   └── BootReceiver.kt           // re-schedules after reboot
└── ui
    ├── theme/                    // Color.kt, Type.kt, Shape.kt, Theme.kt
    ├── components/               // DcButton, DcTextField, ChoiceChip, SegmentedControl,
    │                             // StatusPill, RangeBar, Stepper, DcSwitchRow, InitialsAvatar,
    │                             // GlucoseLineChart, Card, BottomBars
    ├── navigation/               // Routes.kt, AppNavHost.kt, PatientShell.kt, DoctorShell.kt
    ├── auth/                     // Welcome, SignIn, PatientRegister, DoctorRegister (+ VMs)
    ├── patient/
    │   ├── home/  log/  result/  history/  meal/  reminders/
    │   ├── assistant/  doctors/ (FindDoctor, DoctorProfile, RequestSent)
    │   └── profile/
    └── doctor/
        ├── dashboard/  appointments/  patient/ (PatientDetails, PatientLocked)
        └── account/
```

---

## 5. Firestore data model

```
users/{uid}
  role: "PATIENT" | "DOCTOR"
  name, email, createdAt

patients/{uid}                         // private to the patient (+ linked doctors if sharing)
  age, gender?, diabetesType: "TYPE_1"|"TYPE_2"|"GESTATIONAL"
  hba1c?, medication?
  targetLow: 70, targetHigh: 180
  goalWater: 8, goalSteps: 7000, goalActiveMin: 30
  shareWithDoctors: false
  doctorIds: [doctorUid, …]            // doctors this patient has booked with
  ├── readings/{autoId}   value, type: "FASTING"|"BEFORE_MEAL"|"AFTER_MEAL"|"BEDTIME", takenAt (Timestamp), note?
  ├── meals/{autoId}      mealType: "BREAKFAST"|"LUNCH"|"DINNER"|"SNACK", description, eatenAt
  ├── activity/{yyyy-MM-dd}  water, steps, activeMin
  └── reminders/{autoId}  name, hour, minute, readingType, enabled

doctors/{uid}                          // public to any signed-in user (Find a doctor)
  name, specialization, category: "DIABETES_SPECIALIST"|"GENERAL_PHYSICIAN"|"NUTRITIONIST"
  licenseNo, clinicName, clinicAddress, yearsExperience, rating (default 0.0, show "New")
  workingDays: { MONDAY: true, …, SUNDAY: false }, startHour: 9, endHour: 17
  slotMinutes: 90

appointments/{autoId}
  patientId, patientName, doctorId, doctorName, clinicName
  startAt (Timestamp), status: "PENDING"|"APPROVED"|"DECLINED"|"CANCELLED"
  createdAt
```

Notes:
- `doctorIds` is written by the **patient** when they request an appointment. It is what lets a doctor read that patient's data, and only when `shareWithDoctors == true` too.
- Store the patient's and doctor's names on each appointment (denormalised) so lists render without extra reads.
- One `activity` document per day keeps the Home goals and the Meal & activity steppers cheap.

### Indexes

Firestore asks for these the first time each query runs; the error message contains a one-click link to create them:
- `appointments`: `doctorId ASC, startAt ASC`
- `appointments`: `patientId ASC, startAt ASC`

### Security rules (`firestore.rules`, paste into Console → Firestore → Rules)

```
rules_version = '2';
service cloud.firestore {
  match /databases/{db}/documents {

    function signedIn() { return request.auth != null; }
    function isMe(uid) { return signedIn() && request.auth.uid == uid; }
    function role() { return get(/databases/$(db)/documents/users/$(request.auth.uid)).data.role; }
    function isDoctor() { return signedIn() && role() == "DOCTOR"; }
    function patient(pid) { return get(/databases/$(db)/documents/patients/$(pid)).data; }
    function doctorCanSee(pid) {
      return isDoctor()
        && patient(pid).shareWithDoctors == true
        && request.auth.uid in patient(pid).doctorIds;
    }

    match /users/{uid} {
      allow read: if signedIn();
      allow create: if isMe(uid) && request.resource.data.role in ["PATIENT", "DOCTOR"];
      allow update: if isMe(uid) && request.resource.data.role == resource.data.role; // role is fixed
    }

    match /patients/{pid} {
      allow read: if isMe(pid) || doctorCanSee(pid);
      allow write: if isMe(pid);

      match /{sub}/{docId} {           // readings, meals, activity, reminders
        allow read: if isMe(pid) || (sub != "reminders" && doctorCanSee(pid));
        allow write: if isMe(pid);
      }
    }

    match /doctors/{did} {
      allow read: if signedIn();
      allow write: if isMe(did);
    }

    match /appointments/{aid} {
      allow read: if signedIn() &&
        (resource.data.patientId == request.auth.uid || resource.data.doctorId == request.auth.uid);
      allow create: if signedIn()
        && request.resource.data.patientId == request.auth.uid
        && request.resource.data.status == "PENDING";
      // doctor approves/declines; patient cancels. Only `status` may change.
      allow update: if signedIn()
        && request.resource.data.diff(resource.data).affectedKeys().hasOnly(["status"])
        && (
          (resource.data.doctorId == request.auth.uid && request.resource.data.status in ["APPROVED", "DECLINED"])
          || (resource.data.patientId == request.auth.uid && request.resource.data.status == "CANCELLED")
        );
    }
  }
}
```

Known simplification: anyone can sign up as a doctor (no licence verification). Fine for a student project; mention it in the report.

---

## 6. Core code shapes

### Models (Firestore needs default values and a no-arg constructor)

```kotlin
data class GlucoseReading(
    @DocumentId val id: String = "",
    val value: Int = 0,
    val type: ReadingType = ReadingType.FASTING,
    val takenAt: Timestamp = Timestamp.now(),
    val note: String? = null,
)
enum class ReadingType(val label: String) {
    FASTING("Fasting"), BEFORE_MEAL("Before meal"), AFTER_MEAL("After meal"), BEDTIME("Bedtime")
}
```

### Firestore → Flow helper

```kotlin
inline fun <reified T : Any> Query.snapshotFlow(): Flow<List<T>> = callbackFlow {
    val reg = addSnapshotListener { snap, err ->
        if (err != null) { close(err); return@addSnapshotListener }
        trySend(snap?.toObjects(T::class.java).orEmpty())
    }
    awaitClose { reg.remove() }
}
```

### Classifier

```kotlin
enum class GlucoseStatus { IN_RANGE, LOW, HIGH, CRITICAL }

object GlucoseClassifier {
    const val CRITICAL_LOW = 54
    const val CRITICAL_HIGH = 250
    fun classify(v: Int, low: Int = 70, high: Int = 180) = when {
        v < CRITICAL_LOW || v > CRITICAL_HIGH -> GlucoseStatus.CRITICAL
        v < low -> GlucoseStatus.LOW
        v > high -> GlucoseStatus.HIGH
        else -> GlucoseStatus.IN_RANGE
    }
    /** Marker position on the range bar, 0f..1f (design: (v-40)/310, clamped 3–97%). */
    fun barPosition(v: Int) = ((v - 40) / 310f).coerceIn(0.03f, 0.97f)
}
```

### Type-safe routes

```kotlin
@Serializable object Welcome
@Serializable data class SignIn(val role: Role = Role.PATIENT)
@Serializable object PatientRegister
@Serializable object DoctorRegister
// patient
@Serializable object Home
@Serializable object LogGlucose
@Serializable object MealLog
@Serializable data class Result(val readingId: String)
@Serializable object History
@Serializable object Reminders
@Serializable object Assistant
@Serializable object FindDoctor
@Serializable data class DoctorProfile(val doctorId: String)
@Serializable data class RequestSent(val appointmentId: String)
@Serializable object Profile
// doctor
@Serializable object DoctorDashboard
@Serializable object DoctorAppointments
@Serializable data class PatientDetails(val patientId: String)
@Serializable object DoctorAccount
```

`AppNavHost` picks the start destination from auth state: not signed in → `Welcome`; signed in → read `users/{uid}.role` → `Home` or `DoctorDashboard`.
`PatientDetails` decides itself whether to show the details or the "Data not shared" state: if the Firestore read is denied or `shareWithDoctors` is false, it shows the locked UI, so no separate route is needed.

---

## 7. Screen-by-screen build list

Each row: the data it reads/writes, and any logic worth noting.

### Auth

| Screen | Reads / writes | Notes |
|---|---|---|
| Welcome | — | Role radio cards; "Create account" goes to Patient or Doctor register |
| Sign in | Auth `signInWithEmailAndPassword`, then `users/{uid}` | If the chosen role ≠ stored role, show "This account is registered as a doctor/patient". "Forgot password?" → `sendPasswordResetEmail` |
| Patient register | Auth create → `users/{uid}` + `patients/{uid}` in one `WriteBatch` | Validate: name, email, password ≥ 6, age 1–120, HbA1c 3–20 optional. Create default reminders (7:00 AM fasting, 8:30 PM after dinner) |
| Doctor register | Auth create → `users/{uid}` + `doctors/{uid}` | 7 day switches → `workingDays`; specialization maps to `category` (dropdown instead of free text, so filters work) |

### Patient

| Screen | Reads / writes | Notes |
|---|---|---|
| Home | latest reading, today's `activity`, profile goals, next enabled reminder, next appointment | Greeting by time of day; quick actions; empty state when no readings yet |
| Log glucose | add `readings` doc | Number input 20–600; Date/Time pickers (Material 3 `DatePicker`, `TimePicker`); note dialog. After save → `Result(readingId)` |
| Result (×4 states) | reads the saved reading + targets | One composable, content picked by `GlucoseStatus`. "Remind me in 2 hours / 15 minutes" → one-shot alarm |
| History | `readings` where `takenAt ≥ now-N days`, ordered desc | 7D = daily averages, 30D/90D = weekly averages (`Stats.kt`); avg/high/low; list grouped by day |
| Meal & activity | add `meals` doc; set `activity/{today}` (merge) | Steppers: water ±1, steps ±100, active ±5 |
| Reminders & goals | `reminders` CRUD; update targets and goals on `patients/{uid}` | Each switch change → schedule/cancel the alarm. Validate `targetLow < targetHigh` |
| Assistant | Firebase AI Logic | See §8 |
| Find a doctor | `doctors` (all, small list) | Filter chips + search filtered in memory |
| Doctor profile | `doctors/{id}`; patient's existing appointments with this doctor | Next 5 working days from `workingDays`; slots from `startHour`–`endHour` every `slotMinutes`; hide slots already booked or in the past. Request → batch: create appointment + `arrayUnion(doctorId)` on `patients/{uid}.doctorIds` |
| Request sent | `appointments/{id}` (live) | Status pill updates live when the doctor answers |
| Profile & privacy | `patients/{uid}`, `users/{uid}` | Private / Share radio writes `shareWithDoctors`; "Shared with Dr. …" lists names of `doctorIds`. Edit health profile = a bottom sheet. Log out → `auth.signOut()` + cancel alarms → Welcome |

### Doctor

| Screen | Reads / writes | Notes |
|---|---|---|
| Dashboard | `appointments` where `doctorId == me` | New requests = `PENDING`; Approve/Decline update `status`; Today's schedule = `APPROVED` today. "Data shared"/"Private" badge: try to read `patients/{pid}`; denied = Private |
| Appointments (not in design) | same query, all dates | Simple list grouped by date, with tabs Upcoming / Past |
| Patient details | `patients/{pid}` + `readings`, `meals`, `activity` | Reuses `GlucoseLineChart` and `Stats.kt` from History |
| Patient locked | — | Shown when access is denied |
| Doctor account | `doctors/{me}` | Edit details and hours (bottom sheet). "Notifications" / "Account settings" can be simple placeholders |

---

## 8. AI assistant

```kotlin
val model = Firebase.ai(backend = GenerativeBackend.googleAI())
    .generativeModel(
        modelName = "gemini-2.5-flash",   // use the current Flash model listed in the Firebase AI Logic docs
        systemInstruction = content { text(SYSTEM_PROMPT) },
    )
val chat = model.startChat(history = emptyList())
val reply = chat.sendMessage(userText).text
```

- `SYSTEM_PROMPT`: a friendly diabetes self-care assistant; it is **not** a doctor, never changes medication doses, and tells the user to contact a doctor or emergency services for readings below 54 or above 250 or for feeling unwell.
- Before the first message, add a short context block built in the app: last 7 days of readings (average, high, low, count by status), today's meals, goals and targets. Never send the email or name beyond the first name.
- Show the design's disclaimer banner permanently. Keep the chat in memory only (no Firestore), which saves writes and avoids storing health chat.
- Free-tier limits are per minute and per day. On error, show "The assistant is busy, try again in a minute."
- Optional: enable **App Check** (Play Integrity, free) to stop others using your AI quota.

---

## 9. Reminders

- Permissions: `POST_NOTIFICATIONS` (ask at runtime on Android 13+) and `RECEIVE_BOOT_COMPLETED`.
- Use `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP, …)`. It can fire a few minutes late, which is fine for health reminders and avoids the restricted exact-alarm permission.
- `ReminderReceiver` shows the notification (tap → Log glucose), then schedules the same reminder for tomorrow.
- `BootReceiver` and app start: read enabled reminders and schedule them all.
- One-shot reminders from the Result screen ("Remind me in 15 minutes") use the same receiver with a unique request code.

---

## 10. Theme from the design

```kotlin
// Color.kt
val Primary = Color(0xFF2F6FE4);      val PrimaryDark = Color(0xFF1F57C3)
val PrimaryTint = Color(0xFFEEF3FE);  val NavPill = Color(0xFFE8EFFD)
val TextPrimary = Color(0xFF172B4D);  val TextSecondary = Color(0xFF5E6C84)
val TextStrong2 = Color(0xFF44546F);  val Placeholder = Color(0xFF7A869A)
val Background = Color(0xFFF7F9FC);   val Surface = Color(0xFFFFFFFF)
val SegmentTrack = Color(0xFFEBEEF3); val Border = Color(0xFFDDE3EB)
val Divider = Color(0xFFEDF0F4);      val SwitchOff = Color(0xFFC9D2DE)
val OkFg = Color(0xFF1E7A52);   val OkTint = Color(0xFFE8F6EF);   val OkDot = Color(0xFF36B37E)
val WarnFg = Color(0xFF8F5A00); val WarnTint = Color(0xFFFEF3E2); val WarnDot = Color(0xFFF5A623)
val BadFg = Color(0xFFB4232A);  val BadTint = Color(0xFFFDECEC);  val BadDot = Color(0xFFE5484D)
```

- `lightColorScheme(primary = Primary, background = Background, surface = Surface, onSurface = TextPrimary, …)`. Turn off dynamic colour so the brand colours stay; light theme only for v1.
- Shapes: small 12 dp (inputs, buttons, chips), medium 16 dp (cards), large 20 dp (hero cards); pill chips 22 dp.
- Sizes: buttons 52 dp tall, inputs 48–52 dp, list rows 52–56 dp, touch targets ≥ 44 dp.
- Card style: white, no elevation, 1 dp `#0A172B4D` outline. This matches the design's hairline shadow better than Material elevation.

---

## 11. Build phases

Each phase ends with something you can demo. Estimates assume about 2–3 hours a day.

| Phase | Work | Done when | Est. |
|---|---|---|---|
| 0 Setup | Firebase project (§2), Gradle (§3), packages (§4), theme (§10), `AppContainer` | App builds with Firebase and shows the themed Welcome screen | 1 day |
| 1 Components | Buttons, text fields, chips, segmented control, switch row, stepper, status pill, range bar, avatar, cards, both bottom bars | A preview screen shows them all matching the design | 2 days |
| 2 Auth | Welcome, Sign in, both registers, role-based start destination, log out, password reset | Patient and doctor can sign up, sign in, and land on their own home | 2–3 days |
| 3 Patient logging | Home, Log glucose, Result (4 states), Meal & activity | Logging a reading shows the right result and updates Home | 3 days |
| 4 Tracking | History with chart, Reminders & goals, notifications | Chart switches 7/30/90; reminders fire | 3 days |
| 5 Doctors & booking | Find a doctor, Doctor profile with slots, Request sent, Home appointment card | Patient books; request appears live | 2–3 days |
| 6 Doctor side | Dashboard approve/decline, Appointments list, Patient details/locked, Doctor account | Approve on one device and the patient sees "Approved" on another | 3 days |
| 7 Privacy | Profile sharing toggle, publish security rules, test denied reads | Doctor sees data only when shared (tested both ways) | 1 day |
| 8 AI assistant | AI Logic chat with context and disclaimer | Asks "Explain my glucose trend" and gets a grounded answer | 1–2 days |
| 9 Polish | Empty/loading/error states, input validation, offline behaviour, app icon, demo seed data | Clean demo run end to end | 2 days |

Total: roughly **3–4 weeks** part-time.

---

## 12. Testing

- **Unit tests** (`app/src/test`): `GlucoseClassifier` (boundaries 53/54, 69/70, 180/181, 250/251), `Stats` (daily and weekly averages), slot generation for Doctor profile.
- **Security rules**: use the Rules Playground in the Firebase Console. Check: doctor reads a sharing patient (allow), a private patient (deny), an unlinked patient (deny); a patient tries to approve their own appointment (deny).
- **Manual two-device test**: emulator as patient, second emulator or phone as doctor. Book → approve → status updates live.
- **Demo data**: a debug-only "Seed demo data" button that creates 30 days of readings for the signed-in patient. Create 3–4 doctor accounts by signing up, which gives Find a doctor real entries.

---

## 13. Cost guardrails (stay at $0)

| Free limit (Spark) | Typical student usage |
|---|---|
| Firestore: 50,000 reads / 20,000 writes / 20,000 deletes per day, 1 GiB stored | A few hundred per day |
| Auth (email/password) | Effectively unlimited |
| Gemini Developer API free tier | Rate limited per minute/day; fine for a demo |

- Always use `limit()` and date filters on reading queries; never load all readings.
- Remove listeners when screens close (`callbackFlow` + `collectAsStateWithLifecycle` does this).
- Don't enable Phone auth, Cloud Functions, Cloud Storage or Vertex AI.
- Check https://firebase.google.com/pricing before you start; limits can change.

---

## 14. Open items

- Confirm the critical thresholds (54 / 250 mg/dL) with your supervisor.
- Doctor "Appointments" tab and "Account settings" have no design; this plan uses simple lists.
- Doctor ratings: there's no review feature, so new doctors show "New" instead of a number.
- Doctor licence verification is out of scope.
