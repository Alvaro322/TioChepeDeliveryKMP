# QA de flujos criticos

| Caso | Objetivo | Pasos | Resultado esperado | Estado |
|---|---|---|---|---|
| Login admin | Validar acceso administrador | Iniciar sesion con cuenta admin | Abre dashboard de supervision | Manual |
| Login recepcion | Validar rol recepcion | Iniciar sesion con cuenta recepcion | Abre pedidos recibidos | Manual |
| Login cocina | Validar rol cocina | Iniciar sesion con cuenta cocina | Abre pedidos para cocina sin datos privados | Manual |
| Login repartidor | Validar rol repartidor | Iniciar sesion con cuenta repartidor | Abre pedidos listos/en camino propios | Manual |
| Registro cliente | Validar alta de cliente | Registrar nombre, correo, telefono y contrasena | Crea usuario cliente activo | Manual |
| Recuperacion contrasena | Validar reset | Enviar correo de recuperacion | Muestra mensaje amigable | Manual |
| Cliente crea pedido | Validar pedido real | Agregar productos, direccion, pago y observacion | Pedido queda `recibido` en Firestore | Manual/Automatizado |
| Recepcion confirma | Validar transicion | Confirmar pedido recibido | Estado cambia a `confirmado` | Manual/Automatizado |
| Cocina prepara | Validar cocina | Marcar en preparacion y listo | Estado llega a `listo_entrega` | Manual/Automatizado |
| Repartidor toma pedido | Validar asignacion | Marcar en camino | Guarda repartidorId/repartidorNombre | Manual/Automatizado |
| Repartidor entrega | Validar cierre | Marcar entregado | Estado queda `entregado` | Manual/Automatizado |
| Admin revisa dashboard | Validar supervision | Abrir admin despues de pedidos | Ve conteos, ventas y repartidor asignado | Manual/Automatizado |
| Error de red | Validar error amigable | Simular sin conexion | Muestra mensaje en espanol y reintento en lecturas | Automatizado |
| Permiso denegado | Validar seguridad | Usar rol no autorizado | Muestra mensaje sin detalle tecnico | Automatizado |
| Carrito vacio | Evitar pedido invalido | Confirmar sin items | No crea pedido y muestra aviso | Automatizado |
| Metodo de pago invalido | Validar entrada | Intentar metodo no permitido en use case | Rechaza con validacion | Automatizado |
| Transicion invalida | Validar flujo | Pasar recibido a entregado | Rechaza transicion | Automatizado |
