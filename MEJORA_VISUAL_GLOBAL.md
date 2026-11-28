# Mejora visual global P13-B

## Pantallas mejoradas

- Login.
- Registro.
- Cliente Catalogo.
- Cliente Carrito.
- Cliente Pedidos.
- Recepcion.
- Cocina.
- Repartidor.
- Administrador.

## Componentes reutilizados o mejorados

- `AppHeader`.
- `RoleHeader`.
- `StatusBadge`.
- `SummaryCard`.
- `OrderCard` / `PedidoCard`.
- `PrimaryButton` y `PrimaryActionButton`.
- `EmptyStateView`.
- `ErrorView`.
- `SectionTitle`.

## Identidad visual

El diseno mantiene la identidad de Tio Chepe con una paleta calida:

- vino / granate;
- crema;
- naranja / dorado;
- blanco.

Login y Registro usan fondo de marca, logo visible y tarjetas centradas. Los modulos internos usan encabezado comun con logo, cards modernas, badges de estado y botones consistentes.

## Catalogo y modulos operativos

El Catalogo conserva mayor carga visual: banner, categorias, grid y placeholders por categoria. Los modulos operativos priorizan claridad: pedidos agrupados, datos importantes, acciones visibles y seguimiento ordenado.

## Logica funcional

La logica funcional no fue modificada:

- Productos siguen viniendo del repositorio.
- Firebase no fue modificado.
- `firestore.rules` no fue modificado en esta fase.
- No se cambiaron nombres de estados de Firestore.
- No se cambiaron permisos.
- No se cambio el flujo de pedidos.
- No se implemento iOS.

## Validacion recomendada en emulador

- Login y Registro legibles.
- Cliente Catalogo con contador y barra de carrito.
- Cliente Carrito con total, metodo de pago y observacion.
- Cliente Pedidos con seguimiento claro.
- Recepcion con botones Confirmar y Cancelar.
- Cocina sin telefono, direccion ni referencia.
- Repartidor con datos de entrega y botones visibles.
- Admin como dashboard de supervision.
