# Preparacion iOS

## Estado actual

El proyecto conserva estructura Kotlin Multiplatform con modulo iOS. La UI compartida vive en Compose Multiplatform.

## Que funciona en Android

- Login.
- Registro.
- Recuperacion.
- Roles.
- Productos.
- Pedidos.
- Historial.
- Metodo de pago.
- Observacion.
- Asignacion de repartidor.
- Dashboard admin.

## Que falta para iOS

- macOS.
- Xcode.
- Firebase Apple SDK.
- `iosApp/GoogleService-Info.plist`.
- Implementaciones `iosMain` para Auth, usuarios, productos y pedidos.
- Pruebas en simulador o dispositivo.

## Firebase Android actual

Android usa Firebase Authentication y Cloud Firestore desde `shared/src/androidMain`.

## Limitaciones

iOS no debe presentarse como entrega funcional. La fase futura debe implementar Firebase Apple y validar flujo completo.
