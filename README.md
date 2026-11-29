# Tio Chepe Delivery KMP

Aplicacion movil para gestion de pedidos de Tio Chepe Delivery. El proyecto usa Kotlin Multiplatform y Compose Multiplatform con Android funcional conectado a Firebase Authentication y Cloud Firestore. iOS queda incluido por estructura KMP, pendiente de integracion Firebase Apple y validacion en macOS.

## Problema que resuelve

El negocio necesita ordenar el flujo de pedidos entre cliente, recepcion, cocina, repartidor y administrador. La app permite registrar pedidos, avanzar estados, consultar historial y supervisar ventas entregadas sin depender solo de mensajes manuales.

## Roles

- Cliente: registro, login, catalogo, carrito, metodo de pago, observacion, pedido e historial.
- Recepcion: pedidos recibidos, confirmacion y cancelacion.
- Cocina: pedidos confirmados o en preparacion, avance a listo para entrega.
- Repartidor: toma pedidos listos, queda asignado y marca entregado.
- Administrador: dashboard de supervision con conteos, ventas entregadas, productos disponibles, pedidos recientes y ultimos cambios, y seccion Productos para crear, editar, eliminar y marcar disponibilidad (precio escrito en soles, guardado en centimos).

## Stack real

- Kotlin Multiplatform.
- Compose Multiplatform.
- Coroutines y StateFlow.
- Firebase Authentication Android.
- Cloud Firestore Android.
- Repositorios fake para pruebas.
- Gradle Kotlin DSL.

No se implemento una API HTTP propia. Firebase actua como backend serverless para la version Android.

## Arquitectura

`Compose UI -> StateHolder -> UseCase -> Repository -> DataSource`

Las interfaces de repositorio viven en `shared/src/commonMain`. Las implementaciones Firebase reales viven solo en `shared/src/androidMain`. La UI compartida no accede directamente a Firebase ni a datos mutables.

## Flujo principal

El flujo inicia en login. Tras autenticar, la app abre el modulo correspondiente al rol del usuario: Cliente, Recepcion, Cocina, Repartidor o Administrador. El flujo real no depende del selector antiguo de modulos.

## Firestore

Colecciones usadas:

- `usuarios`
- `usuarios/{uid}/direcciones` (M7, solo el dueno)
- `productos`
- `pedidos`
- `pedidos/{pedidoId}/items`
- `pedidos/{pedidoId}/historialEstados`

El archivo `firestore.rules` esta en la raiz del proyecto y `firebase.json` apunta a ese archivo para publicacion manual futura. Las reglas no se publican automaticamente desde este repositorio.

## Funcionalidades implementadas en Android

- Login por roles.
- Registro de cliente (celular peruano: 9 digitos, empieza con 9).
- Completar perfil si el registro se interrumpio (cuenta Auth sin documento en `usuarios`).
- "Mi perfil" del cliente: editar nombre y telefono, y direcciones guardadas para elegir al confirmar pedido.
- Recuperacion de contrasena.
- Catalogo desde Firestore.
- Carrito local.
- Pedido real en Firestore.
- `metodoPago` con valores `efectivo`, `yape` o `plin`.
- `observacionCliente` opcional.
- Flujo de estados: recibido, confirmado, en_preparacion, listo_entrega, en_camino, entregado y cancelado.
- Historial de estados por pedido.
- Asignacion minima de repartidor al marcar en camino.
- Dashboard de supervision administrativa.
- Avisos in-app al actualizar y detectar cambios.

## Funcionalidades parciales o futuras

- Firebase iOS real pendiente.
- Publicacion manual y prueba de `firestore.rules` pendiente en Firebase Console.
- Validacion fuerte de precios y transiciones con Cloud Functions pendiente.
- Roles endurecidos con custom claims pendiente.
- App Check pendiente.
- Gestion de usuarios internos pendiente.
- Reportes por fecha y exportacion PDF/Excel pendientes.
- Release firmado pendiente.

## Seguimiento de pedidos

Desde M1, en Android las bandejas de Recepcion, Cocina, Repartidor y "Mis pedidos" del cliente escuchan Firestore con `addSnapshotListener` (via `callbackFlow`) mientras la pantalla esta abierta; el listener se cierra al cambiar de modulo o cerrar sesion. Los avisos in-app se muestran cuando llega un pedido nuevo o cambia un estado. El catalogo y el panel admin siguen con actualizacion al refrescar. No hay servicios en segundo plano, WorkManager ni push notifications.

## Instalacion Android

1. Abrir el proyecto en Android Studio.
2. Confirmar que la configuracion Firebase Android local existe sin publicarla.
3. Publicar manualmente `firestore.rules` desde Firebase Console si corresponde.
4. Ejecutar `.\gradlew.bat :androidApp:assembleDebug`.
5. Instalar el APK debug generado en `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

## Pruebas

Comandos de validacion usados:

```powershell
.\gradlew.bat :shared:testAndroidHostTest
.\gradlew.bat :shared:compileCommonMainKotlinMetadata
.\gradlew.bat :androidApp:assembleDebug
```

## Release candidate

Version sugerida para entrega academica: `v1.0.0-rc1`.

La entrega actual es APK debug academico. Un release firmado requiere keystore protegido y procedimiento separado.

## Uso de IA

Se uso asistencia de IA para apoyo de implementacion, documentacion y auditoria. La evidencia defendible debe basarse en codigo, APK, reglas, base de datos, pruebas y video ejecutado.
