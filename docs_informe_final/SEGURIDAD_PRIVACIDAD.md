# Seguridad y privacidad

## Firebase Authentication

Android usa Firebase Authentication para login, registro de cliente y recuperacion de contrasena. La app no guarda contrasenas, tokens ni claves privadas en codigo.

## Roles

Los roles usados por la app son:

- `cliente`.
- `recepcion`.
- `cocina`.
- `repartidor`.
- `admin`.

El rol visual se lee desde `usuarios/{uid}`. Para produccion se recomienda reforzarlo con custom claims.

## firestore.rules

El archivo `firestore.rules` existe en la raiz del proyecto y `firebase.json` apunta a el. Las reglas locales validan:

- Usuario autenticado.
- Usuario activo.
- Rol permitido.
- Lecturas por rol.
- Transiciones validas.
- No deletes.
- No updates arbitrarios.
- Metodo de pago permitido.
- Asignacion de repartidor sin sobrescritura ajena.

Las reglas deben publicarse manualmente en Firebase Console.

## Cocina sin datos sensibles

La UI de cocina no muestra telefono, direccion ni referencia. Evidencia:

- `OrderVisibilityPolicy.kt`.
- `ScreenMappers.kt`.
- `CocinaScreen.kt`.
- Pruebas en `P8SecurityAndDesignTest.kt` y `P11FinalIntegrationTest.kt`.

## Cliente solo sus pedidos

El repositorio Android consulta pedidos propios por `clienteId`. Las reglas tambien limitan lectura de cliente a su `request.auth.uid`.

Evidencia:

- `AndroidFirestoreOrderRepository.observeMyOrders`.
- `firestore.rules`.
- Pruebas de cliente en `P8SecurityAndDesignTest.kt` y `P11FinalIntegrationTest.kt`.

## Repartidor con datos de entrega

El repartidor ve datos necesarios para entregar. Al marcar en camino se guarda:

- `repartidorId`.
- `repartidorNombre`.
- `fechaAsignacion`.

Evidencia:

- `RepartidorScreen.kt`.
- `AndroidFirestoreOrderRepository.changeStatus`.
- `firestore.rules`.
- `P10OrderPersistenceAndDriverTest.kt`.

## Permisos Android

`AndroidManifest.xml` no declara permisos sensibles como camara, ubicacion, contactos, microfono, sensores, almacenamiento o notificaciones. Tampoco declara servicios o receptores en segundo plano.

## Limitaciones futuras

- Cloud Functions para validar precios, totales y transiciones del lado servidor.
- Custom claims para roles fuertes.
- Firebase App Check para reducir abuso.
- Firebase Emulator Suite para pruebas negativas de reglas.
- Separar datos sensibles en documentos de acceso mas fino si se requiere seguridad de campo estricta.
