package com.tiochepe.delivery.presentation.admin

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.model.CursorPedidos
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.CambiarDisponibilidadProductoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarProductosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarResumenAdministradorUseCase
import com.tiochepe.delivery.domain.usecase.EliminarProductoUseCase
import com.tiochepe.delivery.domain.usecase.GuardarProductoUseCase
import com.tiochepe.delivery.domain.usecase.ValidarProductoUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.asSolesInput
import com.tiochepe.delivery.presentation.common.canRetryRead
import com.tiochepe.delivery.presentation.common.solesACentimosOrNull
import com.tiochepe.delivery.presentation.common.toListUiState
import com.tiochepe.delivery.presentation.common.toUi
import com.tiochepe.delivery.presentation.common.toUiForRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AdministradorStateHolder(
    private val consultarResumen: ConsultarResumenAdministradorUseCase,
    private val consultarPedidosAdmin: ConsultarPedidosAdminUseCase,
    private val consultarProductos: ConsultarProductosAdminUseCase,
    private val guardarProducto: GuardarProductoUseCase,
    private val cambiarDisponibilidad: CambiarDisponibilidadProductoUseCase,
    private val eliminarProducto: EliminarProductoUseCase,
    private val validarProducto: ValidarProductoUseCase = ValidarProductoUseCase(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    private val loadDelayMillis: Long = 350L
) {
    private val _state = MutableStateFlow(AdministradorScreenState())
    val state: StateFlow<AdministradorScreenState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<AdministradorScreenEffect>()
    val effects: SharedFlow<AdministradorScreenEffect> = _effects.asSharedFlow()

    /** Ultima lista leida del repositorio; se usa para abrir la edicion con datos completos. */
    private var productos: List<Producto> = emptyList()

    /** Pedidos ya cargados (paginas acumuladas) y posicion para pedir la siguiente. */
    private var pedidosCargados: List<Pedido> = emptyList()
    private var cursorPedidos: CursorPedidos? = null

    fun clearPrivateState() {
        productos = emptyList()
        pedidosCargados = emptyList()
        cursorPedidos = null
        _state.value = AdministradorScreenState()
    }

    fun onEvent(event: AdministradorScreenEvent) {
        when (event) {
            AdministradorScreenEvent.Load,
            AdministradorScreenEvent.Retry -> load()
            AdministradorScreenEvent.CargarMasPedidos -> cargarMasPedidos()
            AdministradorScreenEvent.NuevoProducto -> abrirFormulario(ProductoFormularioUi())
            is AdministradorScreenEvent.EditarProducto -> editarProducto(event.productId)
            is AdministradorScreenEvent.CambiarNombre -> actualizarFormulario { it.copy(nombre = event.valor, errorNombre = null) }
            is AdministradorScreenEvent.CambiarDescripcion -> actualizarFormulario { it.copy(descripcion = event.valor) }
            is AdministradorScreenEvent.CambiarPrecio -> actualizarFormulario { it.copy(precioTexto = event.valor, errorPrecio = null) }
            is AdministradorScreenEvent.CambiarCategoria -> actualizarFormulario { it.copy(categoria = event.valor, errorCategoria = null) }
            AdministradorScreenEvent.GuardarProducto -> guardar()
            AdministradorScreenEvent.CancelarFormulario -> _state.update { it.copy(formulario = null) }
            is AdministradorScreenEvent.CambiarDisponible -> cambiarDisponible(event.productId, event.disponible)
            is AdministradorScreenEvent.SolicitarEliminar -> solicitarEliminar(event.productId)
            AdministradorScreenEvent.ConfirmarEliminar -> confirmarEliminar()
            AdministradorScreenEvent.CancelarEliminar -> _state.update { it.copy(productoPorEliminar = null) }
        }
    }

    fun load() {
        scope.launch {
            _state.update { it.copy(summaryState = UiState.Loading, productosState = UiState.Loading, isBusy = true) }
            delay(loadDelayMillis)
            cargarResumen(notificarError = true)
            cargarProductos()
            _state.update { it.copy(isBusy = false) }
        }
    }

    private suspend fun cargarResumen(notificarError: Boolean) {
        when (val result = safeResult { consultarResumen() }) {
            is AppResult.Failure -> {
                _state.update { it.copy(summaryState = UiState.Error(result.error, result.error.canRetryRead())) }
                if (notificarError) showMessage(result.error.toUserMessage())
            }
            is AppResult.Success -> {
                pedidosCargados = result.data.ultimosPedidos
                cursorPedidos = result.data.cursorPedidos
                _state.update {
                    it.copy(summaryState = if (result.data.totalPedidos == 0) UiState.Empty else UiState.Success(result.data.toUi()))
                }
            }
        }
    }

    /** Pide la siguiente pagina (startAfter del ultimo pedido) y la agrega a la lista. */
    private fun cargarMasPedidos() {
        val current = _state.value
        val resumen = (current.summaryState as? UiState.Success)?.data ?: return
        val cursor = cursorPedidos ?: return
        if (current.cargandoMasPedidos || !resumen.hayMasPedidos) return
        scope.launch {
            _state.update { it.copy(cargandoMasPedidos = true) }
            when (val result = safeResult { consultarPedidosAdmin(cursor) }) {
                is AppResult.Failure -> showMessage(result.error.toUserMessage())
                is AppResult.Success -> {
                    val pagina = result.data
                    pedidosCargados = (pedidosCargados + pagina.pedidos).distinctBy { it.id }
                    cursorPedidos = pagina.cursor ?: cursorPedidos
                    _state.update { state ->
                        val actual = (state.summaryState as? UiState.Success)?.data ?: return@update state
                        state.copy(
                            summaryState = UiState.Success(
                                actual.copy(
                                    ultimosPedidos = pedidosCargados.map { pedido -> pedido.toUiForRole(RolUsuario.ADMIN) },
                                    hayMasPedidos = pagina.hayMas
                                )
                            )
                        )
                    }
                }
            }
            _state.update { it.copy(cargandoMasPedidos = false) }
        }
    }

    private suspend fun cargarProductos() {
        when (val result = safeResult { consultarProductos() }) {
            is AppResult.Failure -> _state.update {
                it.copy(productosState = UiState.Error(result.error, result.error.canRetryRead()))
            }
            is AppResult.Success -> {
                productos = result.data
                _state.update { it.copy(productosState = result.data.map { product -> product.toUi() }.toListUiState()) }
            }
        }
    }

    /** Recarga lista y resumen sin mostrar el estado de carga (despues de crear/editar/eliminar). */
    private suspend fun refrescarTrasCambio() {
        cargarProductos()
        cargarResumen(notificarError = false)
    }

    private fun abrirFormulario(formulario: ProductoFormularioUi) {
        _state.update { it.copy(formulario = formulario) }
    }

    private fun editarProducto(productId: String) {
        val producto = productos.firstOrNull { it.id == productId } ?: return
        abrirFormulario(
            ProductoFormularioUi(
                id = producto.id,
                nombre = producto.nombre,
                descripcion = producto.descripcion,
                precioTexto = producto.precioCentimos.asSolesInput(),
                categoria = producto.categoria,
                disponible = producto.disponible
            )
        )
    }

    private fun actualizarFormulario(transform: (ProductoFormularioUi) -> ProductoFormularioUi) {
        _state.update { current -> current.formulario?.let { current.copy(formulario = transform(it)) } ?: current }
    }

    private fun guardar() {
        val current = _state.value
        val formulario = current.formulario ?: return
        if (current.guardandoProducto) return

        val precioCentimos = formulario.precioTexto.solesACentimosOrNull()
        val producto = Producto(
            id = formulario.id.orEmpty(),
            nombre = formulario.nombre.trim(),
            descripcion = formulario.descripcion.trim(),
            precioCentimos = precioCentimos ?: 0L,
            categoria = formulario.categoria.trim(),
            disponible = formulario.disponible
        )
        val errores = validarProducto(producto)
        val errorPrecio = if (precioCentimos == null) MENSAJE_PRECIO_INVALIDO else errores.precio
        if (!errores.esValido || errorPrecio != null) {
            _state.update {
                it.copy(
                    formulario = formulario.copy(
                        errorNombre = errores.nombre,
                        errorPrecio = errorPrecio,
                        errorCategoria = errores.categoria
                    )
                )
            }
            return
        }

        scope.launch {
            _state.update { it.copy(guardandoProducto = true) }
            when (val result = safeResult { guardarProducto(producto) }) {
                is AppResult.Failure -> {
                    _state.update { it.copy(guardandoProducto = false) }
                    showMessage(result.error.toUserMessage())
                }
                is AppResult.Success -> {
                    _state.update { it.copy(formulario = null) }
                    refrescarTrasCambio()
                    _state.update { it.copy(guardandoProducto = false) }
                    showMessage(if (formulario.esEdicion) "Producto actualizado." else "Producto creado.")
                }
            }
        }
    }

    private fun cambiarDisponible(productId: String, disponible: Boolean) {
        if (_state.value.guardandoProducto) return
        scope.launch {
            _state.update { it.copy(guardandoProducto = true) }
            when (val result = safeResult { cambiarDisponibilidad(productId, disponible) }) {
                is AppResult.Failure -> showMessage(result.error.toUserMessage())
                is AppResult.Success -> {
                    refrescarTrasCambio()
                    showMessage(if (disponible) "Producto disponible." else "Producto marcado como agotado.")
                }
            }
            _state.update { it.copy(guardandoProducto = false) }
        }
    }

    private fun solicitarEliminar(productId: String) {
        val producto = productos.firstOrNull { it.id == productId } ?: return
        _state.update { it.copy(productoPorEliminar = producto.toUi()) }
    }

    private fun confirmarEliminar() {
        val current = _state.value
        val producto = current.productoPorEliminar ?: return
        if (current.guardandoProducto) return
        scope.launch {
            _state.update { it.copy(guardandoProducto = true, productoPorEliminar = null) }
            when (val result = safeResult { eliminarProducto(producto.id) }) {
                is AppResult.Failure -> showMessage(result.error.toUserMessage())
                is AppResult.Success -> {
                    refrescarTrasCambio()
                    showMessage("Producto eliminado.")
                }
            }
            _state.update { it.copy(guardandoProducto = false) }
        }
    }

    private suspend fun showMessage(message: String) {
        _effects.emit(AdministradorScreenEffect.ShowMessage(message))
    }

    private suspend fun <T> safeResult(block: suspend () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (_: Throwable) {
        AppResult.Failure(AppError.ServerError)
    }

    companion object {
        const val MENSAJE_PRECIO_INVALIDO = "Escribe el precio en soles, por ejemplo 18.50."
    }
}
