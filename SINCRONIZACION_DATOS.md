# Sincronizacion de datos

## Datos remotos usados

- `usuarios`: perfil, rol visual y estado.
- `productos`: catalogo disponible.
- `pedidos`: datos principales del pedido.
- `pedidos/{pedidoId}/items`: productos del pedido.
- `pedidos/{pedidoId}/historialEstados`: cambios de estado.

## Estrategia actual

Desde M1 las bandejas de Recepcion, Cocina, Repartidor y "Mis pedidos" del cliente se actualizan en tiempo real:

- `AndroidFirestoreOrderRepository` usa `callbackFlow` + `addSnapshotListener` con las mismas consultas que valida `firestore.rules`.
- En cada snapshot se vuelven a leer `items` e `historialEstados` del pedido; si llega otro snapshot antes de terminar, la lectura anterior se cancela.
- El repartidor combina dos listeners: `listo_entrega` y `en_camino` asignados a su `repartidorId`.
- El listener se elimina en `awaitClose` cuando el StateHolder cancela la escucha (al volver a cargar o al cerrar sesion con `clearPrivateState`).
- Si un listener falla, la pantalla muestra el error y "Reintentar" abre una escucha nueva.
- El panel de administrador y el catalogo siguen con lectura al cargar o refrescar.

## Avisos in-app

P11 agrega avisos in-app cuando se detectan cambios relevantes. Desde M1 se evaluan en cada emision del listener (pedido nuevo en la bandeja o cambio de estado para el cliente). No se dejan procesos activos con la app cerrada.

## Limitaciones

- No hay sincronizacion en segundo plano.
- No hay modo offline completo.
- No hay notificaciones push.
- No hay resolucion de conflictos locales/remotos.

## Mejora futura

- Medir consumo de lecturas: cada snapshot relee subcolecciones de los pedidos visibles.
- Escuchar tambien el panel de administrador si se necesita.
