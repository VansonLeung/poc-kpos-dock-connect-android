package com.vp.pockposdockconnectapp.kpos.util

import com.vp.pockposdockconnectapp.kpos.KPosException

/**
 * KPOS Result Extensions
 * 
 * Utility extensions for working with Result<T> from KPOS API calls
 */

/**
 * Execute callback on success and return the result
 */
inline fun <T> Result<T>.onKPosSuccess(action: (T) -> Unit): Result<T> {
    if (isSuccess) {
        action(getOrThrow())
    }
    return this
}

/**
 * Execute callback on failure and return the result
 */
inline fun <T> Result<T>.onKPosError(action: (KPosException) -> Unit): Result<T> {
    val exception = exceptionOrNull()
    if (exception is KPosException) {
        action(exception)
    }
    return this
}

/**
 * Map success value to a new type
 */
inline fun <T, R> Result<T>.mapKPosSuccess(transform: (T) -> R): Result<R> {
    return if (isSuccess) {
        Result.success(transform(getOrThrow()))
    } else {
        Result.failure(exceptionOrNull() ?: Exception("Unknown error"))
    }
}

/**
 * Recover from error with a default value
 */
inline fun <T> Result<T>.recoverKPos(recovery: (KPosException) -> T): Result<T> {
    val exception = exceptionOrNull()
    return if (exception is KPosException) {
        Result.success(recovery(exception))
    } else {
        this
    }
}

/**
 * Get error code from Result
 */
fun <T> Result<T>.errorCode(): Int? {
    val exception = exceptionOrNull()
    return if (exception is KPosException) exception.code else null
}

/**
 * Get error message from Result
 */
fun <T> Result<T>.errorMessage(): String? {
    return exceptionOrNull()?.message
}

/**
 * Check if error is a specific code
 */
fun <T> Result<T>.isErrorCode(code: Int): Boolean {
    return errorCode() == code
}

/**
 * Convert Result to a simplified state for UI
 */
sealed class KPosState<out T> {
    object Loading : KPosState<Nothing>()
    data class Success<T>(val data: T) : KPosState<T>()
    data class Error(val code: Int, val message: String?) : KPosState<Nothing>()
}

/**
 * Convert Result to KPosState
 */
fun <T> Result<T>.toKPosState(): KPosState<T> {
    return if (isSuccess) {
        KPosState.Success(getOrThrow())
    } else {
        val exception = exceptionOrNull()
        if (exception is KPosException) {
            KPosState.Error(exception.code, exception.message)
        } else {
            KPosState.Error(-9999, exception?.message)
        }
    }
}

/**
 * Execute multiple API calls in sequence, stopping on first error
 */
suspend fun <T> runKPosSequence(
    vararg calls: suspend () -> Result<T>
): List<Result<T>> {
    val results = mutableListOf<Result<T>>()
    for (call in calls) {
        val result = call()
        results.add(result)
        if (result.isFailure) break
    }
    return results
}
