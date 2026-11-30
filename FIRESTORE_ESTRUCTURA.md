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

Desde M7 `firestore.rules` exige al crear y al actualizar el perfil un `nombre` de 3 a 80 caracteres y un `telefono` celular peruano (`^9[0-9]{8}$`: 9 digitos, empieza con 9). El cliente edita su nombre y telefono desde "Mi perfil". Si la cuenta de Firebase Auth existe pero falta `usuarios/{uid}` (registro interrumpido), al iniciar sesion la app no cierra la sesion: muestra "Completa tu perfil" y crea el documento con `rolVisual = "cliente"`.

### usuarios/{uid}/direcciones

Documento: `usuarios/{uid}/direcciones/{direccionId}` (M7)

- `alias`: string (1 a 40)
- `direccion`: string (1 a 300)
- `referencia`: string (0 a 300)
- `fechaCreacion`: timestamp servidor (no cambia al editar)
- `fechaActualizacion`: timestamp servidor

Solo el dueno (`uid == request.auth.uid`) puede leer, crear, editar y eliminar sus direcciones. Al confirmar un pedido el cliente elige una direccion guardada o escribe una nueva; la direccion elegida se copia a `pedidos/{id}/privado/entrega` (M5), asi que cambiarla despues no altera pedidos anteriores.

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
- `estado`: string
- `totalCentimos`: number
- `deliveryCentimos`: number
- `metodoPago`: `efectivo`, `yape`, `plin`
- `observacionCliente`: string
- `resumenItems`: string (M4) – resumen para las tarjetas, ej. "2x Pollo 1/4, 1x Gaseosa" (1 a 300 caracteres).
  Pedidos antiguos no lo tienen.
- `cantidadItems`: number (M4) – suma de cantidades. Pedidos antiguos no lo tienen.
- `repartidorId`: string opcional
- `repartidorNombre`: string opcional
- `fechaAsignacion`: timestamp opcional
- `fechaCreacion`: timestamp servidor
- `fechaActualizacion`: timestamp servidor

Desde M5 el documento del pedido ya no guarda `clienteTelefono`, `direccion` ni `referencia`
(ver `pedidos/{pedidoId}/privado/entrega`). Los pedidos creados antes de M5 todavia los tienen
y la app los usa como respaldo cuando no existe el subdocumento.

Consulta de reportes del admin (M3): lectura única, sin listener, filtrada en Firestore:

```
pedidos where fechaCreacion >= desde and fechaCreacion < hasta orderBy fechaCreacion desc
```

- Usa el índice automático de campo único de `fechaCreacion`; **no requiere índice compuesto**.
- Si en el futuro se filtra además por `estado` en el servidor, crear el índice compuesto
  `pedidos`: `estado` ASC + `fechaCreacion` DESC.
- Las reglas ya permiten al rol `admin` leer `pedidos`, `items` e `historialEstados`.
- Los pedidos sin `fechaCreacion` (timestamp pendiente) no aparecen en el reporte.

Lista paginada del admin (M4):

```
pedidos orderBy fechaCreacion desc, __name__ desc limit 30 [startAfter(fecha, id)]
```

- Índice automático de campo único; no requiere índice compuesto.
- Totales del dashboard con agregaciones `count()` / `sum(totalCentimos)` sobre `pedidos`.

## pedidos/{pedidoId}/privado/entrega (M5)

Datos sensibles del cliente, separados del pedido para que cocina no los lea.
Se crea en el mismo batch que el pedido, sus items y el historial inicial; no se modifica ni se borra.

Campos:

- `clienteTelefono`: string (hasta 30 caracteres; se toma del perfil del cliente)
- `direccion`: string (1 a 300 caracteres)
- `referencia`: string (hasta 300 caracteres)
- `lat`, `lng`: number, opcionales (M11A). Vienen los dos o ninguno; `lat` entre -90 y 90 y `lng` entre -180 y 180 (`validDeliveryLocation`).

Lectura (`firestore.rules`, `canReadDelivery`):

- cliente dueño del pedido;
- recepción solo mientras el pedido está `recibido`;
- repartidor solo si `repartidorId == auth.uid` (después de tomar el pedido);
- admin;
- cocina nunca.

La app lo lee en las listas de recepción y repartidor (con caché en memoria, porque no cambia) y
en el detalle del pedido para cliente y admin. Si no existe (pedido antiguo) usa los campos viejos del pedido.

## seguimiento/{pedidoId} (M11B)

Ultima posicion del repartidor para un pedido en camino. El id del documento es el id del pedido.
La ubicacion solo se comparte durante el reparto: el documento se escribe mientras el pedido esta
`en_camino` y queda con `finalizado = true` al entregar o al cerrar sesion (no se borra).

Campos (`validTrackingData`, `keys().hasOnly`):

- `lat`: number entre -90 y 90
- `lng`: number entre -180 y 180
- `precision`: number en metros (0 a 10000)
- `fechaActualizacion`: timestamp del servidor (`request.time`)
- `finalizado`: bool

Escritura (`canWriteTracking`): solo un repartidor activo con `repartidorId == auth.uid` y el pedido
`en_camino`. La app envia cada 10 s o al moverse 30 m desde un servicio en primer plano.

Lectura (`canReadTracking`): cliente dueño del pedido y admin. Recepcion, cocina y otros repartidores no.
El cliente lo escucha con `addSnapshotListener` mientras tiene abierto "Ver en el mapa"; si la ultima
posicion tiene mas de 2 minutos la app muestra "Ubicacion no disponible por el momento".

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
