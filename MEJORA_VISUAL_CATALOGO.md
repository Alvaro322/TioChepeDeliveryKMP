# Mejora visual del catalogo Cliente

## Referencias locales usadas

- Referencia principal: `referencias_diseno/Catalogo de productos.jpg`.
- Referencia de apoyo para legibilidad: `referencias_diseno/Catalogo_de_productos.jpg`.

La referencia principal corresponde al diseno modificado: cabecera oscura calida, banner promocional, chips de categorias y tarjetas en formato moderno. La segunda referencia se uso para cuidar legibilidad en pantallas pequenas: precio visible, descripcion breve y boton de accion claro.

## Mejoras aplicadas

- Cabecera del cliente con logo, nombre Tio Chepe Delivery, saludo y contador visual del carrito.
- Banner superior tipo oferta del dia con producto destacado.
- Chips horizontales: Todo, Pollos, Parrillas, Combos y Bebidas.
- Grid de productos en dos columnas usando placeholders visuales livianos por categoria.
- Tarjetas con nombre destacado, descripcion corta, badge de categoria, precio visible y boton Agregar.
- Barra inferior del catalogo cuando hay productos en carrito: cantidad, total y boton Ver carrito.
- Paleta calida con vino, crema, naranja/dorado y blanco.

## Logica funcional

La logica funcional no fue modificada:

- Productos siguen viniendo desde `ProductRepository`.
- Android sigue leyendo productos desde Firestore.
- Agregar producto usa el mismo evento `ClienteScreenEvent.AddProduct`.
- Al agregar, el usuario permanece en Catalogo.
- El contador del carrito se deriva de `state.cartItems`.
- El total mostrado usa `state.totalTexto`.
- Pedidos, Firebase y reglas Firestore no fueron modificados.

## Alcance

Solo se redisenio la pantalla Catalogo del Cliente. Carrito, Pedidos, Recepcion, Cocina, Repartidor, Administrador, Firebase y reglas se mantienen sin cambios funcionales.
