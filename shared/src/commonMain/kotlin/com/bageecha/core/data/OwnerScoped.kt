package com.bageecha.core.data

import com.bageecha.feature.auth.domain.AuthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Runs [block] for the signed-in owner's id, and switches when the owner changes. While nobody is
 * signed in it emits [signedOut].
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> AuthRepository.perOwner(signedOut: T, block: (uid: String) -> Flow<T>): Flow<T> = owner
    .map { it?.uid }
    .distinctUntilChanged()
    .flatMapLatest { uid -> if (uid == null) flowOf(signedOut) else block(uid) }

/** The signed-in owner's id, or null. */
val AuthRepository.uid: String? get() = owner.value?.uid
