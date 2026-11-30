# Checklist QA y seguridad movil

## Datos sensibles

- [ ] No hay contrasenas guardadas en codigo.
- [ ] No hay contrasenas en documentacion.
- [ ] No hay tokens ni claves privadas en logs.
- [ ] No se muestran UID ni errores tecnicos al usuario.
- [ ] No se registran correos, telefonos ni direcciones en logs.

## Permisos Android

- [ ] AndroidManifest no solicita camara.
- [ ] AndroidManifest solicita ubicacion (ACCESS_FINE_LOCATION y ACCESS_COARSE_LOCATION) solo para el punto de entrega (M11A); se pide en tiempo de ejecucion y si se niega el pedido sigue con la direccion escrita.
- [ ] AndroidManifest no solicita contactos.
- [ ] AndroidManifest no solicita microfono.
- [ ] AndroidManifest no solicita sensores.
- [ ] AndroidManifest no solicita almacenamiento.
- [ ] AndroidManifest no solicita notificaciones push.
- [ ] AndroidManifest no declara servicios o receivers de segundo plano.

## Control de acceso visual

- [ ] Cliente solo ve sus propios pedidos.
- [ ] Recepcion ve pedidos recibidos.
- [ ] Cocina no ve telefono, direccion ni referencia.
- [ ] Repartidor ve direccion y referencia para entregar.
- [ ] Admin ve dashboard de supervision.
- [ ] Cierre de sesion limpia datos visibles.
- [ ] Cambio de cuenta no conserva carrito ni pedidos anteriores en UI.

## Reglas y backend

- [ ] Publicar manualmente `firestore.rules`.
- [ ] Probar reglas con cuentas por rol.
- [ ] No permitir deletes de pedidos.
- [ ] No permitir updates arbitrarios.
- [ ] Validar metodo de pago permitido.
- [ ] Validar que otro repartidor no tome pedido asignado.

## Estado

Estado actual: automatizado parcialmente con pruebas common/androidHost; validacion manual pendiente en emulador y Firebase Console.
