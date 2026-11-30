# Tío Chepe Delivery KMP

## Proyecto

Aplicación móvil multiplataforma para Android e iOS desarrollada con:

- Kotlin Multiplatform
- Compose Multiplatform
- Coroutines y StateFlow
- Firebase Authentication
- Cloud Firestore
- Cloud Functions
- Firebase App Check

## Reglas obligatorias

1. Trabajar solamente en TioChepeDeliveryKMP.
2. No modificar el proyecto Android anterior.
3. Mantener la UI compartida en commonMain.
4. No usar XML, Intent, setContentView ni findViewById.
   Excepciones aprobadas por el autor, solo en androidMain: Intent de compartir el CSV de reportes (M3)
   e Intent ACTION_VIEW de "Cómo llegar" del repartidor (M11A).
   M11B: Intent para iniciar/detener SeguimientoUbicacionService (servicio en primer plano de
   ubicación del repartidor, solo con el pedido en_camino) y abrir la app desde su notificación.
5. Aplicar:
   Compose UI → StateHolder/ViewModel → UseCase → Repository → DataSource.
6. Toda pantalla con datos debe manejar:
   Idle, Loading, Success, Empty y Error.
7. No bloquear el hilo principal.
8. No mostrar errores técnicos al usuario.
9. No registrar contraseñas, tokens, correos, teléfonos ni direcciones.
10. No confiar en rolVisual para la autorización real.
11. No conectar Firebase sin una tarea explícita.
12. No ejecutar tareas iOS desde Windows.
13. No actualizar dependencias sin justificación.
14. Ejecutar pruebas y compilación Android después de cada etapa.
15. No hacer commit ni push sin autorización.
16. No afirmar que una función trabaja si no fue probada.
# Tío Chepe Delivery KMP

## Reglas permanentes

1. Trabajar únicamente en TioChepeDeliveryKMP.
2. No modificar el prototipo Android anterior.
3. Mantener Kotlin Multiplatform y Compose Multiplatform.
4. Mantener la UI compartida en commonMain.
5. Arquitectura:
   Compose UI → StateHolder → UseCase → Repository → DataSource.
6. Firebase Android se implementará en androidMain.
7. Firebase Apple se implementará en iosMain desde macOS.
8. No usar una librería Firebase KMP de terceros sin autorización.
9. No guardar contraseñas, tokens, claves privadas o cuentas de servicio.
10. No imprimir correo, teléfono, dirección o tokens en logs.
11. No confiar en rolVisual como autorización real.
12. No ejecutar tareas iOS desde Windows.
13. Ejecutar pruebas y compilación Android después de cada etapa.
14. No hacer commit ni push sin autorización.
15. No afirmar funcionamiento sin pruebas.
16. Mantener estados Idle, Loading, Success, Empty y Error.
17. No bloquear el hilo principal.
18. No reintentar automáticamente operaciones críticas.

## Roles

- cliente
- recepcion
- cocina
- repartidor
- admin

## Estados

- recibido
- confirmado
- en_preparacion
- listo_entrega
- en_camino
- entregado
- cancelado