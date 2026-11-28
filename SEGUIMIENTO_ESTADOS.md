# Seguimiento de estados

## Estrategia implementada

Desde M1 las bandejas de Recepcion, Cocina, Repartidor y "Mis pedidos" del cliente se actualizan en tiempo real en Android: escuchan Firestore con `addSnapshotListener` mientras la pantalla esta abierta y cierran el listener en `awaitClose`. El catalogo y el panel admin siguen con actualizacion al refrescar.

## Avisos in-app

Cuando llega un cambio por el listener, la app muestra avisos in-app:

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
