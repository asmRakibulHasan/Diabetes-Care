# DiaCare — progress

What's built, what's next, and where the app differs from the design.
Plan: `docs/implementation-plan.md` · Design summary: `docs/design-spec.md`

Last updated: 2026-10-15 (doctor access ends with the last active booking)

## Phases

| Phase | Status | Notes |
|---|---|---|
| 0 Setup | Done | Firebase (Auth + Firestore), Gradle, theme, `AppContainer` |
| 1 Components | Done | Buttons, text field, chips, segmented control, switch row, cards, status pill, range bar, bottom bar; later added stepper, initials avatar, line chart, number dialog |
| 2 Auth | Done | Welcome, Sign in, patient and doctor sign-up, role check, password reset, auto sign-in, log out |
| 3 Patient logging | Done | Home, Log glucose, Result, Meal & activity |
| 4 Tracking | Done | History, Reminders & goals, daily reminder notifications |
| 5 Doctors & booking | Done | Find a doctor, Doctor profile (booking), Request sent (live status, cancel) |
| 6 Doctor side | Done | Dashboard, Appointments tab, Patient details, Data not shared, Doctor account |
| 7 Privacy | Done | Security rules published (incl. booked slots); Profile & privacy tab with the sharing choice; a doctor's access checked both ways on the emulator (private → Data not shared, sharing → details) |
| 8 AI assistant | Done | Groq (OpenAI-compatible, `openai/gpt-oss-120b`, set up like the sumath web project), chat screen, patient-data summary |
| 9 Polish | Nearly done | App icon, late-night greeting, error and offline states, large text (checked at font scale 2.0) and TalkBack labels. Left: a demo run on a real phone |

## Screens

