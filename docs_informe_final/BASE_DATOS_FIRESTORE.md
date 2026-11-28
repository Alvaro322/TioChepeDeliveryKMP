# Base de datos Firestore

## Coleccion usuarios

Ruta: `usuarios/{uid}`

Campos principales:

- `nombre`: string.
- `correo`: string.
- `telefono`: string.
- `rolVisual`: string.
- `estado`: string.
- `fechaRegistro`: timestamp servidor.

Uso: perfil de sesion y ruteo de rol.

## Coleccion productos

Ruta: `productos/{productoId}`

Campos:

- `nombre`: string.
- `descripcion`: string.
- `precioCentimos`: number.
- `categoriaId`: string.
- `disponible`: boolean.

La app Android muestra solo productos disponibles.

## Coleccion pedidos

Ruta: `pedidos/{pedidoId}`

Campos principales:

- `clienteId`: string.
- `clienteNombre`: string.
- `clienteTelefono`: string.
- `direccion`: string.
- `referencia`: string.
- `estado`: string.
- `totalCentimos`: number.
- `deliveryCentimos`: number.
- `metodoPago`: string con valores `efectivo`, `yape`, `plin`.
- `observacionCliente`: string opcional.
- `repartidorId`: string opcional.
- `repartidorNombre`: string opcional.
- `fechaAsignacion`: timestamp opcional.
- `fechaCreacion`: timestamp servidor.
- `fechaActualizacion`: timestamp servidor.

## Subcoleccion items

Ruta: `pedidos/{pedidoId}/items/{itemId}`

Campos:

- `productoId`: string.
- `nombre`: string.
- `cantidad`: number.
- `precioUnitarioCentimos`: number.
- `subtotalCentimos`: number.

Relacion: cada pedido tiene uno o mas items. El subtotal de cada item es `precioUnitarioCentimos * cantidad`.

## Subcoleccion historialEstados

Ruta: `pedidos/{pedidoId}/historialEstados/{historialId}`

Campos:

- `estadoAnterior`: string.
- `estadoNuevo`: string.
- `usuarioId`: string.
- `usuarioNombre`: string.
- `rolVisual`: string.
- `fecha`: timestamp servidor.
- `observacion`: string.

Relacion: cada pedido puede tener multiples registros de historial. Se crea un registro inicial al registrar el pedido y nuevos registros en cada cambio de estado.

## Estados permitidos

- `recibido`.
- `confirmado`.
- `en_preparacion`.
- `listo_entrega`.
- `en_camino`.
- `entregado`.
- `cancelado`.
