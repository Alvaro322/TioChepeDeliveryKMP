# Limitaciones y alcance

## Alcance defendible

La entrega es una aplicacion Android academica funcional. Usa Firebase Authentication y Cloud Firestore como backend serverless. La UI principal esta compartida con Compose Multiplatform y el dominio vive en commonMain.

## iOS

iOS existe como estructura KMP y Compose. No se valido con Firebase Apple y no debe presentarse como funcional. Para completarlo se necesita macOS, Xcode, Firebase Apple SDK y pruebas en simulador o dispositivo.

## Administrador

El rol admin muestra un dashboard de supervision: conteos, ventas entregadas, productos disponibles, pedidos recientes (paginados) y ultimos cambios. Desde M2 crea, edita y elimina productos, y desde M3 consulta reportes por fecha y los exporta en CSV. No edita usuarios internos ni exporta PDF/Excel.

## Seguimiento

Desde M1 las bandejas de pedidos usan listeners Firestore en Android (`addSnapshotListener`) y avisos in-app. iOS sigue con repositorios fake. El catalogo, el panel admin y los reportes usan actualizacion al refrescar.

## Seguridad

`firestore.rules` protege acceso basico por sesion, rol y estado. Para produccion se recomienda mover validaciones criticas a Cloud Functions, usar custom claims, activar App Check y probar reglas con Firebase Emulator Suite.

## Privacidad de entrega

Desde M5 telefono, direccion y referencia del cliente estan en `pedidos/{id}/privado/entrega`. Cocina no los lee y el repartidor los ve solo despues de tomar el pedido. Los pedidos creados antes de M5 conservan esos campos en el documento principal.

## Ubicacion de entrega (M11A)

El cliente puede marcar el punto de entrega en un mapa OpenStreetMap (osmdroid) o con "Usar mi ubicacion actual" (FusedLocationProviderClient). Es opcional: si niega el permiso, el pedido se registra con la direccion escrita. El repartidor ve el mapa con el pin del cliente y su posicion cuando el pedido esta `en_camino`, y "Como llegar" abre la app de mapas del telefono. No se usa Google Maps SDK ni APIs de pago. En iOS solo se muestra un aviso. Los mosaicos de OpenStreetMap requieren internet y su politica de uso no permite uso intensivo; para produccion conviene un proveedor de mosaicos propio.

## Seguimiento en vivo (M11B)

La ubicacion del repartidor solo se comparte durante el reparto: mientras el pedido esta `en_camino`, con un servicio en primer plano y la notificacion visible "Compartiendo ubicacion del reparto". Al marcar `entregado` o cerrar sesion se deja de enviar y `seguimiento/{pedidoId}` queda `finalizado`. No se usa `ACCESS_BACKGROUND_LOCATION`: si el sistema cierra la app el servicio no se reinicia solo, y el cliente ve "Ubicacion no disponible por el momento" cuando la ultima posicion pasa de 2 minutos. "Actualizado hace X s" compara la hora del servidor con el reloj del telefono del cliente, asi que puede variar unos segundos. En iOS no se comparte ni se muestra el mapa.

## Trabajo futuro

Quedaron fuera de esta entrega porque requieren el plan Blaze (pago por uso) de Firebase:

- Validacion de totales con Cloud Functions: recalcular en el servidor precios, delivery y total contra `productos`, y aplicar cambio de estado e historial como una sola operacion de confianza. Hoy `firestore.rules` valida tipos y la aritmetica por linea, pero no el precio real del producto.
- Notificaciones push con FCM: avisos de cambio de estado con la app cerrada (el envio requiere Cloud Functions). Hoy solo hay avisos in-app mientras la pantalla esta abierta.
