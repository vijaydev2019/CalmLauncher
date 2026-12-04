# Architecture notes

**Layers (single Gradle module, package-separated):** `domain` (pure Kotlin: models, repository interfaces, categorizer, search index, home rules) → `data` (LauncherApps, Room, DataStore, backup) → `feature/*` (Compose + ViewModels) with `core/*` shared UI and helpers. Hilt wires it together.

## Decisions
- **One module.** Multi-module adds build time and boilerplate with no payoff yet. Packages mirror the suggested layout so splitting later is mechanical.
- **No Navigation Compose / Coil / icons library.** Four overlay screens fit a tiny state machine; icons come from `LauncherApps` into a byte-bounded LruCache. Fewer dependencies, smaller APK.
- **Use cases only where there is logic** (`ObserveCatalogUseCase`, `AppActions`, `HomeSectionsBuilder`, `SearchIndex`, `AppCategorizer`).
- **No polling.** App list is driven by `LauncherApps.Callback` (registered only while collected); clock uses `ACTION_TIME_TICK` only while visible; flows use `WhileSubscribed(5s)`.
- **Package visibility:** `<queries>` for launcher activities + four intents; no `QUERY_ALL_PACKAGES`.
- **Privacy:** no `INTERNET` permission, no analytics, `allowBackup=false`; web search hands off to the browser; backup excludes launch/search history.
- **Gestures** observe pointer events on the Initial pass without consuming, and only fire if the list had nothing left to scroll in that direction.
- **Notification shade** uses `StatusBarManager.expandNotificationsPanel` via reflection (normal `EXPAND_STATUS_BAR` permission). No public API exists; it can fail on some OEMs and then does nothing. An optional accessibility-service fallback is a possible later addition.
- **Shortcuts** in the long-press menu only appear once Calm is the default home app (Android restriction).

## Phase 2-5 decisions
- **Notifications:** `NotificationListenerService` (bound by Android only after the user grants access) writes into an in-memory `NotificationStore`. Ongoing notifications and group summaries are skipped; private content is hidden while the device is locked; nothing is persisted. Reply uses `RemoteInput.addResultsToIntent`.
- **Categories:** built-in categories are seeded rows (editable, "removed" via a flag so they can be restored); custom ones are plain rows. App->category links are a separate table; no rows = automatic, a single "" row = deliberately none. The DB moved to schema v2 (`fallbackToDestructiveMigrationFrom(1)`; v1 was never shipped).
- **Drag & drop:** one reusable `ReorderableList` (drag handle, swap on overlap). Used for pinned apps, categories and widgets.
- **Widgets:** `AppWidgetHost` with a fixed host id; placements in Room; bind/configure via system intents; listening only between `onStart` and `onStop`.
- **Icon packs:** ADW/Nova `appfilter.xml`; adaptive icons can be re-masked (circle / rounded / square) by drawing the layers manually.
- **Contacts:** queried on demand through `ContactsContract` filter URI; runtime permission requested only when the user enables it.
- **System-gesture conflicts:** horizontal swipes starting within 32dp of an edge are ignored.
- **Weather skipped:** it needs INTERNET and location, contradicting "no unnecessary internet permissions".

## Known gaps
- Nothing has been compiled or run in the authoring environment; expect to fix small build errors.
- Backup does not include widgets (ids are device-specific).
- Contacts search uses the provider's own matching (prefix/word), not the fuzzy index.
- Shortcuts in the long-press menu need Calm to be the default home app.
- Notification shade gesture uses reflection and may not work on every OEM.
