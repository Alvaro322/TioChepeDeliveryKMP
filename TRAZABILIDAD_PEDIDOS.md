# Trazabilidad de pedidos

## Estados permitidos

- `recibido`
- `confirmado`
- `en_preparacion`
- `listo_entrega`
- `en_camino`
- `entregado`
- `cancelado`

## Transiciones válidas

- `recibido` -> `confirmado`
- `recibido` -> `cancelado`
- `confirmado` -> `en_preparacion`
- `en_preparacion` -> `listo_entrega`
- `listo_entrega` -> `en_camino`
- `en_camino` -> `entregado`

## Historial inicial

Al crear un pedido se registra un evento inicial en:

`pedidos/{pedidoId}/historialEstados/{historialId}`

Campos esperados:

- `estadoAnterior`: vacío.
- `estadoNuevo`: `recibido`.
- `usuarioId`: usuario autenticado.
- `usuarioNombre`: nombre del cliente.
- `rolVisual`: `cliente`.
- `fecha`: timestamp de servidor.
- `observacion`: `Pedido registrado por el cliente`.

## Historial por cambio de estado

Cada cambio registra:

- `estadoAnterior`.
- `estadoNuevo`.
- `usuarioId`.
- `usuarioNombre`.
- `rolVisual`.
- `fecha`.
- `observacion`.

## Roles que generan eventos

- Cliente: creación del pedido.
- Recepción: confirmar o cancelar.
- Cocina: iniciar preparación o marcar listo para entrega.
- Repartidor: marcar en camino o entregado.

## Protección de trazabilidad

- La UI no permite editar historial.
- La UI no permite borrar historial.
- Las transiciones inválidas no se muestran como acciones disponibles.
- El dominio valida transiciones antes de cambiar estado.
- Firestore debe reforzar estas reglas manualmente en servidor/reglas.

## Evidencia visible

- Cliente ve seguimiento por pasos.
- Admin ve último cambio o historial resumido/completo cuando el modelo lo trae disponible.
- Cada tarjeta de pedido muestra el estado actual.
- La UI compartida puede listar el historial completo del pedido cuando `historialEstados` está cargado en el modelo.
