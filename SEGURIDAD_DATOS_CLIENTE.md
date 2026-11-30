# Seguridad de datos del cliente

## Datos personales manejados

- Nombre del cliente.
- Correo usado para autenticación.
- Teléfono de contacto.
- Dirección de entrega.
- Referencia de entrega.
- Método de pago.
- Observación libre del cliente.
- Historial del pedido y cambios de estado.

## Finalidad

Estos datos se usan solo para operar el pedido: identificar la sesión, registrar el perfil, confirmar la solicitud, preparar productos, entregar el pedido y auditar los cambios de estado.

## Visibilidad por rol

Desde M5 teléfono, dirección y referencia se guardan en `pedidos/{id}/privado/entrega`,
no en el documento del pedido. Desde M11A el mismo documento puede tener `lat` y `lng` (punto de
entrega opcional marcado en el mapa), con las mismas reglas de lectura. Las reglas de Firestore limitan su lectura:

- Cliente: ve su perfil operativo y sus propios pedidos; los datos de entrega en el detalle del pedido.
- Recepción: ve teléfono, dirección y referencia solo mientras el pedido está "recibido" (para confirmarlo o contactar al cliente).
- Cocina: no puede leer teléfono, dirección ni referencia; solo productos, cantidades y estado.
- Repartidor: ve teléfono, dirección y referencia solo de los pedidos que tomó (`repartidorId` igual a su usuario).
- Administrador: ve resumen, productos, estados e historial; los datos de entrega solo en el detalle del pedido. No ve contraseñas ni tokens.

Pedidos antiguos (creados antes de M5) conservan los campos en el documento del pedido; la app los
oculta a cocina con `OrderVisibilityPolicy`, pero para quitarlos de Firestore hay que migrarlos.

## Protección aplicada en la app

- La UI no muestra UID, tokens, rutas internas ni errores crudos de Firebase.
- Los errores se convierten a mensajes amigables en español mediante `AppError.toUserMessage()`.
- No hay llamadas de logging técnico (`Log`, `println`, `printStackTrace`, `Timber`) en el código principal revisado.
- El cierre de sesión limpia estados visibles de módulos, carrito, dirección y referencia.
- El cliente consulta pedidos mediante el usuario autenticado de Firebase Auth en Android.
- Cocina y Admin reciben modelos de pantalla sin teléfono, dirección ni referencia.
- La observación libre se documenta como dato potencialmente sensible si el cliente escribe dirección o teléfono dentro del texto.
- Las contraseñas solo viven como estado transitorio de formulario y se limpian después de login, registro, error o cierre.

## Protección esperada con Firebase Auth

- Firebase Auth identifica al usuario real.
- Android obtiene internamente el UID y no lo pide por pantalla.
- El rol visual se lee desde `usuarios/{uid}` para navegación, pero no debe ser la única autorización real.

## Protección esperada con Firestore Rules

- El cliente solo debe leer pedidos donde `clienteId == request.auth.uid`.
- Los roles operativos deben estar validados por servidor o reglas, no por datos enviados desde la app.
- Las reglas deben impedir que el cliente cambie precios, estados o datos de otros pedidos.
- Las reglas deben impedir escritura directa en historial excepto por flujos permitidos.

## Datos que no se guardan

- Contraseñas persistidas.
- Tokens.
- Claves privadas.
- Cuentas de servicio.
- Datos internos de Firebase.

## Limitaciones actuales

- No hay custom claims implementados.
- No hay Cloud Functions para validar precios y transiciones en servidor.
- No hay App Check.
- Los datos de entrega siguen dentro del documento principal del pedido, por lo que la separación por campo depende de reglas y de la UI.

## Mejoras futuras

- Mover datos sensibles a `pedidos/{pedidoId}/datosEntrega/{docId}`.
- Usar custom claims para roles reales.
- Validar creación y cambios de estado con Cloud Functions.
- Activar App Check.
- Probar reglas con Firebase Emulator Suite.
- Definir retención y eliminación segura de pedidos antiguos.
