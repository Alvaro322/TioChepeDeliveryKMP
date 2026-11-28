# Publicacion manual de Firestore Rules

No se publican reglas automaticamente desde esta tarea. El archivo local a copiar es:

`firestore.rules`

`firebase.json` existe y apunta a ese archivo para una publicacion futura controlada.

## Pasos manuales

1. Abrir Firebase Console.
2. Entrar al proyecto de Tio Chepe Delivery.
3. Ir a Firestore Database.
4. Abrir la pestaña Rules.
5. Copiar el contenido completo de `firestore.rules`.
6. Revisar llaves, comillas y funciones auxiliares.
7. Publicar manualmente.
8. Tomar captura de la publicacion.
9. Probar el flujo por roles en el emulador Android.

## Que validan las reglas locales

- `request.auth != null`.
- Usuario activo.
- `rolVisual` dentro de `cliente`, `recepcion`, `cocina`, `repartidor`, `admin`.
- Cliente lee sus propios pedidos.
- Recepcion lee pedidos recibidos.
- Cocina lee confirmados y en preparacion.
- Repartidor lee listos y sus pedidos en camino.
- Admin lee para dashboard.
- No hay deletes.
- No hay updates arbitrarios.
- `metodoPago` solo admite `efectivo`, `yape` o `plin`.
- `observacionCliente` debe ser string.
- Repartidor no sobrescribe una asignacion ajena.
- Usuario no cambia su rol ni perfil ajeno.

## Limitacion honesta

Para maxima seguridad futura se recomiendan Cloud Functions, custom claims, App Check y pruebas con Firebase Emulator Suite.
