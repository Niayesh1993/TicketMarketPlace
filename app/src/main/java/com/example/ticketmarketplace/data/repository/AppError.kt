package com.example.ticketmarketplace.data.repository

/**
 * What kind of failure this was, not just its text — lets the UI react
 * differently (e.g. only offer a retry button for a Network failure, since
 * retrying a Validation failure with the same input would just fail again).
 */
sealed class AppError(val message: String) {
    /** No response was received at all (no connection), or the GraphQL layer itself failed. */
    data class Network(val text: String) : AppError(text)

    /** The server understood the request and rejected it for a business reason. */
    data class Validation(val text: String) : AppError(text)

    /** Anything that doesn't fit the above — a response shaped in a way we didn't expect. */
    data class Unknown(val text: String) : AppError(text)
}
