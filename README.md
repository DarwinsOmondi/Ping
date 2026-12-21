# Ping ⚡

A modern Android social app built with **Kotlin**, **Jetpack Compose**, and **Material 3** where users share what they are currently doing with their circle in real time.

## Features

- **Authentication**: Sign in, Sign up with validation, or jump straight into offline **Demo Mode**.
- **Live Status Feed**:
  - Quick composer card with one-tap mood shortcuts.
  - Online friends strip showing active presence dots and live activity emoji badges.
  - Filter by **All**, **Friends**, or clickable `#tags`.
  - Pull-to-refresh and day-grouped sections (**Today**, **Yesterday**, **Earlier**).
  - Rich status cards supporting photos, accent mood cards, sharing, deleting own Pings, and live emoji reactions (`🔥`, `❤️`, `😂`, `👏`, `✨`).
- **New Ping Composer**:
  - Character-counted multiline editor (200 chars), quick starter templates, 12 mood presets, card accent color palette, `#tag` chips, and photo attachment via Android Photo Picker.
- **Friends Circle**:
  - Search friends & activities, online status indicators, discover & add suggested people, add by `@username`, and remove friends.
- **Alerts (Notifications)**:
  - Filter between **All** and **Unread**, unread count badge on the bottom nav bar, distinct icons per event type (`STATUS_POSTED`, `FRIEND_ONLINE`, `FRIEND_TAGGED`, `REACTION`, `CUSTOM`), mark read / mark all read, and dismiss.
- **Profile**:
  - Branded gradient header, live stats (**Pings**, **Friends**, **Reactions**), **Active now / Away** presence switch, Edit Profile dialog with avatar picker, and personal Ping history.
- **Settings**:
  - Shows active backend mode (**Demo Mode** vs **Connected to Supabase**).
  - Theme selector (**System**, **Light**, **Dark**) + optional **Dynamic Colors** (Android 12+).
  - Notification toggles, **Reset Demo Data**, and **Sign Out** confirmation.

## Architecture

```
app/src/main/java/com/example/ping/
├── PingApplication.kt          # Initializes AppContainer
├── MainActivity.kt             # Edge-to-edge host rendering PingApp
├── di/AppContainer.kt          # Manual DI selecting Supabase or Local repo
├── domain/
│   ├── model/                  # Friend, Status, Notification, UserProfile, AppSettings, Moods
│   ├── repository/             # PingRepository interface
│   └── util/                   # TimeFormatter (API 24+ safe), Validators
├── data/
│   ├── local/                  # DataStore persistence, SeedData, LocalPingRepository
│   └── remote/                 # SupabaseConfig, SupabaseClientProvider, DTOs, SupabasePingRepository
├── presentation/
│   ├── PingApp.kt              # Theme, Auth gating, and NavHost graph
│   ├── components/             # UserAvatar, EmptyState
│   ├── navigation/             # PingRoutes, BottomNavBar
│   ├── auth/                   # AuthScreen, AuthViewModel
│   ├── feed/                   # MainFeedScreen, FeedViewModel, StatusCard
│   ├── update/                 # PostScreen, UpdatePostViewModel
│   ├── friends/                # FriendsScreen, FriendsViewModel
│   ├── notifications/          # NotificationsScreen, NotificationsViewModel
│   ├── profile/                # ProfileScreen, ProfileViewModel, PostCard
│   └── settings/               # SettingsScreen, SettingsViewModel
└── ui/theme/                   # Ping brand colors, Typography, Shapes, Theme
```

## Running Locally

### Option 1: Demo Mode (zero setup)
Clone and run the project directly in Android Studio or via Gradle. When no Supabase credentials are present, Ping runs cleanly on `LocalPingRepository` backed by DataStore persistence with pre-seeded demo data:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

### Option 2: Connect Your Supabase Project
1. Create a Supabase project and run [`supabase/schema.sql`](supabase/schema.sql) in the SQL Editor.
2. Add your project URL and anon key to `local.properties` (see [`local.properties.example`](local.properties.example)):
   ```properties
   SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
   SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_KEY
   ```
3. Rebuild the app. Ping will automatically switch to `SupabasePingRepository` with live Auth, Postgrest, Storage uploads (`status-images` bucket), and Realtime feed updates — while still letting users preview Demo Mode offline from the sign-in screen.

## Requirements

- Android Studio (Koala or newer recommended)
- JDK 11+ (tested with JDK 21)
- Android SDK 36 (`minSdk = 24`, `targetSdk = 36`)
