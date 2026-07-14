# Campus Lost & Found — Core Build

A working Android app (Kotlin, MVVM, Firebase) for reporting and recovering lost/found
items on campus. This is a **real, functional core slice**, not a mockup: authentication,
posting items with photos, browsing/searching, a deterministic similarity-matching
suggestion engine, and real-time 1-to-1 chat are all wired end-to-end to Firebase.

## What's actually implemented

- **Auth**: Email/password register & login, forgot-password email, auto-login,
  logout. Firebase Auth + a `users/{uid}` Firestore profile document.
- **Post Item**: Lost/Found toggle, up to 5 photos (uploaded to Firebase Storage),
  category/color/building/contact fields, writes to Firestore `items` collection.
- **Home feed**: Recent items, pull-to-refresh, tap to view detail.
- **Search**: Debounced keyword search + Lost/Found/All filter chips, client-side
  ranked against the same keyword index used for matching.
- **Item Detail**: Full item view, image gallery, owner-only Mark Resolved / Delete,
  "Possible Matches" section powered by the similarity algorithm below, and a
  Contact button that opens (or resumes) a real-time chat with the poster.
- **Similarity matching ("AI Image Matching" requirement)**: No external AI API.
  `Item.similarityTo()` scores category match, color match, building match, and
  Jaccard similarity of keyword tokens extracted from title/description. This is
  fully deterministic and explainable — see `data/model/Item.kt`.
- **Chat**: Real-time Firestore-backed 1:1 threads scoped to a specific item,
  live message listener, unread counters, seen-status on open.
- **Profile**: View your info, see your own posts, logout.
- **Offline**: Firestore persistence is enabled, so previously loaded data is
  available offline and writes sync automatically when back online.

## What's intentionally NOT in this build

FCM push notifications, Google Sign-In, QR-code claim flow, OTP verification,
admin dashboard, reward/leaderboard system, Room local database, analytics charts,
and the full UML/diagram documentation set from the original spec are **not**
included here — that is 4-8 weeks of additional work well beyond a single deliverable.
This README will be updated as those are added in follow-up milestones.

## Project structure

```
app/src/main/java/com/campus/lostfound/
├── LostFoundApp.kt                 # Application class, enables Firestore offline persistence
├── data/
│   ├── model/                      # User, Item, ChatThread, ChatMessage
│   ├── repository/                 # AuthRepository, ItemRepository, ChatRepository
│   └── firebase/                   # Collection/path constants
├── ui/
│   ├── auth/                       # AuthActivity, LoginFragment, RegisterFragment
│   ├── home/                       # MainActivity (bottom nav), HomeFragment, SearchFragment
│   ├── post/                       # PostItemActivity
│   ├── detail/                     # ItemDetailActivity
│   ├── chat/                       # ChatListActivity, ChatActivity
│   └── profile/                    # ProfileFragment
├── adapter/                        # RecyclerView adapters
└── util/                           # UiState, Event helpers
```

## Firebase setup (required before this builds/runs)

This project has **no `google-services.json`** included, since that file is
project-specific and must come from your own Firebase project. Without it,
the build will fail at the `google-services` Gradle plugin step.

1. Go to [Firebase Console](https://console.firebase.google.com) → Create project.
2. Add an Android app with package name **`com.campus.lostfound`**.
3. Download `google-services.json` and place it at `app/google-services.json`.
4. In the Firebase Console, enable:
   - **Authentication** → Sign-in method → Email/Password → Enable.
   - **Firestore Database** → Create database (start in production mode).
   - **Storage** → Get started (default bucket is fine).
5. Deploy the security rules in this repo (or paste them manually in the console):
   - `firebase/firestore.rules` → Firestore → Rules tab.
   - `firebase/storage.rules` → Storage → Rules tab.
6. Create the composite indexes listed in `firebase/firestore.indexes.json`.
   Easiest approach: run the app, trigger each query (search, my-posts, matches,
   chat list) — Firestore will throw an error in Logcat with a direct link that
   creates the exact index needed. Click each link once.
   - If you have the Firebase CLI installed, you can instead run:
     `firebase deploy --only firestore:indexes` from a folder containing
     `firebase.json` referencing this indexes file.

## Building

1. Open the project root in Android Studio (Hedgehog/2023.1+ recommended).
2. Let Gradle sync (it will pull dependencies from Google/Maven Central — no
   special repos needed).
3. Ensure `app/google-services.json` is present (see above) — the build will
   fail without it.
4. Run on an emulator or device with **API 24+**.

## Known limitations / things to verify yourself

- **I could not compile this project in the environment I generated it in** —
  there's no Android SDK/Gradle/emulator available here. I've been careful with
  imports, XML namespaces, and ViewBinding references, but you should do a full
  Gradle sync and build yourself and treat the first build as a debugging pass,
  not an assumption of success.
- **Launcher icon** uses vector drawables via adaptive-icon XML (`mipmap-anydpi-v26`),
  which covers API 26+. On API 24-25 devices Android will fall back to a default
  icon since no raster PNG mipmaps were generated (I have no image tooling here).
  Regenerate real launcher icons via Android Studio's Image Asset Studio
  (right-click `res` → New → Image Asset) if you need pre-26 support.
- **Client-side search**: Firestore has no native full-text search, so
  `ItemRepository.searchItems()` fetches a bounded recent window (200 docs) and
  filters/ranks in memory. Fine for a campus-scale dataset; would need
  Algolia/Typesense/Elasticsearch to scale further.
- No image compression before upload — large photos will use more Storage
  bandwidth and take longer to upload. Worth adding if you extend this.

## Next milestones (not yet built)

1. QR-code generation (ZXing) + scan-to-claim + OTP verification flow.
2. FCM push notifications (new match, message received, claim status).
3. Admin dashboard (manage users, approve/reject posts, view reports).
4. Reward points / leaderboard.
5. Room local cache for true offline-first reading (beyond Firestore's built-in cache).
6. UML diagrams (ER, class, sequence, use-case) and architecture documentation.

Happy to build any of these next — just say which one.
