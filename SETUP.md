# Setup

## 1. Get the schema

Apollo's config expects a schema at
`app/src/main/graphql/com/example/ticketmarketplace/schema.json`. It's not
checked in — it comes from your running backend. With the backend up
(`npm start`, per its own README), run from this project's root:

```
./gradlew :app:downloadApolloSchema \
  --endpoint="http://localhost:4000/graphql" \
  --schema="app/src/main/graphql/com/example/ticketmarketplace/schema.json"
```

(No Gradle wrapper jar in the zip? Open the project in Android Studio first
and let it generate one, or use a local `gradle` install for the same task.)

## 2. Open in Android Studio, let it sync

Apollo's plugin generates Kotlin classes for every `.graphql` file under
`app/src/main/graphql/` against the schema from step 1.

## 3. Run it — emulator vs physical device

Pre-configured for the **Android emulator**:
- GraphQL endpoint: `http://10.0.2.2:4000/graphql`
- Image URLs from the API get rewritten from `localhost`/`127.0.0.1` to
  `10.0.2.2` on the fly (see `NetworkConfig.emulatorSafeUrl`), since the
  backend's data embeds `localhost` URLs written from its own point of view.

For a **physical device**, edit `NetworkConfig.kt`'s `HOST` to your
computer's LAN IP and put both devices on the same network.

## Known simplifications (deliberate, for a one-day POC)

- **No token persistence.** `SessionManager` keeps the access token in
  memory only — killing the app logs you out. The schema doesn't support
  refresh tokens anyway.
- **No "remove from cart" mutation in the schema** — only `addTicketToCart`
  exists, so the Cart screen's "Remove" button only updates local state.
  See `CartRepository`.
- **Wallet tickets can't show which event they're for.** `OwnedTicket` has
  no field referencing the event — just `id`, `label`, `priceCents`,
  `currency`, `barcode`. Schema constraint, not a gap in the app.
- **`ticketsForPurchase` is unused** — `Event.tickets` already covers the
  detail screen, so this alternate query wasn't needed.
