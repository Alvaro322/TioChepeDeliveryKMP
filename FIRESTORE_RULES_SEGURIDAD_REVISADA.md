# Firestore Rules - Seguridad revisada

Este documento acompana a `firestore.rules`. No publica reglas automaticamente.

## Que cubren las reglas copiables

- `request.auth != null`.
- Lectura de perfil propio.
- Usuario activo para datos operativos.
- Cliente solo crea pedidos con `clienteId == request.auth.uid`.
- `metodoPago` limitado a `efectivo`, `yape`, `plin`.
- `observacionCliente` validado como string.
- Recepcion ve pedidos recibidos.
- Cocina ve pedidos confirmados o en preparacion; la UI no muestra telefono, direccion ni referencia.
- Repartidor ve pedidos `listo_entrega` y solo sus pedidos `en_camino`.
- Repartidor solo puede tomar pedidos sin asignacion previa en `listo_entrega -> en_camino`.
- El repartidor asignado es el unico que puede cambiar `en_camino -> entregado`.
- Admin tiene lectura de supervision.
- No se permiten deletes.
- No se permiten updates arbitrarios.
- Transiciones de estado validadas.

## Riesgos pendientes

- `rolVisual` sigue siendo un campo de perfil; para produccion se recomiendan custom claims.
- Los totales y precios deben validarse server-side con Cloud Functions.
- La observacion libre puede contener datos sensibles si el cliente escribe informacion de entrega.
- Para cocina, la separacion ideal es mover datos sensibles a `datosEntrega`.

## Publicacion

Publicar manualmente desde Firebase Console siguiendo `FIRESTORE_RULES_PUBLICACION.md`.
