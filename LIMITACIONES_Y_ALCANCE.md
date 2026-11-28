# Limitaciones y alcance

## Alcance defendible

La entrega es una aplicacion Android academica funcional. Usa Firebase Authentication y Cloud Firestore como backend serverless. La UI principal esta compartida con Compose Multiplatform y el dominio vive en commonMain.

## iOS

iOS existe como estructura KMP y Compose. No se valido con Firebase Apple y no debe presentarse como funcional. Para completarlo se necesita macOS, Xcode, Firebase Apple SDK y pruebas en simulador o dispositivo.

## Administrador

El rol admin muestra un dashboard de supervision: conteos, ventas entregadas, productos disponibles, pedidos recientes y ultimos cambios. No crea productos, no edita usuarios internos y no exporta reportes.

## Seguimiento

Desde M1 las bandejas de pedidos usan listeners Firestore en Android (`addSnapshotListener`) y avisos in-app. iOS sigue con repositorios fake. El catalogo y el panel admin usan actualizacion al refrescar.

## Seguridad

`firestore.rules` protege acceso basico por sesion, rol y estado. Para produccion se recomienda mover validaciones criticas a Cloud Functions, usar custom claims, activar App Check y probar reglas con Firebase Emulator Suite.
