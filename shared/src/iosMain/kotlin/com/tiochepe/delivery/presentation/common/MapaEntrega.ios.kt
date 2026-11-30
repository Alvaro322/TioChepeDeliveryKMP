package com.tiochepe.delivery.presentation.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.domain.model.UbicacionEntrega

/** M11A: en iOS aun no hay mapa ni ubicacion; el pedido se hace solo con la direccion escrita. */
@Composable
actual fun rememberProveedorUbicacion(): ProveedorUbicacion = remember {
    object : ProveedorUbicacion {
        override val disponible: Boolean = false
        override fun solicitarUbicacionActual(alTerminar: (ResultadoUbicacion) -> Unit) =
            alTerminar(ResultadoUbicacion.NoDisponible)
        override fun abrirEnlaceMapas(enlace: String): Boolean = false
    }
}

@Composable
actual fun MapaEntrega(
    destino: UbicacionEntrega?,
    modifier: Modifier,
    miPosicion: UbicacionEntrega?,
    onMoverPin: ((UbicacionEntrega) -> Unit)?,
    tituloMiPosicion: String
) {
    Box(modifier = modifier.padding(12.dp), contentAlignment = Alignment.Center) {
        Text("El mapa de entrega por ahora solo está disponible en Android.")
    }
}
