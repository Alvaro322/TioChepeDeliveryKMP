# Guia release Android

## Estado actual

La entrega actual es APK debug academico generado con `:androidApp:assembleDebug`.

## APK debug

`androidApp/build/outputs/apk/debug/androidApp-debug.apk`

## Version sugerida

`v1.0.0-rc1`

## Release firmado

El release firmado queda como futuro. Requiere keystore protegido, contrasenas fuera del repositorio y revision de configuracion release.

## No incluir

- `build/`
- `.gradle/`
- `local.properties`
- `.idea/`
- claves privadas
- keystores

## Entrega recomendada

- APK debug.
- README.
- Documentacion final.
- `firestore.rules`.
- `firebase.json`.
- Capturas.
- Video final.
