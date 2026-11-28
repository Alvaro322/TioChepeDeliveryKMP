# Limitaciones honestas

## iOS pendiente

iOS existe como estructura Kotlin Multiplatform y Compose, pero no tiene Firebase Apple real ni validacion en macOS. No debe presentarse como entrega funcional.

## Seguimiento por refresco manual

La app usa actualizacion al refrescar y avisos in-app al detectar cambios. No hay listeners permanentes, procesos en segundo plano ni notificaciones push.

## No push notifications

No se implemento FCM, permisos de notificacion ni servicios asociados. Queda como mejora futura.

## Admin como dashboard

El rol admin permite supervision: conteos, ventas entregadas, productos disponibles, pedidos recientes y ultimos cambios. No implementa CRUD completo de productos ni gestion de usuarios internos.

## APK debug academico

La entrega actual es APK debug. Sirve para evaluacion academica y pruebas, no para distribucion productiva.

## Release firmado futuro

Un release firmado requiere keystore protegido, configuracion release y manejo seguro de claves. No se deben subir contrasenas ni archivos privados.

## Seguridad futura

Para produccion se recomiendan:

- Cloud Functions para validaciones criticas.
- Custom claims para roles.
- Firebase App Check.
- Pruebas con Firebase Emulator Suite.
- Revision de reglas antes de publicar cambios.
