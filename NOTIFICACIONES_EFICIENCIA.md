# Notificaciones, automatizacion y eficiencia

## Decision para esta version

No se implementan push notifications, WorkManager ni servicios en segundo plano. La app usa avisos in-app despues de actualizar datos.

## Eventos con aviso in-app

- Cliente: un pedido propio cambia de estado.
- Recepcion: aparece un nuevo pedido recibido.
- Cocina: aparece un nuevo pedido confirmado.
- Repartidor: aparece un pedido listo para entrega.

## Eficiencia

La app consulta datos cuando el usuario carga o refresca una pantalla. Esto evita procesos permanentes, reduce consumo y mantiene la implementacion defendible para una entrega academica.

## Mejora futura

Si se requiere observacion continua, se debe implementar por pantalla, cancelar listeners al salir, medir consumo y agregar pruebas negativas. Push notifications deben evaluarse con FCM, permisos Android modernos y reglas de frecuencia.
