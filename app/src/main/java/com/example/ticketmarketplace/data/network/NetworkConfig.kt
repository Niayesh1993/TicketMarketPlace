package com.example.ticketmarketplace.data.network

/**
 * Single place for the local dev server address.
 *
 * Android emulator note: "localhost" from the emulator's point of view means
 * the emulator itself, not your host machine. 10.0.2.2 is the special alias
 * the Android emulator provides to reach your host machine's localhost.
 *
 * If you're testing on a physical device instead, change HOST to your
 * computer's LAN IP (e.g. "192.168.1.23") and make sure both devices are on
 * the same Wi-Fi network.
 */
object NetworkConfig {
    private const val HOST = "10.0.2.2"
    private const val PORT = 4000

    val graphqlUrl = "http://$HOST:$PORT/graphql"

    /**
     * The backend's data.json / venues.json almost certainly embed absolute
     * image URLs written from the server's own point of view (i.e.
     * "http://localhost:4000/..."). Those need the same emulator-alias
     * rewrite as the GraphQL endpoint itself, or Coil will fail to load them
     * when running on the emulator. Harmless no-op on a physical device
     * pointed at a real LAN IP.
     */
    fun emulatorSafeUrl(rawUrl: String): String =
        rawUrl.replace("localhost", HOST).replace("127.0.0.1", HOST)
}
