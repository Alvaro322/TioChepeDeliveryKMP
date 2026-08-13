package com.tiochepe.delivery.domain.model

sealed interface SessionState {
    data object Checking : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val session: AuthSession) : SessionState
}