| # | Screen | Status |
|---|---|---|
| 01 | Welcome | Done |
| 01b | Sign in | Done |
| 02 | Patient sign-up | Done |
| 13 | Doctor sign-up | Done |
| 03 | Home | Done |
| 04 | Log glucose | Done (Log tab, "Glucose" segment) |
| 05a–d | Result (in range, high, low, needs attention) | Done |
| 06 | Glucose history | Done |
| 07 | Reminders & goals | Done |
| 08 | Meal & activity | Done (Log tab, "Meal & activity" segment) |
| 09 | Assistant | Done (opened from Home and Result "Ask AI") |
| 10 | Find a doctor | Done (Doctors tab) |
| 11 | Doctor profile | Done |
| 11b | Request sent | Done (also opened from Home's appointment card) |
| 12 | Profile & privacy | Done (Profile tab; Edit opens a bottom sheet; debug demo-data button kept) |
| 14 | Doctor dashboard | Done |
| 15 | Patient details | Done (opened from Today's schedule) |
| 15b | Data not shared | Done (same page, shown when the rules refuse the read) |
| 16 | Doctor's own profile | Done (doctor's Profile tab) |
| — | Doctor appointments tab (not in design) | Done |

## Built so far (beyond screens)

- **Data:** `AssistantRepository` (any OpenAI-compatible `/chat/completions` endpoint, Groq by default; sends the system prompt + patient summary + the last 10 messages; maps 401/403/404/429, timeouts and offline to plain messages), `AuthRepository`, `DoctorRepository` (all doctors, one doctor, booked slots, whether the doctor may read a patient's data; `updateDetails` (name on `users` + professional details, one batch) and `setHours`), `PatientRepository` also has the newest N readings and meals (Patient details). `AppointmentRepository` (request: appointment + booked slot + `doctorIds` in one batch, waits for the server; observe one appointment live; a doctor's appointments; approve; decline and cancel each change the status and free the slot in one batch), `PatientRepository` (live Firestore flows for name, profile, latest reading, readings since a date, today's activity, reminders, appointments; `addReading`, `addMeal`, `setActivity`, `saveRemindersAndGoals` (one batch), `updateProfile` (name on `users` + health profile, one batch) and `setSharing` wait at most 3 s for the server, so offline saves don't hang).
- **Logic:** `GlucoseClassifier` (critical < 54 or > 250 mg/dL), next-reminder logic, date formatting, `Stats` (daily/weekly buckets, average/high/low, readings by day), `Slots` (a doctor's slot times, open slots on a day, next available day).
- **Theme:** dialogs, date and time pickers use white and brand blue (no Material purple tints); default text colour is the design navy (#172B4D) everywhere, including auth screens.
- **Reminders:** `ReminderScheduler` (exact alarms via `USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM` ≤ API 32, inexact fallback), `ReminderReceiver` (notification channel "Glucose checks"; queues a daily reminder's next day; tap opens Log glucose) and `BootReceiver` (reschedules after reboot from a local copy). While a patient is signed in, the patient shell keeps the daily alarms in step with Firestore reminders; log out cancels them. One-off "Remind me in 2 hours / 15 minutes" alarms use the same receiver, but aren't stored, so a reboot drops them.
- **Components:** `ChipGrid` (equal-width choice chips; fewer per row above font scale 1.3), `StepperRow` (− value +, tap the value to type it; custom value text, e.g. "9 AM"), `LabelValueRow` (label left, value right, "Not set" / "Closed" when empty), `NumberInputDialog`, `DcSwitch`, `InitialsAvatar`, `RadioCard` (radio card that grows with its text, used for the sharing choice), optional icon on `SecondaryButton`, compact `SegmentedControl` (7D / 30D / 90D in a card header); `GlucoseLineChart` (Canvas, target band, gaps for days without readings), reused later by Patient details.
- **Start-up:** if the account's role can't be read (e.g. offline on a fresh install), the app shows the reason with Try again and Log out instead of signing the user out; it signs out only when the account record is missing.
- **Doctor access:** a doctor can see a sharing patient's data only while the patient has a pending or confirmed appointment with them. Booking adds the doctor to `doctorIds`; cancelling (patient) or declining (doctor) removes them when no other pending or confirmed appointment with that doctor remains, and the patient's app also removes any leftovers when it opens (this cleaned up old data and covers declines made offline). These checks read from the server only, so offline they remove nothing rather than trusting stale data. Checked on the emulator: cancelling one of two bookings kept access, cancelling the last removed it, and a decline locked Patient details at once.
- **Errors:** `isPermissionDenied()` tells a rules refusal apart from other failures (Patient details turns it into Data not shared). `toUserMessage()` unwraps the CancellationException Firestore's `snapshots()` flows fail with, so live screens show the real reason instead of "Something went wrong".
- **Navigation:** pages above the patient tabs can return to a given tab (`PatientTab`, via the `PatientMain` entry's saved state).
- **Defaults:** new patients get 3 reminders (7:00 AM fasting, 8:30 PM after dinner, 10:30 PM bedtime off).
- **Security rules:** `firestore.rules` (last published 2026-10-15). A doctor may update a patient's record only to take their own id off `doctorIds` (after declining). Also adds `doctors/{id}/bookedSlots/{startMillis}`: public taken times with no patient details; created only in the same batch as the matching appointment, never overwritten (so a second request for a time fails), deleted by the doctor or the booking patient. Creating an appointment requires its slot.
- **Debug only:** "Add demo data" on the Profile tab fills an account with 30 days of readings (3 a day, a few highs and lows) and today's activity. Demo readings have fixed ids, so pressing it again overwrites instead of duplicating.
- **Tests:** 59 unit tests (late-night greeting; assistant reply parsing, cut-off and rate-limit messages, not-configured check, patient summary, Markdown stripping; doctor working-hours rows and the hours check; doctor appointments grouping and status text; Patient details short status and returning-patient check, compact time; profile texts: shared-with list, goals line, HbA1c; doctor dashboard lists and greeting, upcoming appointments, validators incl. glucose 20–600 and target range, glucose classifier, next check, date labels, result text per state, default meal by time, history stats, reminder names, next alarm time, doctor slots and working-hours text, doctor search/filter, initials), all passing. Booking and the double-booking refusal were checked against the live rules.

## Differences from the design

- Sign-in uses email only (phone sign-in costs money on Firebase).
- Doctor specialization is a fixed dropdown, so "Find a doctor" filters work.
- Gender and diabetes type start unselected; tapping the chosen gender again clears it.
- Doctor working hours start at 9 AM – 5 PM at sign-up; the doctor changes days and hours on their Profile tab.
- Home: no notification bell (no notifications screen in the design); the line under the reading shows its type ("After meal").
- "Log meal" on Home opens the Log tab on its "Meal & activity" segment.
- Result: the design's button labels exist in its data but aren't drawn; built as primary button + two secondary buttons per the design spec. System Back acts like Close (goes Home).
- Result: "Needs attention" for a very low reading (< 54) says to take fast-acting sugar first; the design only shows a very high example. The reading's note isn't shown (not in the design).
- Result: the meta line shows the reading type ("After meal · Today, 9:30 AM"), not a meal name like "After breakfast".
- Reminders use exact alarms instead of the plan's inexact ones: Android gave inexact alarms up to a 1-hour window, too late for a 15-minute low recheck. `USE_EXACT_ALARM` is fine for this project but would need justifying under Google Play policy if published.
- Meal & activity: the meal type is preselected by time of day (Breakfast 4–10, Lunch 11–15, Dinner 18–22, otherwise Snack). Saving with no description saves only the activity. Tapping a stepper's number opens a dialog to type it (steps would otherwise take dozens of taps). Save shows "Saved." and goes to Home.
- History: days without readings leave a gap in the chart line rather than joining across it. The y-axis is 40–260 as designed but stretches if an average falls outside. 90-day labels are the months the range covers. Readings aren't tappable (no design for it).
- Reminders & goals: tap a reminder to change its time and reading type or delete it; "Add reminder" uses the same dialog (clock dial + type chips). Names follow the time ("Morning / Afternoon / Evening / Bedtime check"). Changes are a draft until "Save changes"; Back with unsaved changes asks to discard. Target range must be From 50–150, To 100–300 and From < To. Goal limits: water 1–30, steps 500–50,000, active 5–300 minutes.
- Find a doctor: search matches name, specialization or clinic. Ratings show "New" (no reviews feature). "Next available" is the first working day in the next 2 weeks with a slot still ahead (it doesn't subtract booked slots).
- Doctor dashboard: no notification bell (no notifications screen). Answered requests stay in place with their result until you leave; "Declined · Patient notified" became "Declined · The patient will see this" (no push). "Data shared" / "Private" is decided by trying to read the patient's record (the rules allow it only if they share). The greeting uses "Dr." + surname.
- Request sent: follows the appointment live, so the title, message and status chip change when the doctor approves or declines ("Awaiting confirmation" / "Confirmed" / "Declined" / "Cancelled"). The design's "We'll notify you" became "Their reply will show here and on Home" (no push notifications). Added "Cancel appointment" (with a confirm dialog; frees the slot) and, when declined, "Choose another time". Back acts like Close (goes Home). The "Appointment confirmed" look was checked after a doctor approved.
- Doctor profile: shows the clinic address under its name. Dates are the next 5 working days with times left (design shows a Mon–Fri row); booked times are hidden; no time is preselected. If someone books the same time first, the request fails with "Someone just booked that time". Offline, the request is queued by Firestore and the app says so.
- Profile & privacy: the sharing choice saves as soon as it's tapped (no Save button, as in the design). "Shared with Dr. …" lists every doctor in `doctorIds`, the same list the security rules check; while sharing with no bookings yet it says "No doctors yet. Doctors you book with will be able to view it." Edit opens a bottom sheet for name, age, gender, diabetes type, medication and HbA1c (the design links Edit to the sign-up form); email can't be changed. Age and gender are editable but not shown on the card (the design's card has type, medication, HbA1c and targets). Unset medication or HbA1c shows "Not set". Daily targets opens Reminders & goals.
- App icon: the DiaCare drop (white, with a small highlight) on brand blue as an adaptive icon, with a themed (monochrome) layer and a rounded-square fallback for Android 7.x. The greeting says "Hello" from midnight to 5 AM.
- Errors on Home, the doctor dashboard and Profile show only the message (and on Home the quick actions, on Profile Log out); before, the defaults behind the message looked like real data ("No readings yet", 0/8, "Private").
- Offline: approving, declining and cancelling are local-first like the other writes (shown at once, sent later) instead of waiting 15 s and showing a red error. A booking made offline still waits 15 s for the server (only it knows whether the time is free), then opens Request sent with "You're offline. This is saved on this phone and will be sent when you're back online."; the note clears once it reaches the server. If the server later refuses it (the time was taken), the page says the appointment isn't available any more and to book again. Request sent retries its listener a few times when refused, because after an offline request the listener can reach the server first. Checked with airplane mode on the emulator (booking and cancelling).
- Edit sheets (patient Profile, Doctor account) can't be swiped or tapped away while saving.
- Large text: fixed heights that held text became minimum heights (buttons, chips, steppers, role cards, day rows, status pills and chips, list rows, History summary, Find a doctor search, booking dates, bottom bar), so nothing clips; at normal size the screens look as before. The glucose input widens with the font size. Fixed-width chips and the Home quick actions shrink a long word slightly rather than breaking it, and above font scale 1.3 the meal chips go two to a row and the diabetes-type chips two to a row. Bottom bar labels stay on one line. Doctor Appointments rows show the status under the name (the name was squeezed beside it), and schedule names may use two lines. Checked on the emulator at font scale 2.0 (Home, History, Log, Meal & activity, Doctor profile, Appointments, Dashboard).
- TalkBack: reminder switches are labelled ("Morning check, 7:00 AM"); assistant replies and "Thinking…" are announced as they arrive; Patient details' reading dots read out their status; the "Data not shared" card scrolls when large text doesn't fit. Decline is disabled while a request is being answered. The filter pills and the compact 7D / 30D / 90D switch are 44 dp touch targets, as the design spec asks.
- Doctor account (16): Edit opens a bottom sheet with the sign-up fields except email and password (name, phone, licence, specialization, clinic, address, years). Working hours' Edit opens a sheet with the 7 day switches and Opens / Closes steppers (whole hours); the hours must fit at least one 90-minute appointment and at least one day must be open; appointments already booked keep their times. Hours rows group neighbouring days with the same hours ("Monday – Friday", "Saturday – Sunday · Closed"). The design's Settings rows have no screens: "Account settings" opens the same details sheet, and "Notifications" says there are no push notifications yet (new requests show live on the dashboard).
- Assistant (09): uses Groq instead of the plan's Firebase AI Logic, set up like the sumath web project's chat: any OpenAI-compatible provider, chosen by `chat.baseUrl`, `chat.model` and `chat.apiKey` in `local.properties` (not committed; read into `BuildConfig`). Defaults: `https://api.groq.com/openai/v1` and `openai/gpt-oss-120b`; temperature 0.3, up to 1024 tokens (the model spends some on hidden reasoning). Without a key the assistant says it isn't set up. (Firebase AI Logic was tried first; its requests were refused with "App Check token is invalid" even after enforcement was turned off in the console, so it was dropped.) Each question is sent with a system prompt (not a doctor; never changes medicines or doses; below 54 / above 250 mg/dL or feeling unwell → contact their doctor or emergency services) and a summary of the patient's data: first name, diabetes type, HbA1c, targets, goals, today's activity, the last 7 days of readings (up to 30) and the 5 latest meals. Email, surname and medication are never sent. The chat is kept in memory only (leaving the screen clears it) and the last 10 messages go with each question. A failed question goes back into the input with a plain message ("The assistant is busy. Try again in a minute." etc.). Replies are shown as plain text (stray Markdown is stripped). The greeting uses the first name; a timestamp sits above the chat, as in the design.
- Appointments tab (no design; built in the dashboard's style): "Appointments" title, Upcoming / Past switch, appointments grouped by day ("Today", "Tomorrow", "Mon, 19 Oct"; past days use "Yesterday"). Each row shows time, patient, a status chip (Pending blue, Confirmed green, Declined red, Cancelled grey) and opens Patient details. Upcoming runs soonest first and keeps declined and cancelled ones so cancellations are visible; pending ones have Decline / Approve. Past runs newest first; a request nobody answered before its time shows "Not answered" instead of Pending.
- Patient details / Data not shared: one page that shows whichever the rules allow; it covers the doctor's bottom bar like other full pages. It reads live, so if the patient stops sharing while it's open it switches to Data not shared (reasoned from the listeners; not tried with two devices). If they start sharing, the doctor has to reopen it. The Latest card says "In range / Low / High / Very low / Very high" (shorter than the Result labels, to fit). The average is always the last 7 days, whatever range the chart shows. Recent readings are the newest 3 ("7:00 AM", "Yest. 2:30 PM" or "6 Oct"); meals are the newest 2, newest first; a "Today's activity" caption was added above the goal bars. HbA1c or readings missing show "–" with "Not recorded" / "No readings". The locked header's line under the name is "New patient", or "Returning patient" if this doctor approved an earlier visit (the design only shows "New patient").
- Log glucose: reading type starts unselected and must be chosen (design shows "After meal" preselected); future dates and times are blocked; notes are capped at 200 characters.

## Test accounts (Firebase Auth)

`patient.test@diacare.dev` (has demo data), `patient2.test@diacare.dev`, `doctor.test@diacare.dev`, `claude.log.test@diacare.dev` (throwaway patient, made while testing Log glucose), `claude.doctor.test@diacare.dev` (throwaway doctor "Dr. Claude Test", made while testing the dashboard), `claude.profile.test@diacare.dev` (throwaway patient "Claude Profile": demo data, one meal, sharing on; all its test bookings with Dr. Claude Details and Test Doctor are now cancelled or declined, so no doctor can see its data), `claude.details.test@diacare.dev` (throwaway doctor "Dr. Claude Details", clinic "For testing only", made while testing Patient details). Passwords are not stored in the repo.

## Remaining work

### Phase 9 — Polish
- Demo run end to end on a real phone, including the number keyboard (the emulator showed letters for number fields) and a quick TalkBack pass.

### Known gaps (decide whether to fix)
- One-off "Remind me in 2 hours / 15 minutes" alarms are lost if the phone restarts first (daily reminders survive).
- Pending requests whose time has passed drop off the dashboard; the Appointments tab lists them under Past as "Not answered". The patient's side still shows "Awaiting confirmation" if they open it.
- "Next available" on Find a doctor doesn't subtract booked slots.
- Doctor ratings: no reviews feature, so every doctor shows "New".
- A patient can open only their next appointment (Home's card, or Request sent right after booking), so a later one can't be viewed or cancelled until the earlier ones pass. A "My appointments" list would fix this.
- Renaming yourself (patient or doctor Profile) doesn't update the name already copied onto existing appointments; changing a doctor's specialization or clinic doesn't either.
- Doctor licence verification is out of scope (anyone can sign up as a doctor).
- Screens that stay open across midnight keep showing the day they opened (Home's activity and next check, the doctor dashboard's "today"); reopening the screen refreshes them.
- A doctor offline with nothing cached may see Patient details as shared but empty; the "Data shared" check on the dashboard treats a network error as Private until the dashboard is reopened.
- `USE_EXACT_ALARM` would need justifying under Google Play policy if the app were published.
- The Groq API key is built into the APK (from `local.properties`), so anyone with the APK could extract it. Fine for a demo on your own devices; use a key made for this app, revoke it after the project, and for a published app move the call behind a server.
- The assistant sends the patient summary to Groq with each question; mention this in the report's privacy section.
- Firebase AI Logic is still switched on in the Firebase console (unused, App Check enforcement off); it can be turned off.

## Next up

1. Demo run on a real phone (Phase 9).
2. Consider a patient "My appointments" list (see known gaps).

## Open questions

- Confirm critical thresholds 54 / 250 mg/dL with the supervisor.
