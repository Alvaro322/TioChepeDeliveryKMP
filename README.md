# Tio Chepe Delivery

Aplicacion movil academica para la gestion y seguimiento de pedidos delivery de la polleria Tio Chepe.

## Estado del proyecto

- Version: `v1.0.0-rc1`.
- Plataforma evaluable principal: Android.
- Android usa Firebase Authentication Android y Cloud Firestore Android.
- iOS mantiene estructura Kotlin Multiplatform y Compose Multiplatform.
- iOS/Appetize usa usuarios demo/fake para evidencia de simulador.
- No se declara Firebase iOS completo en esta etapa.
- Entregable academico: APK debug.

## Stack

- Kotlin Multiplatform.
- Compose Multiplatform.
- Coroutines y StateFlow.
- Firebase Authentication Android.
- Cloud Firestore Android.
- Firestore Rules.
- Gradle.

## Roles disponibles

- Cliente.
- Recepcion.
- Cocina.
- Repartidor.
- Administrador.

## Flujo principal

1. Cliente inicia sesion o se registra.
2. Cliente revisa catalogo, agrega productos al carrito y registra un pedido.
3. Recepcion confirma o cancela pedidos recibidos.
4. Cocina avanza pedidos confirmados a preparacion y listo para entrega.
5. Repartidor toma pedidos listos, los marca en camino y entregados.
6. Administrador revisa un dashboard de supervision con conteos, ventas y pedidos recientes.

## Alcance real

Android fue validado con Firebase real para autenticacion, usuarios, productos, pedidos, historial de estados y asignacion de repartidor.

iOS queda preparado a nivel estructural. Para Appetize se habilitan credenciales demo en repositorios fake, utiles para recorrer pantallas y roles durante la evidencia academica.

## Limitaciones

- iOS con Firebase real queda pendiente.
- Seguimiento por refresco manual.
- Sin notificaciones push.
- Administrador como dashboard de supervision, no CRUD completo.
- APK debug academico; release firmado queda pendiente.
