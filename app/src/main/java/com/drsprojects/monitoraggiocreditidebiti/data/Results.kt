package com.drsprojects.monitoraggiocreditidebiti.data

import kotlin.coroutines.cancellation.CancellationException

/**
 * Like [runCatching], but a cancelled coroutine stays cancelled: [runCatching] would swallow the
 * [CancellationException] and let the code after it run as if nothing had happened.
 */
inline fun <T> runCatchingCancellable(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
