# Matriz de seguridad por roles

| Dato / Acción | Cliente | Recepción | Cocina | Repartidor | Administrador |
|---|---|---|---|---|---|
| Ver catálogo | Sí | Sí | Sí | Sí | Sí |
| Crear pedido | Solo propio | No | No | No | No |
| Ver teléfono | Solo propio | Sí, para confirmar | No | Sí, para entrega | No en dashboard |
| Ver dirección | Solo propia | Sí, para confirmar | No | Sí, para entrega | No en dashboard |
| Ver referencia | Solo propia | Sí, para confirmar | No | Sí, para entrega | No en dashboard |
| Ver items del pedido | Solo propios | Sí | Sí | Sí | Sí |
| Confirmar pedido | No | Sí, si está recibido | No | No | No desde flujo actual |
| Cancelar pedido | No | Sí, si está recibido | No | No | No desde flujo actual |
| Iniciar preparación | No | No | Sí, si está confirmado | No | No desde flujo actual |
| Marcar listo | No | No | Sí, si está en preparación | No | No desde flujo actual |
| Marcar en camino | No | No | No | Sí, si está listo | No desde flujo actual |
| Marcar entregado | No | No | No | Sí, si está en camino | No desde flujo actual |
| Ver dashboard | No | No | No | No | Sí |
| Compartir ubicación en vivo (M11B) | No | No | No | Sí, solo pedidos asignados en camino | No |
| Ver ubicación del repartidor (M11B) | Solo pedido propio en camino | No | No | No (escribe la suya) | Sí |
| Ver historial | Propio | Pedidos recibidos | Pedidos de cocina sin datos de entrega | Pedidos de reparto | Resumen o último cambio |

## Nota de autorización

La app usa `rolVisual` para navegación y presentación. Para producción, la autorización fuerte debe vivir en Firestore Rules, custom claims o Cloud Functions, no solo en la interfaz.
