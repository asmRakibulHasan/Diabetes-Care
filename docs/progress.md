# DiaCare — progress

What's built, what's next, and where the app differs from the design.
Plan: `docs/implementation-plan.md` · Design summary: `docs/design-spec.md`

Last updated: 2026-10-12 (Doctor dashboard)

## Phases

| Phase | Status | Notes |
|---|---|---|
| 0 Setup | Done | Firebase (Auth + Firestore), Gradle, theme, `AppContainer` |
| 1 Components | Done | Buttons, text field, chips, segmented control, switch row, cards, status pill, range bar, bottom bar |
| 2 Auth | Done | Welcome, Sign in, patient and doctor sign-up, role check, password reset, auto sign-in, log out |
| 3 Patient logging | Done | Home, Log glucose, Result, Meal & activity |
| 4 Tracking | Done | History, Reminders & goals, daily reminder notifications |
| 5 Doctors & booking | Done | Find a doctor, Doctor profile (booking), Request sent (live status, cancel) |
| 6 Doctor side | In progress | Dashboard done; Appointments, Patient details/locked, Doctor account next |
| 7 Privacy | Partly done | Security rules written and published; Profile sharing toggle not built |
| 8 AI assistant | Not started | |
| 9 Polish | Not started | |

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
| 09 | Assistant | Placeholder |
| 10 | Find a doctor | Done (Doctors tab) |
| 11 | Doctor profile | Done |
| 11b | Request sent | Done (also opened from Home's appointment card) |
| 12 | Profile & privacy | Placeholder (Log out + debug demo data) |
| 14 | Doctor dashboard | Done (Appointments and Profile tabs are placeholders; Profile has Log out) |
| 15 | Patient details | Placeholder (schedule rows open it) |
| 15b | Data not shared | Not started |
| 16 | Doctor's own profile | Not started |
| — | Doctor appointments tab (not in design) | Not started |

## Built so far (beyond screens)

- **Data:** `AuthRepository`, `DoctorRepository` (all doctors, one doctor, booked slots, whether the doctor may read a patient's data), `AppointmentRepository` (request: appointment + booked slot + `doctorIds` in one batch, waits for the server; observe one appointment live; a doctor's appointments; approve; decline and cancel each change the status and free the slot in one batch), `PatientRepository` (live Firestore flows for name, profile, latest reading, readings since a date, today's activity, reminders, appointments; `addReading`, `addMeal`, `setActivity`, `saveRemindersAndGoals` (one batch) wait at most 3 s for the server, so offline saves don't hang).
- **Logic:** `GlucoseClassifier` (critical < 54 or > 250 mg/dL), next-reminder logic, date formatting, `Stats` (daily/weekly buckets, average/high/low, readings by day), `Slots` (a doctor's slot times, open slots on a day, next available day).
- **Theme:** dialogs, date and time pickers use white and brand blue (no Material purple tints); default text colour is the design navy (#172B4D) everywhere, including auth screens.
- **Reminders:** `ReminderScheduler` (exact alarms via `USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM` ≤ API 32, inexact fallback), `ReminderReceiver` (notification channel "Glucose checks"; queues a daily reminder's next day; tap opens Log glucose) and `BootReceiver` (reschedules after reboot from a local copy). While a patient is signed in, the patient shell keeps the daily alarms in step with Firestore reminders; log out cancels them. One-off "Remind me in 2 hours / 15 minutes" alarms use the same receiver, but aren't stored, so a reboot drops them.
- **Components:** `StepperRow` (− value +, tap the value to type it), `NumberInputDialog`, `DcSwitch`, `InitialsAvatar`; `GlucoseLineChart` (Canvas, target band, gaps for days without readings), reused later by Patient details.
- **Errors:** `toUserMessage()` unwraps the CancellationException Firestore's `snapshots()` flows fail with, so live screens show the real reason instead of "Something went wrong".
- **Navigation:** pages above the patient tabs can return to a given tab (`PatientTab`, via the `PatientMain` entry's saved state).
- **Defaults:** new patients get 3 reminders (7:00 AM fasting, 8:30 PM after dinner, 10:30 PM bedtime off).
- **Security rules:** `firestore.rules` (last published 2026-10-12). Adds `doctors/{id}/bookedSlots/{startMillis}`: public taken times with no patient details; created only in the same batch as the matching appointment, never overwritten (so a second request for a time fails), deleted by the doctor or the booking patient. Creating an appointment requires its slot.
- **Debug only:** "Add demo data" on the Profile tab fills an account with 30 days of readings (3 a day, a few highs and lows) and today's activity. Demo readings have fixed ids, so pressing it again overwrites instead of duplicating.
- **Tests:** 39 unit tests (doctor dashboard lists and greeting, upcoming appointments, validators incl. glucose 20–600 and target range, glucose classifier, next check, date labels, result text per state, default meal by time, history stats, reminder names, next alarm time, doctor slots and working-hours text, doctor search/filter, initials), all passing. Booking and the double-booking refusal were checked against the live rules.

## Differences from the design

- Sign-in uses email only (phone sign-in costs money on Firebase).
- Doctor specialization is a fixed dropdown, so "Find a doctor" filters work.
- Gender and diabetes type start unselected; tapping the chosen gender again clears it.
- Doctor working hours are fixed at 9 AM – 5 PM at sign-up; editing comes with the doctor profile screen.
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
- Log glucose: reading type starts unselected and must be chosen (design shows "After meal" preselected); future dates and times are blocked; notes are capped at 200 characters.

## Test accounts (Firebase Auth)

`patient.test@diacare.dev` (has demo data), `patient2.test@diacare.dev`, `doctor.test@diacare.dev`, `claude.log.test@diacare.dev` (throwaway patient, made while testing Log glucose), `claude.doctor.test@diacare.dev` (throwaway doctor "Dr. Claude Test", made while testing the dashboard). Passwords are not stored in the repo.

## Next up

1. Phase 6: Appointments tab, Patient details / Data not shared, Doctor account.
2. Phase 7: Profile & privacy tab (share toggle), which Patient details depends on.
3. More doctor accounts for testing filters (only `doctor.test@diacare.dev` exists).

## Open questions

- Confirm critical thresholds 54 / 250 mg/dL with the supervisor.
- Home greets "Good evening" between midnight and 5 AM (existing greeting logic).
