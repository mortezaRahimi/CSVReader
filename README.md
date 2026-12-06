# CSV Reader

**Architecture.** The app follows MVVM with three clean layers, and dependencies point inwards. The `data` layer downloads the file with OkHttp, falls back to a copy bundled with the app when there's no connection, and parses it with a hand-written CSV parser: a single-pass state machine that streams from the network and runs in O(N) time. The `domain` layer holds the business rules. `LoadCsvTableUseCase` combines the download with `CsvTypeConverter`, which decides per column whether the values are integers, dates, image URLs or text. The `ui` layer turns the typed table into ready-to-show cards. Each layer owns its models (`CsvDocument` → `CsvTable` → `CsvListUiState`), and data is converted only where one layer hands over to the next, so a change in one layer doesn't ripple into the others. Failures travel as a typed `LoadResult` instead of exceptions, so the compiler makes sure network, server and malformed-file errors are each handled. Hilt wires everything together.

**Technologies.** The UI is built with Jetpack Compose and Material 3. A `LazyColumn` composes only the visible cards, and Coil loads the avatars through the app's shared OkHttp client. The screen state is a sealed `CsvListUiState` (Loading, Empty, Error or Content), exposed from the ViewModel as a `StateFlow` and collected with `collectAsStateWithLifecycle`, so nothing redraws while the app is in the background. Kotlin Coroutines handle all the background work:
- The download uses OkHttp's `enqueue` inside `suspendCancellableCoroutine`. Leaving the screen cancels the HTTP call itself, not just the coroutine.
- Type conversion and UI mapping run on an injected `Dispatchers.Default`, and conversion checks for cancellation between columns.
- Loading starts in the ViewModel, so rotation and backgrounding never download the file again.
- A language change only re-formats the table that's already loaded.

**Testing.** The project is tested at three levels:
- **Unit tests** use JUnit, Truth, coroutines-test, Turbine and MockWebServer. They cover every state of the parser, delimiter detection, every type rule, the repository's HTTP and cancellation behaviour, the use case, the mapper and the ViewModel. There's also a 100,000-row speed test.
- **Compose UI tests** check each screen state on its own.
- **End-to-end tests** run the real app with Hilt against a local HTTPS MockWebServer, so they never depend on the internet. Espresso idling resources tell the tests when the app is busy, so there are no sleeps, and UI Automator drives the system: launching from the home screen, rotating, and going to the background and back. They also check that the file is downloaded only once.

Code style is enforced with Spotless and ktlint, and Android Lint treats warnings as errors.

**Generic features and limitations.** The app makes no assumptions about the file, because it has to work with CSV files it has never seen:
- **Parsing:** it detects the delimiter (comma, semicolon or tab), and handles quoted fields, escaped quotes, line breaks inside quotes, every common line ending and a byte-order mark.
- **Types:** each column gets its type only if every non-blank value fits it. Values with leading zeros, such as IDs and postal codes, stay text, and only unambiguous ISO-8601 dates are recognized, so `01/02/1978` is never misread.
- **Display:** column names from the header become the labels on each card, the first image column becomes the avatar, and numbers and dates are formatted in the user's locale.
- **Errors:** a row that doesn't fit the header, or that has text after a closing quote, is skipped, and a notice above the list names the lines that were skipped. The file is reported as broken, with the line where the problem starts, only when nothing can be shown: the header is broken, a quote is never closed, or no row fits the header.

The limits are deliberate:
- The whole file is kept in memory, which is fine for hundreds of thousands of rows but not for files of hundreds of megabytes; that would need a database with paging.
- Other date formats and bare years, such as `1978`, aren't treated as dates.
- The first row is always taken as the header.
- Offline, the app shows a copy of the file bundled with the app (`res/raw/issues.csv`), not the last downloaded version, and doesn't say that the data comes from that copy.
- Process death can't be tested from inside an instrumented test, because killing the app's process would also kill the test.
