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
- Admin: resumen de pedidos, productos y últimos cambios.

## Riesgos al crecer

- Muchas lecturas si el volumen de pedidos crece sin paginación.
- Consultas por estado pueden requerir índices compuestos al ordenar por fecha.
- Los items e historial como subcolecciones agregan lecturas adicionales por pedido.
- Datos de entrega dentro de `pedidos` dificultan seguridad por campo para cocina.

## Índices recomendados

Revisar en Firebase Console si Firestore solicita índices para:

- `pedidos`: `clienteId ASC`, `fechaCreacion DESC`.
- `pedidos`: `estado ASC`, `fechaCreacion DESC`.
- `pedidos`: `estado ARRAY/IN`, `fechaCreacion DESC`, si se formaliza ordenamiento por múltiples estados.
- `historialEstados`: `fecha DESC`.

## Paginación futura

- Agregar límite por pantalla, por ejemplo 20 a 50 pedidos.
- Usar `startAfter` con `fechaCreacion` para paginación.
- Cargar historial completo solo cuando el usuario abra el detalle del pedido.
- Mantener en dashboard solo últimos cambios y totales necesarios.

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
