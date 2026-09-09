package com.example.ticketmarketplace.data.repository

/** Thin wrapper so ViewModels branch on outcome without leaking Apollo's Response type into the UI layer. */
sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Failure(val error: AppError) : ApiResult<Nothing>()
}
