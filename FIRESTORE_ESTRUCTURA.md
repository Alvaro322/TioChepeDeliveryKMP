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
- `fechaCreacion`: timestamp servidor (productos creados desde la app)
- `fechaActualizacion`: timestamp servidor (productos creados o editados desde la app)

El cliente solo lee productos disponibles. Desde M2 el rol `admin` lista todos los productos y puede crear, editar, cambiar `disponible` y eliminar; `firestore.rules` solo permite escribir a `hasRole("admin")` y valida campos con `keys().hasOnly`. El precio se escribe en soles en el formulario y se guarda en centimos (minimo S/ 1.00).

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
