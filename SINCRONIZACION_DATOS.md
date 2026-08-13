# Sincronizacion de datos

## Datos remotos usados

- `usuarios`: perfil, rol visual y estado.
- `productos`: catalogo disponible.
- `pedidos`: datos principales del pedido.
- `pedidos/{pedidoId}/items`: productos del pedido.
- `pedidos/{pedidoId}/historialEstados`: cambios de estado.

## Estrategia actual

La app Android consulta Firestore al cargar o refrescar cada pantalla. Esta es una estrategia de actualizacion al refrescar, adecuada para la entrega academica porque reduce consumo de red y bateria.

## Avisos in-app

P11 agrega avisos in-app despues de actualizar datos cuando se detectan cambios relevantes. No se dejan procesos activos con la app cerrada.

## Limitaciones

- No hay sincronizacion en segundo plano.
- No hay modo offline completo.
- No hay notificaciones push.
- No hay resolucion de conflictos locales/remotos.

## Mejora futura

Implementar observacion continua por pantalla con `addSnapshotListener`, `callbackFlow`, cancelacion al salir de pantalla y medicion de consumo.
