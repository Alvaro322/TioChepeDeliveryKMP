# Seguimiento de estados

## Estrategia implementada

La version actual usa seguimiento por estados con actualizacion al refrescar. Cada pantalla carga datos al entrar y al pulsar actualizar.

## Avisos in-app

Cuando el usuario actualiza y la app detecta cambios, muestra avisos in-app:

- Cliente: cambio de estado de pedido propio.
- Recepcion: nuevo pedido recibido.
- Cocina: nuevo pedido confirmado.
- Repartidor: pedido listo para entrega.

Estos avisos solo existen dentro de la app abierta. No son notificaciones push.

## Historial

Cada pedido guarda historial en:

`pedidos/{pedidoId}/historialEstados`

El historial registra estado anterior, estado nuevo, usuario, rol visual, fecha de servidor y observacion.

## Mejora futura

Una version posterior puede agregar listeners Firestore por pantalla con `callbackFlow`, cierre controlado y pruebas de consumo. No forma parte de esta entrega.
