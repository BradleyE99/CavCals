# CavCals

**Snap a photo of your meal, get its calories and macros, and see how your day stacks up against your friends.**

CavCals is a native Android app (Kotlin + Jetpack Compose) backed by Firebase. You photograph a plate with the in-app camera, a Cloud Function identifies the foods with an AI vision model and looks up their nutrition in the USDA database, and you correct the portions before saving the meal to Firestore. The Calendar tab tracks each day against your goals, and the Macro tab compares your day with friends'.

CS 4720, Fall 2026, final project. Team: **Bradley Elder** and **Grant MacMillan**.

## Submission links

| What | Link |
|---|---|
| GitHub repo | https://github.com/BradleyE99/CavCals |
| APK (release build) | `TODO: paste APK link` |
| Demo day slides | `TODO: paste slides link` |
| Project webpage | `TODO: paste GitHub Pages link` |

### Firebase security rules

![Firestore security rules in the Firebase console](docs/firestore-rules.png)

`TODO: save a screenshot of Firestore > Rules in the Firebase console as docs/firestore-rules.png`

The full rules are in [`firestore.rules`](firestore.rules). Nothing runs in test mode: every collection requires sign-in, and each one limits reads and writes to its owner, to friends, or to the Cloud Function only.

## Install the APK

1. Download the APK from the link above onto an Android phone (Android 7.0 / API 24 or newer).
2. Open it and allow "Install unknown apps" for your browser or file manager when asked.
3. Create an account with email and password, or tap **Sign in with Google**.

The app needs an internet connection. Camera permission is asked the first time you open the camera; you can also pick a photo from the gallery instead.

## Features

### Required features

- **Login with Firebase Authentication.** Email/password sign-in and account creation, with field validation, a password visibility toggle, a loading state, and friendly error messages. The Firebase session decides which screen shows, so a relaunch with a saved session skips the login screen.
- **Five feature screens** behind a floating bottom bar, plus the login screen:
  - **Scan:** take or choose a meal photo, see the foods found with calories, protein, carbs, and fat, edit each portion (totals update instantly), and save the meal. Low-confidence guesses are flagged so the user knows to check them.
  - **Calendar:** a week strip with a date picker (swipe to change weeks). Shows the chosen day's totals on a calorie ring and macro progress bars against your goals, plus the meals saved that day.
  - **Macro:** pick friends and compare your day's calories and macros side by side, with a bar per person and a trophy for the leader.
  - **Friends:** search people by username, send, accept, decline, or cancel friend requests, and remove friends.
  - **Settings:** pick a unique username, light/dark mode, units, and daily goals. Sign out is here.
- **Survives interruption.** UI state lives in ViewModels (StateFlow) and `rememberSaveable`, so rotating, taking a call, or backgrounding the app keeps the selected tab, the scan results, the open camera and its chosen lens, and the selected day. Firestore listeners stay alive for 5 seconds after a screen stops, so a rotation doesn't restart queries. CameraX is bound to the lifecycle, so the camera closes in the background and reopens on return.
- **User data in Cloud Firestore, protected by real rules.** Meals are saved to `users/{uid}/meals` and read back by day. Usernames are claimed in a transaction so no two accounts can share one (case-insensitive).
- **Interaction with other users' data.** The Friends tab reads other users' public profiles and friend requests, and the Macro tab reads your friends' meals. The rules only allow this after both people agree to be friends.
- **Polish.** A custom UVA-themed Material 3 design with Google Fonts, light and dark themes, animated tab transitions, haptic feedback, a scanning animation while a photo is analyzed, and a confetti animation (Lottie) when a meal is saved.

### Optional features (XP)

`TODO: keep only the features you proposed at Show & Tell 1.`

| XP | Feature | How CavCals uses it |
|---|---|---|
| 25 | Camera used directly in-app | CameraX live preview with a shutter button and front/back lens switch inside the app (`CameraCaptureScreen.kt`). The photo is sent for analysis and never stored. |
| 20 | External API | The `analyzeMeal` Cloud Function calls the **Anthropic Claude API** (vision) to identify foods and estimate grams, and the **USDA FoodData Central API** for per-100 g nutrition. USDA results are cached in Firestore. |
| 20 | Accelerometer (shake) | Shake the phone after a scan to bring up a "Save or delete?" prompt, so you don't have to scroll to the bottom (`ShakeDetector.kt`). |
| 15 | 3+ settings in DataStore | Light/dark mode, weight unit (grams/ounces), energy unit (kcal/kJ), and daily calorie, protein, carb, and fat goals (`UserPreferences.kt`). |
| 10 | Google sign-in | Credential Manager account picker, exchanged for a Firebase credential (`LoginViewModel.kt`, `AuthRepository.kt`). |

## How a scan works

