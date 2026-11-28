# Checklist de evidencias

Tomar capturas claras, sin mostrar contraseñas, tokens, claves ni datos privados innecesarios.

## App Android

- [ ] Login.
- [ ] Registro.
- [ ] Catálogo.
- [ ] Carrito.
- [ ] Pedido creado.
- [ ] Recepción.
- [ ] Cocina.
- [ ] Repartidor.
- [ ] Admin.
- [ ] Historial de estados en la app.
- [ ] Cierre de sesión.
- [ ] Restauración de sesión.
- [ ] Mensaje de error amigable.
- [ ] Catálogo vacío, si se puede simular sin afectar la sustentación principal.
- [ ] Pedidos vacíos por rol, si se puede simular sin afectar la sustentación principal.

## Firebase Console

- [ ] Firestore `usuarios`.
- [ ] Firestore `productos`.
- [ ] Firestore `pedidos`.
- [ ] Firestore `pedidos/{pedidoId}/items`.
- [ ] Firestore `pedidos/{pedidoId}/historialEstados`.

## Compilación

- [ ] Evidencia de pruebas comunes Android host.
- [ ] Evidencia de compilación `assembleDebug`.
- [ ] Evidencia del APK debug generado.
