# DiaCare — progress

What's built, what's next, and where the app differs from the design.
Plan: `docs/implementation-plan.md` · Design summary: `docs/design-spec.md`

Last updated: 2026-10-06 (after commit `df2aa35`)

## Phases

| Phase | Status | Notes |
|---|---|---|
| 0 Setup | Done | Firebase (Auth + Firestore), Gradle, theme, `AppContainer` |
| 1 Components | Done | Buttons, text field, chips, segmented control, switch row, cards, status pill, range bar, bottom bar |
| 2 Auth | Done | Welcome, Sign in, patient and doctor sign-up, role check, password reset, auto sign-in, log out |
| 3 Patient logging | In progress | Home done; Log glucose, Result screens, Meal & activity next |
| 4 Tracking | Not started | History, Reminders & goals, notifications |
| 5 Doctors & booking | Not started | Find a doctor, Doctor profile, Request sent |
| 6 Doctor side | Not started | Dashboard, Appointments, Patient details/locked, Doctor account |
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
| 04 | Log glucose | Placeholder (Log tab) |
| 05a–d | Result (in range, high, low, needs attention) | Not started |
| 06 | Glucose history | Placeholder |
| 07 | Reminders & goals | Placeholder |
| 08 | Meal & activity | Not started (inside Log tab) |
| 09 | Assistant | Placeholder |
| 10 | Find a doctor | Placeholder (Doctors tab) |
| 11 | Doctor profile | Not started |
| 11b | Request sent | Not started |
| 12 | Profile & privacy | Placeholder (Log out + debug demo data) |
| 14 | Doctor dashboard | Placeholder (Log out) |
| 15 | Patient details | Not started |
| 15b | Data not shared | Not started |
| 16 | Doctor's own profile | Not started |
| — | Doctor appointments tab (not in design) | Not started |

## Built so far (beyond screens)

- **Data:** `AuthRepository`, `PatientRepository` (live Firestore flows for name, profile, latest reading, today's activity, reminders, appointments).
- **Logic:** `GlucoseClassifier` (critical < 54 or > 250 mg/dL), next-reminder logic, date formatting.
- **Defaults:** new patients get 3 reminders (7:00 AM fasting, 8:30 PM after dinner, 10:30 PM bedtime off).
- **Security rules:** `firestore.rules` (published in the Firebase console on 2026-10-06).
- **Debug only:** "Add demo data" on the Profile tab fills an account with sample readings and today's activity.
- **Tests:** 13 unit tests (validators, glucose classifier, next check), all passing.

## Differences from the design

- Sign-in uses email only (phone sign-in costs money on Firebase).
- Doctor specialization is a fixed dropdown, so "Find a doctor" filters work.
- Gender and diabetes type start unselected; tapping the chosen gender again clears it.
- Doctor working hours are fixed at 9 AM – 5 PM at sign-up; editing comes with the doctor profile screen.
- Home: no notification bell (no notifications screen in the design); the line under the reading shows its type ("After meal").
- "Log meal" opens the Log tab until the Meal section exists.

## Test accounts (Firebase Auth)

`patient.test@diacare.dev` (has demo data), `patient2.test@diacare.dev`, `doctor.test@diacare.dev`. Passwords are not stored in the repo.

## Next up

1. Log glucose screen (value, reading type, date, time, note) → saves to `patients/{uid}/readings`.
2. Result screen in 4 states, with "Remind me in …" actions.
3. Meal & activity (second segment of the Log tab).

## Open questions

- Confirm critical thresholds 54 / 250 mg/dL with the supervisor.
