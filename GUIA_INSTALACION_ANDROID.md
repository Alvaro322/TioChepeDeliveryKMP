# Guia de instalacion Android

## Requisitos

- Android Studio instalado.
- JDK incluido con Android Studio.
- Proyecto abierto desde `TioChepeDeliveryKMP`.
- Configuracion Firebase Android local existente.

## Pasos

1. Abrir el proyecto en Android Studio.
2. Confirmar que Gradle sincroniza.
3. Publicar manualmente `firestore.rules` si aun no se publicaron.
4. Ejecutar la compilacion Android.
5. Instalar el APK debug en emulador o dispositivo.

## Comando

```powershell
.\gradlew.bat :androidApp:assembleDebug
```

## APK debug esperado

`androidApp/build/outputs/apk/debug/androidApp-debug.apk`

## Advertencias

- No incluir configuraciones privadas en capturas publicas.
- No subir contrasenas ni claves.
- El release firmado queda como fase futura.
