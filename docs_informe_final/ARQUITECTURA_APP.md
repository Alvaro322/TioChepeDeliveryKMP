# Arquitectura de la app

## Capas

La app sigue una separacion por capas:

- UI Compose: pantallas compartidas en `commonMain`.
- StateHolder: estado observable con StateFlow y manejo de eventos.
- UseCase: reglas de aplicacion y validaciones.
- Repository Interface: contratos comunes para Auth, usuarios, productos y pedidos.
- DataSource: Firebase Android o repositorios fake.

## Diagrama

```mermaid
flowchart TD
    A["UI Compose compartida"] --> B["StateHolder con StateFlow"]
    B --> C["UseCase"]
    C --> D["Repository Interface commonMain"]
    D --> E["Firebase Android androidMain"]
    D --> F["Fake Repository commonMain"]
    E --> G["Firebase Authentication"]
    E --> H["Cloud Firestore"]
```

## commonMain

`shared/src/commonMain` contiene:

- Modelos de dominio: `Usuario`, `Producto`, `Pedido`, `DetallePedido`, `HistorialEstadoPedido`.
- Enums y constantes: `RolUsuario`, `EstadoPedido`, `MetodoPagoPedido`.
- Casos de uso.
- Interfaces `AuthRepository`, `UserRepository`, `ProductRepository`, `OrderRepository`.
- UI Compose compartida.
- StateHolders por modulo.
- Repositorios fake para pruebas y fallback.

## androidMain

`shared/src/androidMain` contiene implementaciones reales de Firebase Android:

- `AndroidFirebaseAuthRepository`.
- `AndroidFirestoreUserRepository`.
- `AndroidFirestoreProductRepository`.
- `AndroidFirestoreOrderRepository`.
- `AndroidFirebaseDependencies`.
- `TaskAwait`.
- `AndroidFirebaseErrorMapper`.

## androidApp

`androidApp` contiene:

- `MainActivity.kt`, que crea dependencias Android y llama `App`.
- `AndroidManifest.xml`, sin permisos sensibles innecesarios.
- Configuracion Gradle con `applicationId = "com.tiochepe.delivery"`.

## iosApp

`iosApp` existe como estructura KMP/Compose. Firebase real para iOS no esta implementado ni validado.
