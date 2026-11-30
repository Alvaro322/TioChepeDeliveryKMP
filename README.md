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
- `pedidos/{pedidoId}/privado/entrega` (M5, telefono, direccion y referencia del cliente; M11A, `lat`/`lng` opcionales)
- `seguimiento/{pedidoId}` (M11B, ultima posicion del repartidor mientras el pedido esta `en_camino`)

Los precios y totales se guardan en centimos (`Long`). El detalle de campos esta en `FIRESTORE_ESTRUCTURA.md`.

### Reglas de seguridad (`firestore.rules`)

- `usuarios/{uid}`: cada usuario lee y edita solo su perfil; al crear o editar se valida nombre (3 a 80) y celular peruano (`^9[0-9]{8}$`); no se borra.
- `usuarios/{uid}/direcciones`: solo el dueno lee, crea, edita y elimina.
- `productos`: lectura para usuarios activos; crear, editar y eliminar solo `admin`, con campos validados (`keys().hasOnly`).
- `pedidos`: cliente lee los suyos; recepcion los `recibido`; cocina los `confirmado` y `en_preparacion`; repartidor los `listo_entrega` y los `en_camino` asignados a el; admin todos. El cliente crea el pedido con totales y `resumenItems` validados; cada rol solo aplica sus transiciones de estado; no se borran.
- `pedidos/{id}/items` e `historialEstados`: misma lectura que el pedido; no se editan ni se borran.
- `pedidos/{id}/privado/entrega`: cliente dueno, recepcion mientras esta `recibido`, repartidor asignado y admin; cocina nunca. Se crea con el pedido y no se modifica.
- `seguimiento/{pedidoId}` (M11B): escribe solo el repartidor asignado (`repartidorId == auth.uid`) con el pedido `en_camino`, con campos `lat`, `lng`, `precision`, `fechaActualizacion` (hora del servidor) y `finalizado` validados con `hasOnly`; leen solo el cliente dueno y el admin; no se borra.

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
- Dashboard de supervision administrativa con totales por agregaciones `count()`/`sum()`.
- CRUD de productos para el administrador.
- Reportes de ventas por fecha con exportacion CSV.
- Lista de pedidos del admin paginada ("Cargar mas").
- Datos de entrega del cliente separados en `privado/entrega`.
- Punto de entrega en mapa OpenStreetMap y "Como llegar" para el repartidor (M11A).
- Seguimiento en vivo del repartidor para el cliente con "Ver en el mapa" (M11B).
- Avisos in-app al actualizar y detectar cambios.

## Novedades M1 a M11B

- M1 - Bandejas con actualizacion automatica: Recepcion, Cocina, Repartidor y "Mis pedidos" escuchan Firestore con listeners mientras la pantalla esta abierta.
- M2 - CRUD de productos: el admin crea, edita, elimina y marca disponibilidad; el precio se escribe en soles y se guarda en centimos (minimo S/ 1.00). Las reglas solo permiten escribir a `admin`.
- M3 - Reportes por fecha: el admin elige un rango (hoy, ultimos 7 dias, este mes o personalizado), ve ventas entregadas, ticket promedio, pedidos por estado, ventas por metodo de pago y productos mas vendidos, y comparte el reporte como CSV.
- M4 - Rendimiento: las listas solo leen el documento del pedido (`resumenItems`, `cantidadItems`); items e historial se cargan al abrir "Ver detalle". Lista admin paginada de 30 en 30.
- M5 - Privacidad de entrega: telefono, direccion y referencia pasan a `pedidos/{id}/privado/entrega`; cocina no los lee y el repartidor los ve solo despues de tomar el pedido.
- M7 - Perfil y direcciones: "Mi perfil" para editar nombre y celular, direcciones guardadas en `usuarios/{uid}/direcciones` y pantalla "Completa tu perfil" cuando el registro se interrumpio.
- M9 - Refactor: `App.kt` dividido en ensamblaje, efectos y navegacion; bandejas de Recepcion, Cocina y Repartidor comparten `BandejaPedidosStateHolder`; conversion de centimos unificada en `FirestoreCentimos.kt`.
- M11A - Ubicacion de entrega: el cliente marca el punto en un mapa OpenStreetMap (osmdroid) o usa su ubicacion actual (permiso en tiempo de ejecucion; si lo niega, basta la direccion escrita). `lat`/`lng` se guardan en `privado/entrega` y las reglas validan el rango. El repartidor, con el pedido `en_camino`, ve el pin del cliente y su posicion, y "Como llegar" abre la app de mapas. Atribucion "© OpenStreetMap contributors" en el mapa.
- M11B - Seguimiento en vivo: mientras un pedido esta `en_camino`, la app del repartidor envia su ubicacion a `seguimiento/{pedidoId}` cada 10 s o al moverse 30 m, con un servicio en primer plano y la notificacion visible "Compartiendo ubicacion del reparto". La ubicacion solo se comparte durante el reparto: al marcar `entregado` o al cerrar sesion se deja de enviar y el seguimiento queda `finalizado`. No se pide ubicacion en segundo plano (`ACCESS_BACKGROUND_LOCATION`). El cliente, en "Mis pedidos", toca "Ver en el mapa" y ve su pin y el del repartidor moviendose (listener Firestore), la distancia en linea recta y "Actualizado hace X s"; si la ultima posicion tiene mas de 2 minutos muestra "Ubicacion no disponible por el momento".

## Funcionalidades parciales o futuras

- Firebase iOS real pendiente.
- Publicacion manual y prueba de `firestore.rules` pendiente en Firebase Console.
- Roles endurecidos con custom claims pendiente.
- App Check pendiente.
- Gestion de usuarios internos pendiente.
- Exportacion PDF/Excel pendiente (los reportes se exportan en CSV).
- Release firmado pendiente.

## Trabajo futuro

Quedaron fuera de esta entrega (las dos primeras requieren el plan Blaze, pago por uso, de Firebase):

- Validacion de totales con Cloud Functions: recalcular en el servidor precios, delivery y total del pedido contra `productos`, y hacer las transiciones de estado e historial como una sola operacion de confianza. Hoy `firestore.rules` valida tipos y la aritmetica por linea, pero no compara contra el precio real del producto.
- Notificaciones push con FCM: avisar al cliente y al personal de cambios de estado aunque la app este cerrada (requiere Cloud Functions para enviarlas). Hoy solo hay avisos in-app mientras la pantalla esta abierta.
- Optimizacion de rutas con varias entregas: ordenar las paradas cuando un repartidor lleva varios pedidos a la vez. Hoy cada pedido muestra su punto en el mapa y "Como llegar" abre la ruta a un solo destino.

## Seguimiento de pedidos

Desde M1, en Android las bandejas de Recepcion, Cocina, Repartidor y "Mis pedidos" del cliente escuchan Firestore con `addSnapshotListener` (via `callbackFlow`) mientras la pantalla esta abierta; el listener se cierra al cambiar de modulo o cerrar sesion. Los avisos in-app se muestran cuando llega un pedido nuevo o cambia un estado. El catalogo, el panel admin y los reportes siguen con actualizacion al refrescar. Desde M11B el unico servicio es el de seguimiento del repartidor: corre en primer plano, con notificacion visible, solo mientras tiene pedidos `en_camino`. No hay WorkManager, ubicacion en segundo plano ni push notifications.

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
