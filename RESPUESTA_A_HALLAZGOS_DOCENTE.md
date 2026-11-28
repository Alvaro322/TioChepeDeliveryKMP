# Respuesta a hallazgos del docente

| Hallazgo del docente | Estado anterior | Correccion aplicada | Evidencia actual | Estado final |
|---|---|---|---|---|
| Reglas Firestore no verificables | Archivo local sin evidencia completa | Se refuerza `firestore.rules`, se agrega `firebase.json` y guias de publicacion | `firestore.rules`, `firebase.json`, `FIRESTORE_RULES_PUBLICACION.md` | Parcial, publicacion manual pendiente |
| Seguimiento sobredimensionado | Podia confundirse con observacion continua | Se documenta actualizacion al refrescar y avisos in-app | `SEGUIMIENTO_ESTADOS.md`, `SINCRONIZACION_DATOS.md` | Corregido |
| Asignacion de repartidor | Pendiente en fases previas | Se guarda al marcar en camino | Repositorio Android, pruebas P10 | Implementada en Android |
| Metodo de pago | Pendiente en fases previas | Se guardan `efectivo`, `yape`, `plin` | Modelo, repositorio Android, pruebas P10/P12 | Implementada en Android |
| Administracion sobredimensionable | Riesgo de presentarla como gestion avanzada | Se documenta como dashboard de supervision | README, admin screen, docs | Corregido |
| iOS sobredimensionable | Riesgo de presentarlo como entrega lista | Se documenta como pendiente de Firebase Apple y macOS | README, P7, limitaciones | Corregido |
| README incompleto | Mezcla de fases | Se reescribe con alcance real | README.md | Corregido |
| APK confundible con produccion | Faltaba aclaracion fuerte | Se declara APK debug academico | README, RELEASE, GUIA_RELEASE | Corregido |
