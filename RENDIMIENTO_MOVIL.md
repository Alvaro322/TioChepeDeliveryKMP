# Rendimiento móvil

## Permisos usados

El `AndroidManifest.xml` revisado no declara permisos explícitos. La app usa red mediante Firebase y no solicita permisos sensibles al usuario.

## Permisos no usados

- Cámara.
- Ubicación/GPS.
- Contactos.
- Micrófono.
- Sensores.
- Almacenamiento externo.

## Por qué no se usa GPS, cámara ni sensores

La fase actual no necesita capturar fotos, leer ubicacion continua ni acceder a sensores. El cliente ingresa direccion y referencia manualmente, lo que reduce permisos, consumo y superficie de riesgo.

## Bajo consumo aplicado

- No hay servicios en segundo plano.
- No se descargan imágenes desde internet.
- El logo es Compose/Vector y no agrega assets pesados.
- El carrito se mantiene local y pequeño.
- Los estados por módulo se limpian al cerrar sesión.
- Las operaciones de datos usan corrutinas y no bloquean la interfaz.
- Las pantallas muestran solo datos necesarios por rol.
- Los listados principales usan una lista perezosa acotada para evitar componer todos los elementos largos a la vez.

## Recomendaciones para celulares modestos

- Mantener listas paginadas cuando aumente el volumen de pedidos.
- Evitar imágenes remotas pesadas para productos.
- Cargar historial completo bajo demanda.
- Mantener tarjetas compactas y textos legibles.
- Limitar recomposiciones moviendo cálculos a modelos de pantalla.
- Medir rendimiento en dispositivos Android de gama baja antes de entrega final.

## Pendientes recomendados

- Agregar paginación Firestore.
- Evitar recargas completas después de cada cambio de estado cuando existan listeners o actualizaciones parciales.
