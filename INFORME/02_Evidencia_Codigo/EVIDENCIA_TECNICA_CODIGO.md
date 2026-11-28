# Evidencia tecnica de codigo

## Stack real del proyecto

- Kotlin Multiplatform.
- Compose Multiplatform.
- Coroutines y StateFlow.
- Android con Firebase Authentication.
- Android con Cloud Firestore.
- Gradle Kotlin DSL.
- Pruebas comunes y Android host.

## Modulos principales

- `androidApp`: aplicacion Android, `MainActivity` y configuracion Android.
- `iosApp`: estructura iOS KMP pendiente de Firebase real y validacion en macOS.
- `shared`: codigo compartido Compose, dominio, casos de uso, repositorios y pruebas.

## Arquitectura real

Flujo aplicado:

`Compose UI -> StateHolder -> UseCase -> Repository Interface -> DataSource`

Evidencia:

- UI raiz: `shared/src/commonMain/kotlin/com/tiochepe/delivery/App.kt`.
- Inyeccion de dependencias comunes: `shared/src/commonMain/kotlin/com/tiochepe/delivery/di/AppDependencies.kt`.
- Wiring Firebase Android: `shared/src/androidMain/kotlin/com/tiochepe/delivery/data/firebase/AndroidFirebaseDependencies.kt`.
- Estados UI: `shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation/UiState.kt`.
- Errores controlados: `shared/src/commonMain/kotlin/com/tiochepe/delivery/core/AppError.kt`.
- Resultados de dominio: `shared/src/commonMain/kotlin/com/tiochepe/delivery/core/AppResult.kt`.

## Pantallas por rol

- Login: `presentation/login/LoginScreen.kt`, `LoginStateHolder.kt`.
- Registro: `presentation/register/RegisterScreen.kt`, `RegisterStateHolder.kt`.
- Cliente: `presentation/client/ClienteScreen.kt`, `ClienteStateHolder.kt`.
- Recepcion: `presentation/recepcion/RecepcionScreen.kt`, `RecepcionStateHolder.kt`.
- Cocina: `presentation/cocina/CocinaScreen.kt`, `CocinaStateHolder.kt`.
- Repartidor: `presentation/repartidor/RepartidorScreen.kt`, `RepartidorStateHolder.kt`.
- Administrador: `presentation/admin/AdministradorScreen.kt`, `AdministradorStateHolder.kt`.

## Casos de uso principales

- `IniciarSesionUseCase`: inicio de sesion.
- `RegistrarClienteUseCase`: registro de cliente.
- `EnviarRecuperacionContrasenaUseCase`: recuperacion de contrasena.
- `CargarCatalogoUseCase`: catalogo.
- `AgregarProductoUseCase`: agregar producto al carrito.
- `CambiarCantidadCarritoUseCase`: modificar cantidad.
- `ConfirmarPedidoUseCase`: crear pedido real via repositorio.
- `CambiarEstadoPedidoUseCase`: avanzar estado.
- `ConsultarPedidosRecepcionUseCase`: recepcion.
- `ConsultarPedidosPorRolUseCase`: cliente, cocina, repartidor y admin.
- `ConsultarResumenAdministradorUseCase`: dashboard.
- `ValidarTransicionEstadoUseCase`: transiciones permitidas.

## Repositorios Firebase reales en Android

- `AndroidFirebaseAuthRepository.kt`: Firebase Authentication para login, registro y recuperacion.
- `AndroidFirestoreUserRepository.kt`: perfiles `usuarios/{uid}`.
- `AndroidFirestoreProductRepository.kt`: productos disponibles desde `productos`.
- `AndroidFirestoreOrderRepository.kt`: pedidos, items, historial y asignacion de repartidor.
- `AndroidFirebaseErrorMapper.kt`: errores tecnicos a errores de app.

## Repositorios fake

Los repositorios fake viven en `shared/src/commonMain/kotlin/com/tiochepe/delivery/data/fake`:

- `FakeAuthRepository.kt`.
- `FakeUserRepository.kt`.
- `FakeProductRepository.kt`.
- `FakeOrderRepository.kt`.

Se usan para pruebas, simulaciones controladas y como fallback cuando `App` no recibe dependencias Android. iOS real queda pendiente.

## Clases que evidencian funcionalidades

| Funcionalidad | Evidencia |
|---|---|
| Login | `LoginStateHolder`, `IniciarSesionUseCase`, `AndroidFirebaseAuthRepository` |
| Registro cliente | `RegisterStateHolder`, `RegistrarClienteUseCase`, `AndroidFirestoreUserRepository` |
| Recuperacion | `EnviarRecuperacionContrasenaUseCase`, `AndroidFirebaseAuthRepository` |
| Catalogo | `ClienteScreen`, `CargarCatalogoUseCase`, `AndroidFirestoreProductRepository` |
| Carrito | `ClienteStateHolder`, `AgregarProductoUseCase`, `CambiarCantidadCarritoUseCase` |
| Pedido | `ConfirmarPedidoUseCase`, `AndroidFirestoreOrderRepository`, `Pedido` |
| Metodo de pago | `MetodoPagoPedido`, `Pedido.metodoPago`, `AndroidFirestoreOrderRepository` |
| Observacion | `Pedido.observacionCliente`, `ClienteStateHolder`, `AndroidFirestoreOrderRepository` |
| Recepcion | `RecepcionStateHolder`, `ConsultarPedidosRecepcionUseCase` |
| Cocina | `CocinaStateHolder`, `OrderVisibilityPolicy` |
| Repartidor | `RepartidorStateHolder`, `AndroidFirestoreOrderRepository.changeStatus` |
| Historial | `HistorialEstadoPedido`, `AndroidFirestoreOrderRepository` |
| Admin dashboard | `AdministradorScreen`, `ConsultarResumenAdministradorUseCase` |
| Seguridad reglas | `firestore.rules`, `firebase.json` |
