# Limitacion iOS/Appetize

Android fue validado funcionalmente con Firebase Authentication y Cloud Firestore.

iOS fue compilado para iOS Simulator mediante GitHub Actions y visualizado en Appetize. Para la evidencia iOS se habilitaron usuarios demo que permiten recorrer los roles principales: cliente, recepcion, cocina, repartidor y administrador.

Esta fase no declara Firebase iOS completo. La integracion real de Firebase para iOS queda pendiente para una etapa posterior con macOS, Xcode y configuracion nativa de Firebase Apple.

La app Android mantiene sus repositorios reales de Firebase en `androidMain`. La app iOS/Appetize usa repositorios fake/demo desde `commonMain` para fines de demostracion academica.
