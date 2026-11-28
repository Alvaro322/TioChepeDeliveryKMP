# Evidencia de Firestore Rules

## Archivos verificables

- Reglas: `firestore.rules`.
- Configuracion de despliegue futura: `firebase.json`.

## Capturas obligatorias

1. Reglas publicadas en Firebase Console.
2. Coleccion `usuarios`.
3. Coleccion `productos`.
4. Coleccion `pedidos`.
5. Subcoleccion `pedidos/{pedidoId}/items`.
6. Subcoleccion `pedidos/{pedidoId}/historialEstados`.

## Pruebas manuales recomendadas

- Cliente crea pedido y solo ve sus pedidos.
- Pedido guarda `metodoPago` y `observacionCliente`.
- Recepcion ve metodo de pago y observacion.
- Cocina no ve telefono, direccion ni referencia en UI.
- Repartidor toma pedido listo y queda asignado.
- Admin ve repartidor asignado y ultimos cambios.
- Historial registra la creacion y cambios de estado.

## Resultado esperado

La evidencia debe demostrar que el APK Android, Firestore y reglas publicadas coinciden con lo descrito en la documentacion.
