# Matriz de trazabilidad problema-solucion

| Necesidad del problema | Funcionalidad de la app | Archivo/clase/pantalla que lo evidencia | Estado |
|---|---|---|---|
| Controlar acceso por usuario | Login con Firebase Authentication | `LoginScreen`, `LoginStateHolder`, `IniciarSesionUseCase`, `AndroidFirebaseAuthRepository` | implementada |
| Registrar clientes | Registro de cliente con perfil en Firestore | `RegisterScreen`, `RegisterStateHolder`, `RegistrarClienteUseCase`, `AndroidFirestoreUserRepository` | implementada |
| Recuperar acceso | Recuperacion por correo | `EnviarRecuperacionContrasenaUseCase`, `AndroidFirebaseAuthRepository` | implementada |
| Mostrar productos disponibles | Catalogo desde Firestore | `ClienteScreen`, `CargarCatalogoUseCase`, `AndroidFirestoreProductRepository` | implementada |
| Armar compra | Carrito local con cantidades y totales | `ClienteStateHolder`, `ItemCarrito`, `CalcularSubtotalCarritoUseCase` | implementada |
| Crear pedido | Pedido real en Firestore con items | `ConfirmarPedidoUseCase`, `AndroidFirestoreOrderRepository`, `Pedido` | implementada |
| Registrar metodo de pago | Valores `efectivo`, `yape`, `plin` | `MetodoPagoPedido`, `Pedido.metodoPago`, `firestore.rules` | implementada |
| Registrar observacion | Campo `observacionCliente` | `Pedido.observacionCliente`, `ClienteStateHolder`, `AndroidFirestoreOrderRepository` | implementada |
| Atender pedidos nuevos | Recepcion confirma o cancela | `RecepcionScreen`, `RecepcionStateHolder`, `CambiarEstadoPedidoUseCase` | implementada |
| Coordinar cocina | Cocina avanza confirmado a preparacion y listo | `CocinaScreen`, `CocinaStateHolder`, `ValidarTransicionEstadoUseCase` | implementada |
| Coordinar entrega | Repartidor toma y entrega pedidos | `RepartidorScreen`, `RepartidorStateHolder`, `AndroidFirestoreOrderRepository` | implementada |
| Registrar repartidor asignado | Guarda `repartidorId`, `repartidorNombre`, `fechaAsignacion` | `AndroidFirestoreOrderRepository.changeStatus`, `firestore.rules` | implementada |
| Trazabilidad | Historial de estados por pedido | `HistorialEstadoPedido`, `pedidos/{pedidoId}/historialEstados` | implementada |
| Supervisar operacion | Dashboard admin con conteos y ventas entregadas | `AdministradorScreen`, `ConsultarResumenAdministradorUseCase` | parcial |
| Proteger datos | Reglas Firestore y ocultamiento UI por rol | `firestore.rules`, `OrderVisibilityPolicy`, `ScreenMappers` | parcial |
| Preparar multiplataforma | commonMain compartido e iosApp estructural | `shared/src/commonMain`, `iosApp` | parcial |
| Ejecutar iOS real | Firebase Apple y pruebas iOS | `shared/src/iosMain` pendiente de implementaciones reales | pendiente |
| Publicar reglas | Archivo local listo para copiar | `firestore.rules`, `firebase.json` | pendiente |
| Validacion productiva de precios | Validacion server-side fuerte | Cloud Functions futuras | pendiente |
| Seguridad avanzada de roles | Claims del backend | Custom claims futuros | pendiente |
