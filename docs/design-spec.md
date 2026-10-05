# DiaCare — design spec

Source: Design canvas "Diabetes Care App" (https://claude.ai/artifact/PELHYh3ZXpUuDM1XB6iok9), 22 artboards, phone 390 dp wide.
Two roles share one app: **Patient** and **Doctor**. Brand name on screen: **DiaCare** (blood-drop logo).

## Navigation map

```
Welcome ──(role: Patient|Doctor)──► Create account ──► (Patient) PatientRegister ─► Home
   │                                                   (Doctor)  DoctorRegister  ─► DoctorDashboard
   └──► SignIn (segmented Patient|Doctor) ─► Home | DoctorDashboard

Patient bottom nav: Home · Log · Doctors · Profile
  Home ─► LogGlucose ─(save)─► Result{Normal|High|Low|Critical} ─► Home / Assistant / FindDoctor
  Home ─► History, MealLog, Assistant, FindDoctor, Reminders (via "Edit" goals), RequestSent (appointment card)
  Log tab: segmented Glucose | Meal & activity  (+ "History" link top-right)
  Doctors: FindDoctor ─► DoctorProfile ─(Request appointment)─► RequestSent ─► Home
  Profile ─► Reminders, edit health profile, privacy toggle, Log out ─► Welcome

Doctor bottom nav: Dashboard · Appointments · Profile
  DoctorDashboard ─► PatientDetails (data shared) | PatientLocked (private)
  DoctorAccount (own profile) ─► Log out ─► Welcome
```

## Screens

| # | Screen | Key content / behaviour |
|---|---|---|
| 01 | Welcome | Hero card (126 mg/dL, "In range", "Next check 7:30 PM"), "Manage diabetes with confidence.", role radio cards (Patient: "Track and manage my diabetes" / Doctor: "Care for my patients"), Create account (routes by role), Sign in |
| 01b | Sign in | Back, "Welcome back", segmented Patient/Doctor, Email or phone, Password (show toggle), Forgot password?, Sign in, "New here? Create account" |
| 02 | Patient register | Step 1 Account: full name, email/phone, password. Step 2 Health profile: age (years), gender chips (Female/Male/Prefer not to say, optional), diabetes type (Type 1/Type 2/Gestational), baseline HbA1c % ("From your latest lab report. You can add it later."). CTA "Complete setup" |
| 13 | Doctor register | Basic: name, email, phone, password. Professional: license no., specialization, clinic name, clinic address, years of experience. Working hours: 7 day rows with switch (on = "9:00 AM – 5:00 PM", off = "Closed"; Mon–Fri on by default). CTA "Create account & sign in" |
| 03 | Home | "Good morning, Sarah"; latest reading card (value, time, status pill, context "2 hours after breakfast", range bar 70–180, View history); quick actions: Log glucose, Log meal, Ask AI, Book doctor; Daily goals w/ Edit (water 5/8 glasses, steps 4,200/7,000, active 24/30 min); Coming up: next glucose check (7:30 PM · Before dinner), appointment card (doctor, date, "Pending") |
| 04 | Log glucose | Big numeric input (mg/dL), "Your target: 70–180 mg/dL"; reading type chips Fasting / Before meal / After meal / Bedtime; Date, Time, Note (optional) rows; "Save reading" |
| 05a–d | Result | Same layout, 4 variants. "Reading saved", value, meta (type · time), message, status pill, range bar Low ‹70 · 180› High with marker, "What you can do" tip, advice, primary + 2 secondary buttons (table below) |
| 06 | History | Range segmented 7/30/90 Days; line chart (daily avg for 7d, weekly avg for 30/90d), target band 70–180; Average/Highest/Lowest stats; readings list grouped by day (value, type, time, out-of-range flag) |
| 08 | Meal & activity | Meal chips Breakfast/Lunch/Dinner/Snack; "What did you eat?" text; Today's activity steppers: Water (±1, goal 8), Steps (±100, goal 7,000), Active minutes (±5, goal 30); Save |
| 07 | Reminders & goals | Glucose reminder list with switches (Morning 7:00 AM Fasting ✓, Evening 8:30 PM After dinner ✓, Bedtime 10:30 PM ✗), Add reminder; target range From/To mg/dL ("Set this with your doctor."); goal steppers water (±1, min 1), steps (±500, min 500), active (±5, min 5); Save changes |
| 09 | Assistant | AI chat, subtitle "Uses your readings, meals and goals", disclaimer "AI guidance does not replace professional medical advice.", message bubbles, input |
| 10 | Find a doctor | Search field; filter chips All / Diabetes specialist / General physician / Nutritionist; cards: initials avatar, name, role, rating, years exp, next available, View profile |
| 11 | Doctor profile | Avatar, name, specialty; rating, experience, clinic, working hours; date picker (Mon–Fri row of days), time slots (10:00, 11:30, 2:00, 4:30); summary line; "Request appointment" |
| 11b | Request sent | Confirmation: doctor, date, time, clinic, status "Awaiting confirmation"; Back to home |
| 12 | Profile & privacy | Avatar initials, name, email, Edit; health profile (type, medication, HbA1c, targets); **Share health data** radio: Private (default) / Share with my doctors ("Doctors you've booked with can view…"); note when shared; Log out |
| 14 | Doctor dashboard | Greeting + date; New requests (count) with Approve/Decline → "Approved · Added to schedule" / "Declined · Patient notified"; Today's schedule list (time, patient, "Data shared" or "Private", "Next" badge) → PatientDetails or PatientLocked |
| 15 | Patient details | Header (initials, name, diabetes type, "Data access allowed", appt time); stats Latest (+status), 7-day average, HbA1c; trend chart 7D/30D/90D; recent readings; Lifestyle: meals, water/steps/active vs goals |
| 15b | Patient locked | "This patient has not shared their health data." + explanation |
| 16 | Doctor account | Professional details (license, experience, clinic, address), working hours w/ Edit, Settings (Notifications, Account settings), Log out |

## Glucose classification (mg/dL, default target 70–180)

| Status | Rule (inferred from samples) | Colour fg / tint / dot | Primary CTA | Secondary |
|---|---|---|---|---|
| Within range | 70–180 | #1E7A52 / #E8F6EF / #36B37E | Done → Home | Ask AI, Contact doctor |
| Above target | 181–~250 (sample 212) | #8F5A00 / #FEF3E2 / #F5A623 | Remind me in 2 hours | Ask AI, Contact doctor |
| Below target | <70 (sample 62) | amber (same as high) | Remind me in 15 minutes | Ask AI, Contact doctor |
| Needs attention | very high (sample 312) | #B4232A / #FDECEC / #E5484D | Contact doctor | Ask AI, Close |

Range-bar marker position: `clamp((value-40)/310, 3%, 97%)`. Critical thresholds are **not specified** — need a decision (e.g. >250 or <54).
Copy per state is in the canvas (`Result*.dc.html`), e.g. low: "Have 15 g of fast-acting sugar… check again in 15 minutes."

## Data model (implied)

- **User**: id, role (PATIENT|DOCTOR), name, emailOrPhone, password.
- **PatientProfile**: age, gender?, diabetesType (TYPE_1|TYPE_2|GESTATIONAL), hba1c?, medication, targetLow=70, targetHigh=180, goals {water=8, steps=7000, activeMin=30}, shareWithDoctors=false.
- **DoctorProfile**: licenseNo, specialization, category, clinicName, clinicAddress, yearsExperience, rating, workingHours[day → open/closed, 9–5].
- **GlucoseReading**: value mg/dL, type (FASTING|BEFORE_MEAL|AFTER_MEAL|BEDTIME), timestamp, note?.
- **MealLog**: mealType (BREAKFAST|LUNCH|DINNER|SNACK), description, timestamp.
- **DailyActivity**: date, water, steps, activeMinutes.
- **Reminder**: name, time, readingType, enabled.
- **Appointment**: patientId, doctorId, dateTime, status (PENDING|APPROVED|DECLINED).
- Privacy rule: a doctor sees a patient's data only if the patient has shareWithDoctors=true **and** has booked with that doctor.

## Design tokens

| Token | Hex | Use |
|---|---|---|
| primary | #2F6FE4 | buttons, links, selected borders, chart line |
| primaryDark | #1F57C3 | pressed / selected text, active nav |
| primaryTint | #EEF3FE (#E8EFFD nav pill) | selected chip bg, icon tiles |
| textPrimary | #172B4D | |
| textSecondary | #5E6C84 (#44546F stronger) | |
| placeholder | #7A869A | |
| background | #F7F9FC | screen bg |
| surface | #FFFFFF | cards |
| segmentedBg | #EBEEF3 | segmented control track |
| border | #DDE3EB (#D9DFE8, #E1E6ED) | inputs, chips |
| divider | #EDF0F4 (#E7EBF1 nav top) | |
| switchOff | #C9D2DE | |
| success / warning / danger | see classification table | |

- Font: Roboto 400/500/700. Sizes: display 60 (glucose input), h1 24–30 bold, section 18 medium, body 15–16, label 14 medium, caption 12–13.
- Radii: 12 (inputs, buttons, chips), 16 (cards), 20 (hero cards), 22 (pill chips), 9 (segmented items).
- Heights: buttons 52, inputs 48–52, list rows 52–56, bottom nav 76, touch targets ≥44.
- Cards: white, 1px hairline shadow `0 1px 2px rgba(23,43,77,.05), 0 0 0 1px rgba(23,43,77,.04)`.
- Icons: outline stroke 1.8 (Material Symbols Outlined / Lucide-style equivalents).

## Open questions

- Critical glucose thresholds and whether low uses a separate "very low" state.
- Backend: local only (Room) vs remote (Firebase/REST) — needed for doctor ↔ patient features.
- AI assistant provider.
- "Appointments" tab for doctors has no dedicated screen in the canvas.
