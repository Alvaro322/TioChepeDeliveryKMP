# Escalabilidad Firestore

## Estructura actual

- `usuarios/{uid}`: perfil, teléfono, estado y rol visual.
- `productos/{productoId}`: catálogo con precio en céntimos y disponibilidad.
- `pedidos/{pedidoId}`: datos principales del pedido.
- `pedidos/{pedidoId}/items/{itemId}`: items del pedido.
- `pedidos/{pedidoId}/historialEstados/{historialId}`: auditoría de estados.

## Consultas actuales

- Cliente: pedidos filtrados por `clienteId` del usuario autenticado.
- Recepción: pedidos con `estado = recibido`.
- Cocina: pedidos con `estado in [confirmado, en_preparacion]`.
- Repartidor: pedidos con `estado in [listo_entrega, en_camino]`.
- Admin: totales con agregaciones (`count()` y `sum(totalCentimos)`) y lista paginada
  `orderBy(fechaCreacion desc).limit(30)` con botón "Cargar más" (`startAfter`).
- Todas las listas leen **solo el documento del pedido** (1 lectura por pedido). Los productos de la
  tarjeta salen de `resumenItems`; items e historial se leen únicamente al tocar "Ver detalle".

## Riesgos al crecer

- Las bandejas por rol (recepción, cocina, repartidor, cliente) aún no tienen límite; solo crecen con
  los pedidos activos de cada estado, no con el histórico.
- Consultas por estado pueden requerir índices compuestos al ordenar por fecha.
- Items e historial siguen siendo subcolecciones, pero desde M4 no se leen en las listas
  (antes eran 2 consultas extra por pedido, en secuencia).
- Datos de entrega dentro de `pedidos` dificultan seguridad por campo para cocina.

## Índices recomendados

Revisar en Firebase Console si Firestore solicita índices para:

- `pedidos`: `clienteId ASC`, `fechaCreacion DESC`.
- `pedidos`: `estado ASC`, `fechaCreacion DESC`.
- `pedidos`: `estado ARRAY/IN`, `fechaCreacion DESC`, si se formaliza ordenamiento por múltiples estados.
- `historialEstados`: `fecha DESC`.

## Rendimiento implementado (M4)

- `resumenItems` (ej. "2x Pollo 1/4, 1x Gaseosa", máx. 300 caracteres) y `cantidadItems` se guardan
  en el pedido al crearlo; `firestore.rules` (`validOrderCreate`) los exige y valida.
- Pedidos antiguos sin `resumenItems` se muestran igual: la tarjeta indica "Abre el detalle para ver
  los productos" y el total sale de `totalCentimos`.
- Detalle: 1 lectura del pedido + items + historial en paralelo, solo al abrirlo.
- Admin: `orderBy(fechaCreacion desc, __name__ desc).limit(30)` + `startAfter(fecha, id)`; usa el índice
  automático de campo único, sin índice compuesto.
- Dashboard admin: `count()` total, `count()` por estado y `sum(totalCentimos)` de entregados
  (se cobra 1 lectura por cada 1000 entradas de índice).
- Reporte por fechas (M3): sigue leyendo items (los necesita para el top de productos), ahora en
  paralelo y sin historial.

## Paginación futura

- Agregar límite a las bandejas por rol si el volumen de pedidos activos crece.

## Separación futura de datos sensibles

Propuesta sin implementar todavía:

`pedidos/{pedidoId}/datosEntrega/{docId}`

Campos:

- `telefono`
- `direccion`
- `referencia`

Beneficio: Cocina podría leer `pedidos` e `items` sin tener acceso al documento de datos de entrega a nivel de reglas.

## Mejoras futuras recomendadas

- Cloud Functions para validar precios, totales y transiciones.
- Custom claims para roles reales.
- App Check para reducir abuso desde clientes no autorizados.
- Firebase Emulator Suite para pruebas negativas de reglas.
- Exportación o archivado de pedidos antiguos.
