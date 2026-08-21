package com.example.ticketmarketplace.data.network

/**
 * Local dev backend address. 10.0.2.2 is the emulator's alias for your
 * host machine's localhost. On a physical device, swap HOST for your
 * computer's LAN IP and put both devices on the same network.
 */
object NetworkConfig {
    private const val HOST = "10.0.2.2"
    private const val PORT = 4000

    val graphqlUrl = "http://$HOST:$PORT/graphql"

    /** The backend's image URLs point at its own localhost — rewrite them the same way, or Coil can't load them. */
    fun emulatorSafeUrl(rawUrl: String): String =
        rawUrl.replace("localhost", HOST).replace("127.0.0.1", HOST)
}
