# QA, pruebas y resultados

## Pruebas ejecutadas

Validacion solicitada para esta entrega:

```powershell
.\gradlew.bat :shared:testAndroidHostTest
.\gradlew.bat :shared:compileCommonMainKotlinMetadata
.\gradlew.bat :androidApp:assembleDebug
```

## Resultado de esta validacion

Resultado al generar `docs_informe_final`: 160 pruebas ejecutadas, 0 fallos, 0 errores, 0 omitidas.

Tambien se ejecuto `:shared:compileCommonMainKotlinMetadata` y `:androidApp:assembleDebug` con resultado correcto.

## Flujos criticos cubiertos por pruebas

- Catalogo exitoso, vacio y errores.
- Carrito y cantidades.
- Formato de dinero.
- Pedido vacio.
- Doble confirmacion.
- Creacion de pedido.
- Metodo de pago valido e invalido.
- Observacion del cliente.
- Transiciones validas e invalidas.
- Historial de estados.
- Cliente solo ve sus pedidos.
- Cocina no ve telefono, direccion ni referencia.
- Repartidor toma pedido y queda asignado.
- Otro repartidor no ve pedido en camino ajeno.
- Admin ve repartidor asignado.
- README y documentacion sin afirmaciones no defendibles.
- `firestore.rules` y `firebase.json` existentes.
- `AndroidManifest.xml` sin permisos innecesarios.
- `commonMain` sin dependencia Android/Firebase real.

## Pruebas manuales recomendadas

1. Login admin.
2. Login recepcion.
3. Login cocina.
4. Login repartidor.
5. Registro cliente.
6. Recuperacion de contrasena.
7. Cliente ve catalogo.
8. Cliente agrega productos.
9. Cliente selecciona metodo de pago.
10. Cliente escribe observacion.
11. Cliente registra pedido.
12. Recepcion confirma o cancela.
13. Cocina avanza estados.
14. Repartidor toma y entrega.
15. Admin revisa dashboard.
16. Firestore muestra pedido, items e historial.
17. Reglas Firestore publicadas.
18. APK debug instalado.
