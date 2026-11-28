# Notificaciones, automatizacion y eficiencia

## Decision para esta version

No se implementan push notifications, WorkManager ni servicios en segundo plano. La app usa avisos in-app despues de actualizar datos.

## Eventos con aviso in-app

- Cliente: un pedido propio cambia de estado.
- Recepcion: aparece un nuevo pedido recibido.
- Cocina: aparece un nuevo pedido confirmado.
- Repartidor: aparece un pedido listo para entrega.

## Eficiencia

Las bandejas de pedidos mantienen un listener Firestore solo mientras la pantalla esta abierta (se cancela al cambiar de modulo o cerrar sesion). Cada cambio relee items e historial de los pedidos visibles, por lo que el consumo depende de cuantos pedidos hay en la bandeja. El catalogo y el panel admin se consultan al cargar o refrescar.

## Mejora futura

Medir el consumo real de lecturas de los listeners y agregar pruebas negativas. Push notifications deben evaluarse con FCM, permisos Android modernos y reglas de frecuencia.
