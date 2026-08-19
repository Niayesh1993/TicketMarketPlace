# Setup

## 1. Get the schema file

This project's Apollo Kotlin config expects a schema file at:
`app/src/main/graphql/com/example/ticketmarketplace/schema.graphqls`

It is **not included** in this zip, since it has to come from your actual
running backend. With the backend running (`npm start`, per its own
README), run from this project's root:

```
./gradlew :app:downloadApolloSchema \
  --endpoint="http://localhost:4000/graphql" \
  --schema="app/src/main/graphql/com/example/ticketmarketplace/schema.graphqls"
```

(If you don't have a Gradle wrapper jar in this zip, open the project in
Android Studio first — it will offer to generate one, or use `gradle` from
a local install to run the same task.)

## 2. Open in Android Studio, let it sync

Standard Gradle sync. Apollo's Gradle plugin will generate Kotlin classes
for every `.graphql` file under `app/src/main/graphql/` against the schema
you just downloaded.

## 3. Expect a few compile errors on field names — this is by design

Several GraphQL field names in this project were educated guesses, made
from partial Docs-panel screenshots rather than the full schema:

- `LoginPayload.accessToken` — the mutation's own docs implied this name,
  but the payload's exact field list wasn't visible.
- `AddToCartPayload.cart` — same situation.
- The `Error` type's fields — used as `error { message }` everywhere;
  there may also be a `code` field worth adding.

Apollo Kotlin's code generation validates every `.graphql` file against the
real schema at build time, so any wrong field name shows up as a clear
compile error pointing at the exact file and line. Open the Docs panel in
GraphiQL for the relevant payload type, fix the field name in the
`.graphql` file, and re-sync. This should take a couple of minutes at most.

## 4. Run it — emulator vs physical device

The app is pre-configured for the **Android emulator**:
- GraphQL endpoint: `http://10.0.2.2:4000/graphql`
- Image URLs returned by the API are rewritten from `localhost`/`127.0.0.1`
  to `10.0.2.2` on the fly (see `NetworkConfig.emulatorSafeUrl`), since the
  backend's data almost certainly embeds `localhost` URLs written from its
  own point of view.

For a **physical device**, edit `NetworkConfig.kt`'s `HOST` constant to
your computer's LAN IP (e.g. `192.168.1.23`) and make sure both devices are
on the same network.

## Known simplifications (deliberate, for a one-day POC)

- **No token persistence.** `SessionManager` holds the access token in
  memory only — killing the app logs you out. A real app would use
  encrypted storage; the schema doesn't support refresh tokens anyway.
- **No "remove from cart" mutation exists in the schema** (only
  `addTicketToCart`), so the Cart screen's "Remove" button only updates
  local state, not the server. Flagged in `CartRepository.removeLocally`.
- **Wallet tickets can't show which event they're for.** `OwnedTicket` (the
  type returned in `ticketWallet`) has no field referencing the event —
  only `id`, `label`, `priceCents`, `currency`, `barcode`. This is a schema
  constraint, not a gap in the app's data layer.
- **`ticketsForPurchase` query is unused** — `Event.tickets` already gives
  us everything needed for the detail screen, so this alternate query
  wasn't necessary for this flow.
