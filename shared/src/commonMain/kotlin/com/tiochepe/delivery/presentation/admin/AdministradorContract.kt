package com.tiochepe.delivery.presentation.admin

import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.AdministradorResumenUi
import com.tiochepe.delivery.presentation.common.ProductoUi

data class AdministradorScreenState(
    val summaryState: UiState<AdministradorResumenUi> = UiState.Idle,
    val isBusy: Boolean = false,
    val productosState: UiState<List<ProductoUi>> = UiState.Idle,
    /** Formulario abierto (crear o editar); null = cerrado. */
    val formulario: ProductoFormularioUi? = null,
    /** Producto pendiente de confirmacion para eliminar; null = sin dialogo. */
    val productoPorEliminar: ProductoUi? = null,
    /** true mientras se guarda, elimina o cambia disponibilidad de un producto. */
    val guardandoProducto: Boolean = false,
    /** true mientras se pide la siguiente pagina de pedidos ("Cargar mas"). */
    val cargandoMasPedidos: Boolean = false
)

/** Datos del formulario de producto. El precio se escribe en soles (ej. "18.50"). */
data class ProductoFormularioUi(
    val id: String? = null,
    val nombre: String = "",
    val descripcion: String = "",
    val precioTexto: String = "",
    val categoria: String = "",
    val disponible: Boolean = true,
    val errorNombre: String? = null,
    val errorPrecio: String? = null,
    val errorCategoria: String? = null
) {
    val esEdicion: Boolean get() = id != null
}

sealed interface AdministradorScreenEvent {
    data object Load : AdministradorScreenEvent
    data object Retry : AdministradorScreenEvent
    data object CargarMasPedidos : AdministradorScreenEvent

    data object NuevoProducto : AdministradorScreenEvent
    data class EditarProducto(val productId: String) : AdministradorScreenEvent
    data class CambiarNombre(val valor: String) : AdministradorScreenEvent
    data class CambiarDescripcion(val valor: String) : AdministradorScreenEvent
    data class CambiarPrecio(val valor: String) : AdministradorScreenEvent
    data class CambiarCategoria(val valor: String) : AdministradorScreenEvent
    data object GuardarProducto : AdministradorScreenEvent
    data object CancelarFormulario : AdministradorScreenEvent
    data class CambiarDisponible(val productId: String, val disponible: Boolean) : AdministradorScreenEvent
    data class SolicitarEliminar(val productId: String) : AdministradorScreenEvent
    data object ConfirmarEliminar : AdministradorScreenEvent
    data object CancelarEliminar : AdministradorScreenEvent
}

sealed interface AdministradorScreenEffect {
    data class ShowMessage(val message: String) : AdministradorScreenEffect
}
