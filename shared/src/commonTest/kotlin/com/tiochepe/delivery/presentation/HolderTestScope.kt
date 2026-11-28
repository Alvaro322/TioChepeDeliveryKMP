package com.tiochepe.delivery.presentation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

/**
 * Scope para StateHolders que escuchan pedidos en tiempo real (M1).
 * Comparte el scheduler del test (advanceUntilIdle/runCurrent lo avanzan), pero no es hijo
 * del test: runTest no espera a que termine la escucha, que por diseno no termina sola.
 * No se usa backgroundScope porque advanceUntilIdle ignora sus tareas.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.holderScope(): CoroutineScope =
    CoroutineScope(StandardTestDispatcher(testScheduler) + SupervisorJob())
