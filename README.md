# Ticket Marketplace

A small native Android client for the ticket marketplace GraphQL backend —
browse events, search, add tickets to a cart, check out, and see purchased
tickets in a wallet.

## Getting started

See [SETUP.md](SETUP.md) — you'll need the backend running locally and its
schema downloaded before this builds.

## Stack

- **Kotlin + Jetpack Compose**, Material 3
- **MVVM**: `ViewModel` + `StateFlow` per screen, no shared mutable state
  outside the repository layer
- **Hilt** for DI
- **Apollo Kotlin** for GraphQL (codegen against the backend's schema, so a
  wrong field name is a compile error, not a runtime surprise)
- **JUnit 4 + MockK + kotlinx-coroutines-test** for unit tests, **JaCoCo**
  for coverage

## Why these choices

**Apollo over Retrofit** — the backend is GraphQL, and Apollo's codegen
turns every `.graphql` file into typed Kotlin classes checked against the
real schema at build time. Retrofit would mean hand-writing request/response
DTOs and losing that compile-time guarantee.

**Cart lives client-side, not server-synced** — the schema only exposes
`addTicketToCart`, no remove/decrement mutation, and no query to read the
current cart independently of a mutation response. Treating the server's
returned cart as the source of truth would mean a locally removed item
reappears the next time anything is added (it doesn't know about the
removal, and its "current cart" spans every session on the account, not
just this one). So `CartRepository` builds the cart entirely from local
add/remove actions and only uses `addTicketToCart` to confirm with the
backend. Documented in `CartRepository`, exercised in `CartRepositoryTest`.

**Search is debounced with `flatMapLatest`, not fetched per keystroke** —
typing fires requests through a `debounce(300)` + `flatMapLatest` pipeline
instead of one `viewModelScope.launch` per character. Without the
cancellation `flatMapLatest` gives you, a slow response to an early
keystroke can resolve after a faster response to a later one and silently
overwrite it with stale results — that exact race is covered by a
regression test in `EventListViewModelTest`.

**No token persistence** — `SessionManager` holds the access token in
memory only. The schema has no refresh-token support, so persisting it
wouldn't buy correctness, only the appearance of it.

## Project layout

```
data/
  model/       UI-facing data classes (mapped from Apollo's generated types)
  network/     Backend address + emulator networking quirks
  repository/  One repository per domain area; owns all Apollo calls
  session/     In-memory access token
di/            Hilt modules
ui/
  <feature>/   Screen + ViewModel per feature (login, events, eventdetail,
               cart, checkout, wallet)
  components/  Shared Composables (TicketStubCard)
  navigation/  NavHost + routes
  theme/       Color/type/theme
```

## Testing

Unit tests cover every repository and ViewModel — 98%+ line coverage on
that logic layer (build `:app:jacocoLogicCoverageReport` for the HTML
report). No instrumented/Compose UI tests: for a POC this size, the
ViewModel layer is where the actual logic (and bugs) live, and it's fully
reachable without the emulator overhead a UI test needs.

## AI collaboration

Built with Claude — see [PROMPTS.txt](PROMPTS.txt) for a summary of the
key prompts and decisions, and SETUP.md's "Known simplifications" for the
deliberate corners cut for a one-day scope.
