# MenstrualHub

A native Android menstrual health tracker using Java, XML layouts, SQLite, and Firebase Authentication.

## Features

- Required account registration and sign-in
- Period, flow, symptom, pain, and note records
- Cycle-length, estimated ovulation, fertile-window, and next-period estimates
- Pregnancy/LMP-based due-date estimates and test-result logging
- Menstrual-health screening prompts and urgent-care guidance
- On-device SQLite storage

This app provides estimates and screening guidance, not medical diagnoses or confirmed pregnancy results.

## Firebase setup

1. Create an Android app in Firebase with package name `com.bright.menstrualhub`.
2. Enable Email/Password in Firebase Authentication.
3. Download `google-services.json`.
4. Place it at `app/google-services.json`.
5. Add `id 'com.google.gms.google-services' version '4.4.2' apply false` to the root Gradle plugin block.
6. Apply `id 'com.google.gms.google-services'` in `app/build.gradle`.

Until Firebase configuration is added, account operations use secure local SQLite records (PBKDF2 password hashes). This fallback is suitable for development but not multi-device production authentication.

## Build

Open the repository in Android Studio. The project uses Android Gradle Plugin 8.5.2, compile/target SDK 35, and Java 17.