```
Android app ──(JPEG, base64)──▶ analyzeMeal (Firebase Cloud Function)
                                   ├─1─▶ Claude vision: which foods, roughly how many grams?
                                   ├─2─▶ USDA FoodData Central: per-100 g macros (cached in foods/{foodId})
                                   └─3─▶ scale by grams and sum
◀──────────── { items[], totals } ─┘
User edits grams → the app rescales locally (no second call)
```

For each food $i$ with weight $w_i$ grams and per-100 g value $m_i^{(100)}$:

$$
m_i = m_i^{(100)} \cdot \frac{w_i}{100}, \qquad M_{\text{plate}} = \sum_i m_i
$$

The API keys stay server-side as Firebase secrets, so nothing secret ships in the APK. Each user gets 30 scans per day, counted by the function in `usage/{uid}`. See [`functions/README.md`](functions/README.md) for the function's setup, local testing, and costs.

## Tech stack

- Kotlin, Jetpack Compose, Material 3, ViewModel + StateFlow (unidirectional data flow)
- Firebase Authentication (email/password and Google), Cloud Firestore, Cloud Functions (TypeScript, Node 22)
- CameraX, Preferences DataStore, accelerometer via `SensorManager`, Lottie
- Unit tests: JUnit for units, usernames, friends, settings parsing, and shake detection; `npm test` for the function's macro math and USDA parsing

## Build from source

### Firebase setup

The app needs `app/google-services.json`, which is not committed to the repo (it is gitignored).

1. Open the Firebase console and go to **Project settings > General > Your apps**.
2. Select the Android app and download `google-services.json`.
3. Place it at `app/google-services.json`.

### Release APK

A signed release build reads its keystore from `local.properties` (never committed):

```
cavcals.release.storeFile=C:/keys/cavcals-release.jks
cavcals.release.storePassword=...
cavcals.release.keyAlias=cavcals
cavcals.release.keyPassword=...
```

Then run `./gradlew assembleRelease`. The APK is written to `app/build/outputs/apk/release/`. Without these lines the release APK is unsigned and won't install. For Google sign-in to work in the release build, the release key's SHA-1 must be added to the Android app in the Firebase console.

### Firestore rules

`firestore.rules` is the source of truth for who can read and write what. After changing it, deploy it:

```
firebase deploy --only firestore:rules
```

The Friends tab and the friend comparison on the Macro tab need these rules deployed. Until then, those screens show "Couldn't load your friends".

| Collection | Who can access it |
|---|---|
| `users/{uid}` | Only the owner. Username changes must match a claim in `usernames`. |
| `users/{uid}/meals` | Owner writes; owner and friends read. |
| `users/{uid}/friends` | Created only by accepting a pending request, on both sides at once. Either friend can delete. |
| `publicProfiles/{uid}` | Any signed-in user can read (username only, no email). Owner writes. |
| `friendRequests/{from}_{to}` | Only the two people involved. |
| `usernames/{name}` | One claim per name, never overwritten. |
| `foods`, `usage` | Written only by the Cloud Function. Clients can read `foods` and have no access to `usage`. |

### Friends

Friending is mutual: you send a request, and only after the other person accepts can either of you see the other's meals. Only people who picked a username (Settings) can be searched for.

- `publicProfiles/{uid}`: `{username, usernameLower}`, the only part of a profile other users can read. Written together with the username; older accounts get one on their next app start.
- `friendRequests/{from}_{to}`: a pending request, visible only to the two people involved.
- `users/{uid}/friends/{friendUid}`: written on both sides when a request is accepted, deleted on both sides when either person removes the other.
- `users/{uid}/meals`: readable by the owner and by anyone in the owner's friends list.

## AI usage

`TODO: check this matches what you both actually did, and fill in the specifics.`

Following the course AI policy, here is how we used AI. We reviewed, tested, and can explain all of the code we submitted.

- **Coding assistant.** We used Claude Code (Anthropic) during development. We wrote detailed prompts for each feature (for example, the login flow), naming the course techniques to use (Compose, ViewModel and StateFlow, repositories, Firebase Auth), and asked for teaching comments so we could follow every decision. We reviewed each change, tested it on the emulator and on phones, and fixed or rewrote what didn't fit. `TODO: list which features were AI-assisted and which you wrote mostly by hand.`
- **Planning and debugging.** We used Claude to compare approaches (for example, Claude vision + USDA instead of training a food classifier), to design and debug the Firestore security rules, and to explain errors.
- **Inside the app.** The meal analyzer calls the Claude API (`claude-opus-5-5`) at runtime to recognize foods in a photo and estimate portions. Nutrition numbers come from the USDA database, not from the AI, and the user can correct every portion before saving.
- **This README** was drafted with Claude from our code and our previous README, then edited by us.
