# Khidma (khidmaTest)

[![Platform](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Java-orange.svg)](https://www.java.com)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-24-blue.svg)](https://developer.android.com/about/versions/nougat)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-35-blue.svg)](https://developer.android.com/about/versions/15)
[![Firebase](https://img.shields.io/badge/Backend-Firebase-yellow.svg)](https://firebase.google.com)

A native Android service marketplace that connects **customers** with **local workers** in Jordan. Customers browse workers, send service requests, and rate completed jobs. Workers manage incoming jobs, track earnings, and build reputation. Administrators oversee users, jobs, and platform feedback through a dedicated dashboard.

> **Branding note:** The login screen displays **Khidma** ("Connecting you with trusted workers"), while the Gradle project and application ID use `khidmaTest`.

---

## Overview

**Khidma** is a role-based gig-economy application built in Java for Android. It enables customers to discover skilled workers by service type, location (Jordanian governorate), rating, and hourly rate — then request work directly through the app. Workers receive job offers, accept or reject them, log hours upon completion, and accumulate earnings. An admin role provides operational oversight without using the customer/worker navigation drawer.

The app is **fully cloud-backed** via **Firebase Authentication** and **Cloud Firestore**. There is no local database, REST API layer, or offline sync layer in the current codebase. All data flows through Firestore real-time listeners and one-shot queries.

**Target users:**

| Role | Description |
|------|-------------|
| **Customer** | Individuals seeking local services (plumbing, cleaning, repairs, etc.) |
| **Worker** | Service providers who list skills, rates, and availability |
| **Admin** | Platform operators who monitor users, jobs, and feedback |

---

## Features

### Authentication & Onboarding

- Email/password registration and login via **Firebase Auth**
- Role selection at registration: **Customer** or **Worker** (admin accounts are not self-service)
- Automatic session restore on app launch if a Firebase user is already signed in
- Role-based routing after login (admin dashboard, customer/worker home, or profile completion)
- Duplicate name validation per role collection before account creation
- Mandatory profile completion gate — users cannot access the main app until their role-specific profile exists in Firestore

### Customer Features

- **Dashboard** with live counts of pending, accepted, and completed job requests
- **Browse Workers** — searchable, filterable worker directory
  - Text search by name or service
  - Bottom-sheet filters: governorate, service keyword, minimum rating (3.0 / 4.0 / 4.5+), maximum hourly rate
  - Active filter badge and summary display
- **Request Service** — send a job request to a worker (with anti-spam: blocks duplicate active requests to the same worker)
- **My Requests** — tabbed view (Active / Completed / All) with real-time updates
  - Cancel pending requests
  - View worker phone number once a request is accepted
  - Rate workers (1–5 stars) after job completion; updates worker average rating
- **Profile management** — name, phone, governorate (Jordan), email (read-only from auth)
- **Notifications** — in-app notification inbox with unread highlighting
- **Feedback** — submit categorized feedback or complaints with optional target selection from completed job history
- **My Feedback** — view submitted feedback status (open/resolved) and admin replies

### Worker Features

- **Dashboard** with live job counts and total earnings summary
- **My Jobs** — tabbed view (Active / Completed / All) with real-time updates
  - Accept or reject pending job offers (with confirmation on reject)
  - Mark accepted jobs as completed with hours/minutes worked input
  - Automatic customer notification on status changes
- **Earnings** — detailed breakdown of completed jobs and total earnings (`hourlyRate × hoursWorked`)
- **Profile management** — name, phone, service type, description, hourly rate, governorate, live rating display
- Shared features: notifications, feedback submission, my feedback history

### Admin Features

- **Admin Dashboard** with live counts of workers, customers, and jobs
- **User Management** — browse all workers or customers
  - Send warning notifications to users
  - Remove users and cascade-delete their associated jobs
- **Job Oversight** — view all jobs with status filter chips and name search
- **Feedback Management** — filter by open/resolved, reply to users, mark resolved, bulk-clear resolved entries

### Cross-Cutting

- **Navigation drawer** with role-aware menu visibility
- **Live unread notification badge** in the drawer menu
- **Real-time Firestore listeners** on dashboards, job lists, notifications, and admin stats
- **In-app notification system** stored in Firestore (not Firebase Cloud Messaging push notifications)

---

## Screens

| Screen | Activity | Role(s) | Purpose |
|--------|----------|---------|---------|
| Login | `LoginActivity` | All | App entry point; email/password sign-in |
| Register | `RegisterActivity` | Customer, Worker | Account creation with role selection |
| Home / Dashboard | `MainActivity` | Customer, Worker | Role-specific stats and quick actions |
| Customer Profile | `ProfileActivity` | Customer | Complete/edit customer profile |
| Worker Profile | `WorkerProfileActivity` | Worker | Complete/edit worker service profile |
| Browse Workers | `WorkersActivity` | Customer | Search, filter, and request workers |
| My Requests | `MyRequestsActivity` | Customer | Manage outgoing service requests |
| My Jobs | `MyJobsActivity` | Worker | Manage incoming job offers |
| Earnings | `WorkerEarningsActivity` | Worker | View completed job earnings |
| Notifications | `NotificationsActivity` | Customer, Worker | In-app notification inbox |
| Send Feedback | `FeedbackActivity` | Customer, Worker | Submit feedback or complaints |
| My Feedback | `MyFeedbackActivity` | Customer, Worker | Track feedback status and admin replies |
| Admin Dashboard | `AdminActivity` | Admin | Platform statistics and navigation hub |
| Admin Users | `AdminUsersActivity` | Admin | Worker/customer list with warn/remove actions |
| Admin Jobs | `AdminJobsActivity` | Admin | All jobs with filters and search |
| Admin Feedback | `AdminFeedbackActivity` | Admin | Feedback triage and replies |

All customer/worker screens (except login/register) extend `DrawerActivity`, which provides the shared toolbar, navigation drawer, profile enforcement, and notification badge.

---

## Architecture

The project follows a **traditional Activity-centric architecture** with inheritance-based code sharing. It does **not** implement MVVM, MVP, Clean Architecture, or a formal repository pattern.

```
┌─────────────────────────────────────────────────────────┐
│                    Presentation Layer                    │
│  Activities (UI + business logic + Firestore calls)   │
│  RecyclerView Adapters (list rendering + actions)     │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                   Session / State                        │
│  UserSession (static in-memory role)                    │
│  FirebaseAuth (persistent auth session)                  │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                   Data Layer (Cloud)                     │
│  Firebase Authentication                                 │
│  Cloud Firestore (sole data store)                       │
└─────────────────────────────────────────────────────────┘
```

### Design patterns & conventions

| Pattern | Usage |
|---------|-------|
| **Base Activity** | `DrawerActivity` centralizes drawer navigation, profile enforcement, and notification badge |
| **Adapter pattern** | `RecyclerView.Adapter` implementations for all lists |
| **Callback interface** | `WorkerAdapter.OnRequestServiceClickListener` for worker request actions |
| **POJO models** | `Job`, `Worker`, `AppNotification` map to Firestore documents |
| **Real-time observers** | `addSnapshotListener` for live UI updates |
| **Role-based UI** | Menu items and dashboard buttons toggled by `UserSession.role` |

### Firestore data model

| Collection | Key Fields | Purpose |
|------------|------------|---------|
| `users` | `name`, `email`, `role` | Core user identity and role |
| `customers` | `name`, `phone`, `governorate`, `email`, `userId` | Customer profile |
| `workers` | `name`, `phone`, `service`, `description`, `hourlyRate`, `governorate`, `userId`, `rating`, `ratingCount`, `totalRatings` | Worker profile and reputation |
| `jobs` | `customerId`, `customerName`, `workerId`, `workerName`, `service`, `hourlyRate`, `status`, `timestamp`, `hoursWorked`, `rating` | Service requests and lifecycle |
| `notifications` | `userId`, `message`, `read`, `timestamp` | In-app notifications |
| `feedback` | `userId`, `userName`, `userRole`, `category`, `message`, `status`, `timestamp`, `targetId?`, `targetName?`, `adminReply?` | User feedback and complaints |

**Job status lifecycle:** `pending` → `accepted` → `completed` (or `rejected` / cancelled / deleted)

---

## Technologies

Only technologies **verified in the project** are listed below.

| Category | Technology |
|----------|------------|
| Language | Java 11 |
| Platform | Android SDK (compile SDK 36) |
| UI | XML layouts, Material Design 3, Material Components |
| Architecture components | AndroidX AppCompat, Activity, ConstraintLayout |
| Lists | RecyclerView, CardView |
| Navigation | Custom `DrawerLayout` + `NavigationView` (not Navigation Component graph) |
| Backend | Firebase Authentication, Cloud Firestore, Firebase Analytics |
| Image loading | Glide *(declared in Gradle, not referenced in Java source)* |
| Build system | Gradle 8.11.1 (Kotlin DSL), Android Gradle Plugin 8.9.2 |
| Testing | JUnit 4, AndroidX Test, Espresso *(placeholder tests only)* |

**Not present in the codebase:** Retrofit, Volley, Room, SQLite, SharedPreferences, Gson, Picasso, Navigation Component fragments, Kotlin, REST APIs, Firebase Cloud Messaging, Firebase Storage.

---

## Project Structure

```
khidmaTest/
├── app/
│   ├── build.gradle.kts          # Module build config & dependencies
│   ├── google-services.json      # Firebase project configuration
│   ├── proguard-rules.pro        # ProGuard rules (minification disabled)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/khidmatest/
│       │   │   ├── LoginActivity.java          # Auth entry point
│       │   │   ├── RegisterActivity.java       # User registration
│       │   │   ├── DrawerActivity.java         # Base activity (drawer + nav)
│       │   │   ├── MainActivity.java           # Role-based dashboard
│       │   │   ├── ProfileActivity.java        # Customer profile
│       │   │   ├── WorkerProfileActivity.java  # Worker profile
│       │   │   ├── WorkersActivity.java        # Worker directory (customer)
│       │   │   ├── MyRequestsActivity.java     # Customer job requests
│       │   │   ├── MyJobsActivity.java         # Worker job management
│       │   │   ├── WorkerEarningsActivity.java # Worker earnings
│       │   │   ├── NotificationsActivity.java  # Notification inbox
│       │   │   ├── FeedbackActivity.java       # Submit feedback
│       │   │   ├── MyFeedbackActivity.java     # View own feedback
│       │   │   ├── AdminActivity.java          # Admin dashboard
│       │   │   ├── AdminUsersActivity.java     # Admin user management
│       │   │   ├── AdminJobsActivity.java      # Admin job oversight
│       │   │   ├── AdminFeedbackActivity.java  # Admin feedback triage
│       │   │   ├── UserSession.java            # In-memory session state
│       │   │   ├── Job.java                    # Job model
│       │   │   ├── Worker.java                 # Worker model
│       │   │   ├── AppNotification.java        # Notification model
│       │   │   ├── JobAdapter.java             # Worker job list adapter
│       │   │   ├── CustomerJobAdapter.java     # Customer request adapter
│       │   │   ├── WorkerAdapter.java          # Worker directory adapter
│       │   │   ├── NotificationAdapter.java    # Notification list adapter
│       │   │   └── WorkerEarningsAdapter.java  # Earnings list adapter
│       │   └── res/
│       │       ├── layout/                     # Activity & item XML layouts
│       │       ├── menu/drawer_menu.xml        # Navigation drawer items
│       │       ├── navigation/nav_graph.xml    # Unused template (no fragments)
│       │       ├── values/                     # strings, colors, themes, dimens
│       │       ├── drawable/                   # Shape & icon resources
│       │       └── xml/                        # Backup & data extraction rules
│       ├── test/                               # Unit tests (placeholder)
│       └── androidTest/                        # Instrumented tests (placeholder)
├── build.gradle.kts                            # Root build file
├── settings.gradle.kts                         # Project settings
├── gradle/
│   ├── libs.versions.toml                      # Version catalog
│   └── wrapper/gradle-wrapper.properties       # Gradle wrapper
└── gradle.properties                           # Gradle JVM settings
```

All application code lives in a **single flat package** (`com.example.khidmatest`) with no sub-package separation by layer.

---

## Requirements

| Requirement | Value | Source |
|-------------|-------|--------|
| Android Studio | Hedgehog (2023.1.1) or newer recommended *(not explicitly pinned in repo)* | — |
| Minimum SDK | 24 (Android 7.0 Nougat) | `app/build.gradle.kts` |
| Target SDK | 35 (Android 15) | `app/build.gradle.kts` |
| Compile SDK | 36 | `app/build.gradle.kts` |
| Java version | 11 | `app/build.gradle.kts` |
| Gradle | 8.11.1 | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin | 8.9.2 | `gradle/libs.versions.toml` |

---

## Installation

### Prerequisites

1. [Android Studio](https://developer.android.com/studio) with Android SDK 36 installed
2. JDK 11 or higher
3. A Firebase project with **Authentication** (Email/Password) and **Cloud Firestore** enabled

### Steps

```bash
# 1. Clone the repository
git clone <repository-url>
cd khidmaTest

# 2. Open in Android Studio
# File → Open → select the project root directory

# 3. Configure Firebase (see Configuration section below)

# 4. Sync Gradle
# Android Studio will prompt automatically, or: File → Sync Project with Gradle Files

# 5. Run on emulator or device
# Select a run configuration and press Run (Shift+F10)
```

Or from the command line:

```bash
# Windows
gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Configuration

### Firebase Setup

The project includes a `google-services.json` for Firebase project **`khidmatest-7f272`**. To use your own Firebase backend:

1. Create a project at [Firebase Console](https://console.firebase.google.com)
2. Register an Android app with package name `com.example.khidmatest`
3. Enable **Email/Password** sign-in under Authentication → Sign-in method
4. Create a **Cloud Firestore** database
5. Download `google-services.json` and replace `app/google-services.json`
6. Configure Firestore Security Rules appropriate for your environment (no rules file is included in this repository)

### Firestore Indexes

Some queries may require composite indexes in production. Known queries that use `orderBy`:

- `feedback` collection: `whereEqualTo("userId")` + `orderBy("timestamp")` — used in `MyFeedbackActivity`
- `feedback` collection: `orderBy("timestamp")` — used in `AdminFeedbackActivity`

Firebase will typically prompt you to create these indexes via a console link when the query first fails.

### Admin Account Setup

Admin accounts **cannot** be created through the in-app registration flow (only Customer and Worker roles are offered). To create an admin:

1. Register a user via Firebase Authentication (or the app as customer/worker)
2. Manually set `role: "admin"` on the corresponding document in the Firestore `users` collection

### Build Variants

| Variant | Description |
|---------|-------------|
| `debug` | Default development build; ProGuard disabled |
| `release` | Release build; `isMinifyEnabled = false` (ProGuard configured but inactive) |

No product flavors are defined.

---

## Permissions

The `AndroidManifest.xml` declares **no Android runtime or install-time permissions** (`<uses-permission>` tags are absent).

| Permission | Status | Notes |
|------------|--------|-------|
| Internet | Implicit | Required for Firebase; granted automatically, not explicitly declared |
| Network State | Not declared | Not used |
| Location | Not declared | Governorate is user-selected, not GPS-derived |
| Camera / Storage | Not declared | No media upload features |
| Notifications (POST_NOTIFICATIONS) | Not declared | Uses in-app Firestore notifications, not system push |

---

## Dependencies

| Library | Version | Purpose |
|---------|---------|---------|
| `androidx.appcompat:appcompat` | 1.7.1 | Backward-compatible Activity and UI primitives |
| `com.google.android.material:material` | 1.13.0 | Material Design 3 components (TextInputLayout, Chips, BottomSheet, Tabs) |
| `androidx.activity:activity` | 1.12.1 | Modern Activity APIs |
| `androidx.constraintlayout:constraintlayout` | 2.2.1 | Constraint-based layouts |
| `androidx.navigation:navigation-fragment` | 2.9.6 | Navigation Component *(declared, graph unused)* |
| `androidx.navigation:navigation-ui` | 2.9.6 | Navigation UI *(declared, graph unused)* |
| `com.google.firebase:firebase-bom` | 34.6.0 | Firebase Bill of Materials |
| `com.google.firebase:firebase-analytics` | (BOM) | Usage analytics |
| `com.google.firebase:firebase-auth` | 24.0.1 | Email/password authentication |
| `com.google.firebase:firebase-firestore` | 26.0.2 | Cloud database |
| `com.github.bumptech.glide:glide` | 4.16.0 | Image loading *(not used in source)* |
| `junit:junit` | 4.13.2 | Unit testing |
| `androidx.test.ext:junit` | 1.3.0 | Android instrumented test extensions |
| `androidx.test.espresso:espresso-core` | 3.7.0 | UI testing framework |

---

## Application Flow

```mermaid
flowchart TD
    A[LoginActivity] -->|New user| B[RegisterActivity]
    A -->|Existing session| C{Load role from Firestore}
    B -->|Customer| D[ProfileActivity]
    B -->|Worker| E[WorkerProfileActivity]
    D -->|Profile saved| F[MainActivity]
    E -->|Profile saved| F
    C -->|admin| G[AdminActivity]
    C -->|customer, no profile| D
    C -->|customer, has profile| F
    C -->|worker, no profile| E
    C -->|worker, has profile| F

    F -->|Customer| H[WorkersActivity]
    F -->|Customer| I[MyRequestsActivity]
    F -->|Worker| J[MyJobsActivity]
    F -->|Worker| K[WorkerEarningsActivity]
    F --> L[NotificationsActivity]
    F --> M[FeedbackActivity]

    H -->|Request Service| N[Job created in Firestore]
    J -->|Accept/Reject/Complete| N
    I -->|Cancel/Rate| N

    G --> O[AdminUsersActivity]
    G --> P[AdminJobsActivity]
    G --> Q[AdminFeedbackActivity]
```

### Typical customer journey

1. Register as Customer → complete profile (name, phone, governorate)
2. Browse workers → apply filters → send service request
3. Track request in **My Requests** (pending → accepted → completed)
4. View worker phone number after acceptance
5. Rate worker after completion
6. Submit feedback if needed

### Typical worker journey

1. Register as Worker → complete profile (service, rate, description, governorate)
2. Receive pending jobs in **My Jobs**
3. Accept or reject offers
4. Mark accepted jobs complete with hours/minutes worked
5. Review earnings in **Earnings** screen
6. Build rating from customer reviews

---

## Code Highlights

### `DrawerActivity` — shared shell

Centralizes navigation drawer setup, role-based menu visibility, live unread notification badge, profile completion enforcement, and logout. All customer/worker screens inherit this instead of duplicating boilerplate.

### Real-time dashboards

`MainActivity`, `MyRequestsActivity`, `MyJobsActivity`, and `WorkerEarningsActivity` use Firestore `addSnapshotListener` so job counts, lists, and earnings update without manual refresh.

### Anti-spam job requests

`WorkersActivity` checks for existing `pending` or `accepted` jobs between the same customer–worker pair before allowing a new request.

### Running average rating system

`CustomerJobAdapter` correctly maintains `totalRatings`, `ratingCount`, and computed `rating` average on the worker document when a customer submits a post-job rating.

### In-memory notification sorting

`NotificationsActivity` deliberately avoids Firestore `orderBy` on the notifications query and sorts by timestamp in memory to sidestep composite index requirements.

### Admin cascade delete

`AdminUsersActivity` removes a user document and deletes all associated jobs in the `jobs` collection when an admin removes a worker or customer.

---

## Future Improvements

Based on gaps and patterns observed in the current codebase:

| Area | Suggestion |
|------|------------|
| **Architecture** | Introduce MVVM with ViewModel + LiveData/Flow; extract Firestore access into Repository classes |
| **Session management** | Replace static `UserSession.role` with encrypted `SharedPreferences` or Firestore-backed session restore |
| **Security** | Add Firestore Security Rules; enforce role-based access server-side |
| **Push notifications** | Integrate Firebase Cloud Messaging for background alerts |
| **Payment** | The "Payment Issue" feedback category exists, but no payment processing is implemented |
| **Testing** | Replace placeholder tests with unit tests for adapters and integration tests for job lifecycle |
| **Code cleanup** | Remove unused `nav_graph.xml`, Navigation Component dependencies, and Glide if not needed |
| **View Binding** | Adopt generated View Binding classes (already enabled in Gradle but unused) |
| **Offline support** | Enable Firestore offline persistence for unreliable network conditions |
| **Admin auth** | Add secure admin provisioning instead of manual Firestore role editing |
| **Pagination** | Add pagination for worker lists and admin views as data grows |
| **ProGuard** | Enable minification for release builds |

---

## License

This project is released under the **MIT License**.

```
MIT License

Copyright (c) 2026 [Author Name]

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

## Author

| Field | Value |
|-------|-------|
| **Name** | [Your Name] |
| **Email** | [your.email@example.com] |
| **GitHub** | [@your-username](https://github.com/your-username) |
| **LinkedIn** | [Your LinkedIn Profile](https://linkedin.com/in/your-profile) |

---

## Contributing

Contributions are welcome. Please follow these guidelines:

1. **Fork** the repository and create a feature branch from `main`
   ```bash
   git checkout -b feature/your-feature-name
   ```

2. **Follow existing conventions**
   - Java 11, single-package structure
   - Extend `DrawerActivity` for new customer/worker screens
   - Use Firestore listeners for data that should update in real time
   - Match existing naming: `*Activity`, `*Adapter`, POJO models

3. **Write meaningful commits**
   ```
   feat: add worker availability toggle
   fix: prevent duplicate job requests on rapid tap
   ```

4. **Test your changes** on an emulator or physical device with a Firebase test project

5. **Open a Pull Request** with:
   - A clear description of the change
   - Screenshots for UI changes
   - Steps to verify the behavior

6. **Do not commit** secrets, production `google-services.json` keys, or `local.properties`

---

## Acknowledgments

- [Android Jetpack](https://developer.android.com/jetpack) — AppCompat, RecyclerView, Material Components
- [Google Firebase](https://firebase.google.com) — Authentication, Cloud Firestore, Analytics
- [Material Design 3](https://m3.material.io) — UI component guidelines
- [Gradle](https://gradle.org) — Build automation
