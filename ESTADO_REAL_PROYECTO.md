# Estado real del proyecto

## Estado actual

Android esta funcional con Firebase Authentication y Cloud Firestore. iOS esta preparado por estructura KMP, pendiente de Firebase Apple y validacion en macOS.

## Implementado

- UI compartida Compose Multiplatform.
- Login, registro y recuperacion en Android.
- Roles cliente, recepcion, cocina, repartidor y admin.
- Catalogo desde Firestore.
- Creacion de pedidos reales.
- Metodo de pago y observacion del cliente.
- Cambios de estado por rol.
- Historial de estados.
- Asignacion de repartidor al pasar a en camino.
- Dashboard de supervision.
- Reglas Firestore locales.

## Parcial

- Admin es dashboard, no modulo de gestion avanzada.
- Seguimiento por estados: bandejas de pedidos con listeners Firestore (M1); catalogo y admin al refrescar.
- Reglas pendientes de publicacion manual y pruebas con Emulator Suite.

## Pendiente futuro

- Firebase iOS real.
- Cloud Functions.
- Custom claims.
- App Check.
- CRUD de productos.
- Gestion de usuarios internos.
- Reportes por fechas.
- Release firmado.
