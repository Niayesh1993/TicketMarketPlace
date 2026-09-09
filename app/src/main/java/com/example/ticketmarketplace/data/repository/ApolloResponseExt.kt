package com.example.ticketmarketplace.data.repository

import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Operation

/**
 * Turns a raw Apollo response into an [ApiResult], in one place, so every
 * repository function handles the same three failure shapes the same way:
 *
 * 1. [ApolloResponse.exception] — no response was received at all (no
 *    connection, a timeout, a parse failure). This was previously never
 *    checked anywhere in this app: a response with no data and no
 *    connection fell through every repository's `when` block into whatever
 *    its `else` branch did — usually treated as an empty success, or in
 *    CartRepository's case, treated as a *successful* add or checkout that
 *    never actually happened.
 * 2. [ApolloResponse.hasErrors] — the GraphQL layer itself failed.
 * 3. The operation's own domain error (passed in via [domainError], since
 *    each generated Data type nests it differently) — the request reached
 *    the server fine and it said no for a real reason.
 *
 * [mapSuccess] only ever runs once all three of the above are ruled out, so
 * a repository can safely put side effects (updating local state) inside it
 * without risking them running on a failed response.
 */
fun <D : Operation.Data, T> ApolloResponse<D>.toApiResult(
    domainError: (D) -> String?,
    mapSuccess: (D) -> T
): ApiResult<T> {
    val currentData = data
    return when {
        exception != null ->
            ApiResult.Failure(AppError.Network("No internet connection. Please check your network and try again."))
        hasErrors() ->
            ApiResult.Failure(AppError.Network(errors?.firstOrNull()?.message ?: "Something went wrong. Please try again."))
        currentData == null ->
            ApiResult.Failure(AppError.Unknown("Unexpected response from server."))
        else -> {
            val errorText = domainError(currentData)
            if (errorText != null) ApiResult.Failure(AppError.Validation(errorText))
            else ApiResult.Success(mapSuccess(currentData))
        }
    }
}
