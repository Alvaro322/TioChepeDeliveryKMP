# Release candidate

## Version

`v1.0.0-rc1`

## Fecha

2026-08-08

## Tipo de entrega

APK debug academico. No es release de produccion.

## APK debug

`C:\Users\alvar\OneDrive\Documentos\TioChepeDeliveryKMP\androidApp\build\outputs\apk\debug\androidApp-debug.apk`

## Validacion esperada

```powershell
.\gradlew.bat :shared:testAndroidHostTest
.\gradlew.bat :shared:compileCommonMainKotlinMetadata
.\gradlew.bat :androidApp:assembleDebug
```

## Release firmado

Release firmado futuro. No guardar keystore, contrasenas ni claves privadas en el repositorio.

## Limitaciones

- Firebase iOS pendiente.
- Cloud Functions, custom claims y App Check pendientes.
- Reglas Firestore pendientes de publicacion manual si aun no fueron publicadas.
- Admin limitado a supervision.
