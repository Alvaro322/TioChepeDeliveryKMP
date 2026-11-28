# Deuda tecnica

## Decisiones rapidas tomadas

- Mantener Firebase real solo en `androidMain` para no contaminar `commonMain`.
- Mantener iOS como estructura Compose/KMP con integracion Firebase Apple pendiente.
- Usar `rolVisual` para la demo academica, documentando que en produccion debe migrar a custom claims.
- Usar actualizacion manual con boton Actualizar en lugar de listeners permanentes.
- Mantener carrito local en esta version.

## Que se corrigio

- Separacion por capas: UI, StateHolder, UseCase, Repository y DataSource.
- Repositorios fake para pruebas negativas.
- Formato de dinero con centimos `Long`.
- Visibilidad por rol: cocina no ve telefono, direccion ni referencia.
- Persistencia real de metodo de pago, observacion y repartidor asignado en Android.
- Documentacion honesta de alcance Android/iOS.
- Avisos in-app al detectar cambios despues de refrescar la pantalla.

## Que queda pendiente

- Firebase iOS real.
- Listeners Firestore con ciclo de vida controlado si se decide sincronizacion en vivo.
- Cloud Functions para validar precios, totales y transiciones server-side.
- Custom claims para roles.
- App Check.
- Firebase Emulator Suite para reglas.
- Paginacion y filtros por fecha.
- Release firmado.

## Por que no se implemento offline completo

Offline completo requiere politica de conflicto, cola de escritura, reintentos, idempotencia, reconciliacion y pruebas con cambios simultaneos. Para esta entrega academica se prioriza un flujo Android estable, verificable y seguro por roles. La mejora futura recomendada es cache local controlada y sincronizacion offline solo despues de cubrir reglas, Cloud Functions y pruebas de concurrencia.
