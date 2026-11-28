# QA Android Final

Checklist manual para validar el cierre Android antes de iniciar P7-B iOS real.

## Preparacion

- [ ] Instalar el APK debug generado por `:androidApp:assembleDebug`.
- [ ] Confirmar conexion a internet.
- [ ] Confirmar que Firebase Auth y Firestore estan disponibles.
- [ ] Usar cuentas reales de prueba para admin, recepcion, cocina, repartidor y cliente.

## Autenticacion y sesion

- [ ] Login admin: entra directo al modulo Administrador.
- [ ] Login recepcion: entra directo al modulo Recepcion.
- [ ] Login cocina: entra directo al modulo Cocina.
- [ ] Login repartidor: entra directo al modulo Repartidor.
- [ ] Registro cliente: crea cuenta, crea perfil `usuarios/{uid}` y abre Cliente.
- [ ] Recuperacion contrasena: valida correo, muestra Loading y mensaje controlado.
- [ ] Cierre de sesion: vuelve al login y limpia datos sensibles de pantalla.
- [ ] Restauracion de sesion: al reabrir la app mantiene o restaura la sesion esperada.

## Cliente

- [ ] Cliente ve catalogo con productos disponibles.
- [ ] El catalogo muestra precios correctos: `S/ 15.00`, `S/ 28.00`, `S/ 8.00`.
- [ ] Cliente agrega varios productos y permanece en Catalogo.
- [ ] El mensaje al agregar dice `Producto agregado al carrito`.
- [ ] La pestana Carrito muestra contador correcto.
- [ ] Cliente revisa carrito con cantidad, precio unitario, subtotal, delivery y total final.
- [ ] Carrito vacio muestra `Tu carrito esta vacio.`
- [ ] Cliente registra pedido con direccion obligatoria.
- [ ] Doble clic en registrar pedido no duplica pedidos.
- [ ] Despues de registrar pedido se limpia carrito y formulario.
- [ ] El mensaje `Pedido registrado correctamente.` solo aparece despues del registro real.
- [ ] Cliente ve seguimiento visual del pedido.
- [ ] Historial de estados aparece cuando existe ultimo cambio.

## Recepcion

- [ ] Recepcion lista solo pedidos recibidos.
- [ ] Recepcion confirma un pedido recibido.
- [ ] Recepcion cancela un pedido recibido.
- [ ] Recepcion muestra `No hay pedidos recibidos.` cuando no hay pendientes.
- [ ] Botones quedan deshabilitados durante operaciones.

## Cocina

- [ ] Cocina lista pedidos confirmados y en preparacion.
- [ ] Cocina avanza de confirmado a en preparacion.
- [ ] Cocina avanza de en preparacion a listo para entrega.
- [ ] Cocina muestra `No hay pedidos pendientes de preparacion.` cuando no hay pendientes.
- [ ] Transiciones invalidas muestran mensaje controlado.

## Repartidor

- [ ] Repartidor lista pedidos listos para entrega y en camino.
- [ ] Repartidor marca pedido listo como en camino.
- [ ] Repartidor marca pedido en camino como entregado.
- [ ] Repartidor muestra `No hay pedidos listos para reparto.` cuando no hay pendientes.
- [ ] Direccion y referencia son visibles cuando corresponden.

## Administrador

- [ ] Admin revisa dashboard.
- [ ] Dashboard muestra total de pedidos.
- [ ] Dashboard muestra cantidad por estado.
- [ ] Dashboard calcula ventas solo de pedidos entregados.
- [ ] Dashboard muestra productos disponibles.
- [ ] Dashboard muestra ultimos pedidos o estado vacio.
- [ ] Dashboard muestra ultimo historial o estado vacio.
- [ ] Admin no cambia estados desde esta fase.

## Errores y estados vacios

- [ ] Validacion de errores: sin conexion muestra mensaje amigable.
- [ ] Validacion de errores: permiso denegado muestra mensaje amigable.
- [ ] Validacion de errores: error general no expone excepciones tecnicas.
- [ ] Catalogo vacio muestra `No hay productos disponibles por el momento.`
- [ ] Pedidos vacios por rol muestran el mensaje especifico del rol.
- [ ] Loading aparece durante lecturas y escrituras.
- [ ] Reintentar aparece solo en errores recuperables de lectura.

## Cierre

- [ ] No se ven pantallas XML.
- [ ] No aparece el selector antiguo como flujo real.
- [ ] No aparecen UID, tokens, correos, telefonos o direcciones en logs visibles.
- [ ] La app queda lista para revision final Android.
