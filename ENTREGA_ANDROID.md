# Entrega Android

## Descripcion general

Tio Chepe Delivery es una app Android academica para gestionar pedidos de comida por roles. Usa Firebase Authentication para sesion y Cloud Firestore para productos, pedidos, items e historial.

## Tecnologias usadas

- Kotlin Multiplatform.
- Compose Multiplatform.
- StateFlow y coroutines.
- Firebase Authentication Android.
- Cloud Firestore Android.

## Roles

- Cliente.
- Recepcion.
- Cocina.
- Repartidor.
- Administrador como dashboard de supervision.

## Funcionalidades terminadas

- Login y restauracion de sesion.
- Registro de cliente.
- Recuperacion de contrasena.
- Catalogo real desde Firestore.
- Pedido real con carrito local.
- Metodo de pago: `efectivo`, `yape`, `plin`.
- Observacion del cliente.
- Flujo de estados por rol.
- Historial de estados.
- Asignacion de repartidor.
- Dashboard admin de lectura.

## Estructura Firebase

- `usuarios`
- `productos`
- `pedidos`
- `pedidos/{pedidoId}/items`
- `pedidos/{pedidoId}/historialEstados`

## Limitaciones actuales

- APK debug academico.
- Release firmado pendiente.
- Reglas Firestore se publican manualmente.
- Firebase iOS pendiente.
- Cloud Functions, custom claims y App Check pendientes.

## Como probar

1. Publicar manualmente `firestore.rules`.
2. Compilar `:androidApp:assembleDebug`.
3. Instalar el APK debug.
4. Probar login con cada rol.
5. Crear un pedido como cliente.
6. Avanzarlo con recepcion, cocina y repartidor.
7. Revisar admin e historial.

## APK debug

`androidApp/build/outputs/apk/debug/androidApp-debug.apk`
