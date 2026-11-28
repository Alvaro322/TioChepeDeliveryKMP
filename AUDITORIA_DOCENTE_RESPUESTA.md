# Auditoria docente - respuesta P12

## A. Identificacion del equipo

Proyecto: Tio Chepe Delivery KMP.

Plataforma evaluable en esta entrega: Android.

Version candidata: `v1.0.0-rc1`.

## B. Resumen ejecutivo

La aplicacion Android funciona con Firebase Authentication y Cloud Firestore. Permite registrar clientes, iniciar sesion por roles, consultar productos, crear pedidos, avanzar estados, guardar historial, guardar metodo de pago, guardar observacion del cliente y asignar repartidor al tomar un pedido.

iOS existe por la estructura Kotlin Multiplatform, pero no esta validado con Firebase Apple. No debe presentarse como funcional en esta entrega.

## C. Matriz de trazabilidad problema-solucion

| Necesidad | Solucion actual | Estado |
|---|---|---|
| Cliente registra pedido | Catalogo, carrito, metodo de pago, observacion y pedido en Firestore | Implementada en Android |
| Recepcion controla pedidos nuevos | Lista pedidos recibidos y confirma o cancela | Implementada en Android |
| Cocina conoce pedidos a preparar | Lista confirmados y en preparacion | Implementada en Android |
| Repartidor entrega pedidos | Toma pedido listo, queda asignado y marca entregado | Implementada en Android |
| Administrador supervisa operacion | Dashboard de conteos, ventas entregadas, productos y ultimos cambios | Parcial |
| Seguimiento de estados | Historial y actualizacion al refrescar | Parcial |
| Seguridad de datos | Reglas Firestore locales y ocultamiento de datos por rol en UI | Parcial |
| iOS | Estructura KMP y Compose | Pendiente futuro |
| Cloud Functions, custom claims, App Check | No implementados | Pendiente futuro |

## D. Auditoria tecnica detallada

- UI principal: Compose Multiplatform en `shared/src/commonMain`.
- Estado observable: StateFlow en StateHolders por modulo.
- Dominio: modelos inmutables y casos de uso comunes.
- Datos: interfaces comunes y Firebase Android en `shared/src/androidMain`.
- Firebase: Authentication para sesion y Firestore para usuarios, productos, pedidos, items e historial.
- Reglas: `firestore.rules` existe y `firebase.json` apunta a ese archivo.
- Validacion: pruebas host Android, compilacion metadata commonMain y APK debug Android.

## E. Hallazgos corregidos

| Hallazgo | Correccion |
|---|---|
| Falta de reglas verificables | Se mantiene `firestore.rules` y se agrega `firebase.json` |
| Seguimiento confundible con observacion continua | Se documenta como actualizacion al refrescar |
| Metodo de pago no defendible | Se documentan y prueban `efectivo`, `yape`, `plin` |
| Asignacion de repartidor pendiente | Implementada al pasar a `en_camino` |
| Admin sobredimensionado | Se describe como dashboard de supervision |
| iOS sobredimensionable | Se declara pendiente de Firebase Apple y macOS |
| APK confundible con produccion | Se declara APK debug academico |

## F. Limitaciones honestas

- Reglas locales deben publicarse manualmente en Firebase Console.
- Las reglas deben validarse con Firebase Emulator Suite antes de produccion.
- Cloud Functions son recomendables para validar totales, precios y transiciones con mayor fuerza.
- Custom claims son recomendables para endurecer roles.
- App Check es recomendable para reducir abuso.
- iOS requiere macOS, Xcode y Firebase Apple SDK.
- El admin no crea productos ni gestiona usuarios internos.

## G. Dictamen defendible

El proyecto es defendible como aplicacion Android academica funcional con Firebase serverless, arquitectura KMP/Compose compartida y flujo real por roles. No es defendible como producto Apple listo ni como sistema de produccion con seguridad completa; esas partes quedan declaradas como trabajo futuro.
