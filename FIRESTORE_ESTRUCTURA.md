# Estructura Firestore

## usuarios

Documento: `usuarios/{uid}`

Campos principales:

- `nombre`: string
- `correo`: string
- `telefono`: string
- `rolVisual`: `cliente`, `recepcion`, `cocina`, `repartidor`, `admin`
- `estado`: `activo`
- `fechaRegistro`: timestamp servidor

## productos

Documento: `productos/{productoId}`

Campos:

- `nombre`: string
- `descripcion`: string
- `precioCentimos`: number
- `categoriaId`: string
- `disponible`: boolean

La app Android solo lee productos disponibles.

## pedidos

Documento: `pedidos/{pedidoId}`

Campos:

- `clienteId`: string
- `clienteNombre`: string
- `clienteTelefono`: string
- `direccion`: string
- `referencia`: string
- `estado`: string
- `totalCentimos`: number
- `deliveryCentimos`: number
- `metodoPago`: `efectivo`, `yape`, `plin`
- `observacionCliente`: string
- `repartidorId`: string opcional
- `repartidorNombre`: string opcional
- `fechaAsignacion`: timestamp opcional
- `fechaCreacion`: timestamp servidor
- `fechaActualizacion`: timestamp servidor

## pedidos/{pedidoId}/items

Campos:

- `productoId`: string
- `nombre`: string
- `cantidad`: number
- `precioUnitarioCentimos`: number
- `subtotalCentimos`: number

## pedidos/{pedidoId}/historialEstados

Campos:

- `estadoAnterior`: string
- `estadoNuevo`: string
- `usuarioId`: string
- `usuarioNombre`: string
- `rolVisual`: string
- `fecha`: timestamp servidor
- `observacion`: string

## Estados permitidos

- `recibido`
- `confirmado`
- `en_preparacion`
- `listo_entrega`
- `en_camino`
- `entregado`
- `cancelado`
