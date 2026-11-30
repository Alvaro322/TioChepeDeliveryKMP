package com.tiochepe.delivery.presentation.client

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.presentation.common.CarritoItemUi
import com.tiochepe.delivery.presentation.common.MapaEntrega
import com.tiochepe.delivery.presentation.common.rememberProveedorUbicacion
import com.tiochepe.delivery.presentation.common.ProductoUi
import com.tiochepe.delivery.presentation.screen.BoundedLazyList
import com.tiochepe.delivery.presentation.screen.EmptyStateView
import com.tiochepe.delivery.presentation.screen.ModuleLayout
import com.tiochepe.delivery.presentation.screen.PedidoCard
import com.tiochepe.delivery.presentation.screen.PrimaryButton
import com.tiochepe.delivery.presentation.screen.SecondaryButton
import com.tiochepe.delivery.presentation.screen.SectionTabs
import com.tiochepe.delivery.presentation.screen.SectionTitle
import com.tiochepe.delivery.presentation.screen.StateContent
import com.tiochepe.delivery.presentation.screen.TioChepeLogo
import com.tiochepe.delivery.presentation.theme.TioChepePalette

@Composable
fun ClienteScreen(
    state: ClienteScreenState,
    message: String?,
    onBack: (() -> Unit)?,
    sessionName: String? = null,
    sessionRole: String? = null,
    onSignOut: (() -> Unit)? = null,
    /** M7: contenido de la pestana "Perfil" (lo provee App con PerfilStateHolder). */
    perfilContent: (@Composable () -> Unit)? = null,
    /** M11B: "Ver en el mapa" de un pedido en camino (lo provee App con SeguimientoClienteStateHolder). */
    onVerEnMapa: ((String) -> Unit)? = null,
    onEvent: (ClienteScreenEvent) -> Unit
) {
    ModuleLayout(
        title = "Cliente",
        message = message,
        onBack = onBack,
        sessionName = sessionName,
        sessionRole = sessionRole,
        onSignOut = onSignOut,
        onRefresh = { onEvent(ClienteScreenEvent.Load) }
    ) {
        val cartCount = state.cartItems.sumOf { item -> item.cantidad }
        ClienteHero(sessionName = sessionName, cartCount = cartCount)
        SectionTabs(
            options = listOfNotNull(
                ClienteSection.CATALOGO.key to "Cat\u00E1logo",
                ClienteSection.CARRITO.key to "Carrito ($cartCount)",
                ClienteSection.SEGUIMIENTO.key to "Pedidos",
                perfilContent?.let { ClienteSection.PERFIL.key to "Perfil" }
            ),
            selectedKey = state.selectedSection.key,
            onSelected = { key ->
                ClienteSection.entries.firstOrNull { section -> section.key == key }?.let {
                    onEvent(ClienteScreenEvent.SelectSection(it))
                }
            }
        )
        when (state.selectedSection) {
            ClienteSection.CATALOGO -> CatalogSection(state = state, sessionName = sessionName, onEvent = onEvent)
            ClienteSection.CARRITO -> CartSection(state = state, onEvent = onEvent)
            ClienteSection.SEGUIMIENTO -> OrdersSection(state = state, onVerEnMapa = onVerEnMapa, onEvent = onEvent)
            ClienteSection.PERFIL -> perfilContent?.invoke()
        }
    }
}

@Composable
private fun ClienteHero(sessionName: String?, cartCount: Int) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.BurgundyDark),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TioChepeLogo(size = 52.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "\u00A1Hola, ${sessionName.firstNameOrDefault()}!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TioChepePalette.GoldenSoft
                )
                Text(
                    text = "T\u00EDo Chepe Delivery",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "Elige tus productos favoritos de la casa.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }
            CartBubble(cartCount = cartCount)
        }
    }
}

@Composable
private fun CartBubble(cartCount: Int) {
    Surface(
        modifier = Modifier.size(54.dp),
        shape = RoundedCornerShape(8.dp),
        color = TioChepePalette.Golden,
        contentColor = TioChepePalette.Text
    ) {
        Column(
            modifier = Modifier.padding(vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "\uD83D\uDED2", style = MaterialTheme.typography.titleMedium)
            Text(text = cartCount.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CatalogSection(
    state: ClienteScreenState,
    sessionName: String?,
    onEvent: (ClienteScreenEvent) -> Unit
) {
    StateContent(
        state = state.catalogState,
        emptyMessage = "No hay productos disponibles por el momento.",
        onRetry = { onEvent(ClienteScreenEvent.RetryCatalog) }
    ) { products ->
        var selectedCategory by remember(products) { mutableStateOf(CatalogCategory.ALL) }
        val visibleProducts = remember(products, selectedCategory) {
            products.filter { product -> selectedCategory.matches(product) }
        }
        val cartCount = state.cartItems.sumOf { item -> item.cantidad }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FeaturedCatalogBanner(products = products, sessionName = sessionName)
            CatalogCategoryChips(
                selectedCategory = selectedCategory,
                onSelected = { selectedCategory = it }
            )
            if (visibleProducts.isEmpty()) {
                EmptyStateView("No hay productos disponibles en esta categor\u00EDa.")
            } else {
                CatalogProductGrid(
                    products = visibleProducts,
                    busy = state.isBusy,
                    onAdd = { productId -> onEvent(ClienteScreenEvent.AddProduct(productId)) }
                )
            }
            CatalogCartBar(
                cartCount = cartCount,
                totalText = state.totalTexto,
                visible = cartCount > 0,
                onOpenCart = { onEvent(ClienteScreenEvent.SelectSection(ClienteSection.CARRITO)) }
            )
        }
    }
}

@Composable
private fun FeaturedCatalogBanner(products: List<ProductoUi>, sessionName: String?) {
    val featured = remember(products) {
        products.firstOrNull { product ->
            val text = "${product.nombre} ${product.categoria}".lowercase()
            text.contains("familiar") || text.contains("entero") || text.contains("combo")
        } ?: products.firstOrNull()
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Burgundy),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            TioChepePalette.BurgundyDark,
                            TioChepePalette.Orange,
                            TioChepePalette.Golden
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Oferta del d\u00EDa",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = featured?.nombre ?: "Combo familiar",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = featured?.precioTexto ?: "S/ 0.00",
                    style = MaterialTheme.typography.titleLarge,
                    color = TioChepePalette.GoldenSoft,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Especial para ${sessionName.firstNameOrDefault()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )
            }
            Text(
                text = "\uD83C\uDF57",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 18.dp),
                style = MaterialTheme.typography.displayMedium
            )
        }
    }
}

@Composable
private fun CatalogCategoryChips(
    selectedCategory: CatalogCategory,
    onSelected: (CatalogCategory) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Categor\u00EDas",
            style = MaterialTheme.typography.labelLarge,
            color = TioChepePalette.MutedText,
            fontWeight = FontWeight.Black
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CatalogCategory.entries.forEach { category ->
                CategoryChip(
                    category = category,
                    selected = category == selectedCategory,
                    onClick = { onSelected(category) }
                )
            }
        }
    }
}

@Composable
private fun CategoryChip(
    category: CatalogCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    val background = if (selected) TioChepePalette.Burgundy else TioChepePalette.Card
    val content = if (selected) Color.White else TioChepePalette.Text
    Surface(
        modifier = Modifier
            .widthIn(min = 96.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = background,
        contentColor = content,
        border = BorderStroke(1.dp, if (selected) TioChepePalette.Burgundy else TioChepePalette.GoldenSoft)
    ) {
        Text(
            text = "${category.icon} ${category.label}",
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun CatalogProductGrid(
    products: List<ProductoUi>,
    busy: Boolean,
    onAdd: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 760.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(products, key = { product -> product.id }) { product ->
            DeliveryProductCard(
                product = product,
                enabled = !busy,
                onAdd = { onAdd(product.id) }
            )
        }
    }
}

@Composable
private fun DeliveryProductCard(
    product: ProductoUi,
    enabled: Boolean,
    onAdd: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color(0xFF32170F)),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ProductVisual(product = product)
            Column(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CatalogBadge(product.categoria.ifBlank { product.categoryLabel() })
                Text(
                    text = product.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = product.descripcion.ifBlank { "Especial de la casa listo para disfrutar." },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = product.precioTexto,
                    style = MaterialTheme.typography.titleLarge,
                    color = TioChepePalette.Golden,
                    fontWeight = FontWeight.Black
                )
                PrimaryButton(
                    text = "+ Agregar",
                    enabled = enabled && product.disponible,
                    onClick = onAdd,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ProductVisual(product: ProductoUi) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        product.visualColor(),
                        TioChepePalette.BurgundyDark
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(text = product.iconText(), style = MaterialTheme.typography.displayMedium)
    }
}

@Composable
private fun CatalogBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = TioChepePalette.GoldenSoft.copy(alpha = 0.18f),
        contentColor = TioChepePalette.GoldenSoft
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CatalogCartBar(
    cartCount: Int,
    totalText: String,
    visible: Boolean,
    onOpenCart: () -> Unit
) {
    if (!visible) return

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.BurgundyDark),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 5.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (cartCount == 1) "1 producto \u00B7 Total $totalText" else "$cartCount productos \u00B7 Total $totalText",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
                Text(
                    text = "Tu pedido se mantiene en el carrito.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TioChepePalette.GoldenSoft
                )
            }
            PrimaryButton(
                text = "Ver carrito",
                onClick = onOpenCart,
                modifier = Modifier.width(128.dp)
            )
        }
    }
}

@Composable
private fun CartSection(
    state: ClienteScreenState,
    onEvent: (ClienteScreenEvent) -> Unit
) {
    SectionTitle(
        title = "Carrito",
        subtitle = "Revisa cantidades, direcci\u00F3n y total antes de registrar el pedido."
    )
    if (state.cartItems.isEmpty()) {
        EmptyStateView("Tu carrito est\u00E1 vac\u00EDo.")
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BoundedLazyList(items = state.cartItems) { item ->
            CartItemCard(item = item, busy = state.isBusy, onEvent = onEvent)
        }
        CartTotals(state)
        SavedAddressPicker(state = state, onEvent = onEvent)
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.direccionEntrega,
            enabled = !state.isBusy,
            singleLine = true,
            onValueChange = { onEvent(ClienteScreenEvent.DeliveryAddressChanged(it)) },
            label = { Text("Direcci\u00F3n de entrega") },
            isError = state.direccionError != null,
            supportingText = { state.direccionError?.let { Text(it) } },
            shape = RoundedCornerShape(8.dp)
        )
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.referenciaEntrega,
            enabled = !state.isBusy,
            singleLine = true,
            onValueChange = { onEvent(ClienteScreenEvent.DeliveryReferenceChanged(it)) },
            label = { Text("Referencia opcional") },
            shape = RoundedCornerShape(8.dp)
        )
        UbicacionEntregaPicker(state = state, onEvent = onEvent)
        SectionTitle(title = "M\u00E9todo de pago", subtitle = "Selecciona c\u00F3mo pagar\u00E1s al recibir el pedido.")
        SectionTabs(
            options = MetodoPagoPedido.opciones.map { option -> option to MetodoPagoPedido.etiqueta(option) },
            selectedKey = state.metodoPago,
            onSelected = { onEvent(ClienteScreenEvent.PaymentMethodChanged(it)) }
        )
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.observacionCliente,
            enabled = !state.isBusy,
            onValueChange = { onEvent(ClienteScreenEvent.OrderObservationChanged(it)) },
            label = { Text("Observaci\u00F3n opcional") },
            supportingText = { Text("Ejemplo: sin aj\u00ED, m\u00E1s cremas, llamar al llegar.") },
            shape = RoundedCornerShape(8.dp)
        )
        PrimaryButton(
            text = if (state.isConfirming) "Registrando..." else "Registrar pedido",
            enabled = state.cartItems.isNotEmpty() && !state.isBusy && !state.isConfirming,
            onClick = { onEvent(ClienteScreenEvent.ConfirmOrder) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * M11A: punto de entrega opcional. "Usar mi ubicacion actual" pide el permiso en tiempo de
 * ejecucion; si lo niega, el pedido se registra igual con la direccion escrita.
 */
@Composable
private fun UbicacionEntregaPicker(
    state: ClienteScreenState,
    onEvent: (ClienteScreenEvent) -> Unit
) {
    val proveedor = rememberProveedorUbicacion()
    Text("Punto de entrega (opcional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    if (!proveedor.disponible) {
        Text(
            "El mapa por ahora solo está disponible en Android. Usa la dirección escrita.",
            color = TioChepePalette.MutedText
        )
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SecondaryButton(
            text = if (state.buscandoUbicacion) "Buscando..." else "Usar mi ubicación actual",
            enabled = !state.isBusy && !state.buscandoUbicacion,
            onClick = {
                onEvent(ClienteScreenEvent.UbicacionActualSolicitada)
                proveedor.solicitarUbicacionActual { resultado ->
                    onEvent(ClienteScreenEvent.UbicacionActualRecibida(resultado))
                }
            },
            modifier = Modifier.weight(1f)
        )
        if (state.mapaVisible) {
            SecondaryButton(
                text = "Quitar",
                enabled = !state.isBusy,
                onClick = { onEvent(ClienteScreenEvent.QuitarUbicacion) }
            )
        } else {
            SecondaryButton(
                text = "Marcar en el mapa",
                enabled = !state.isBusy,
                onClick = { onEvent(ClienteScreenEvent.MostrarMapaEntrega) },
                modifier = Modifier.weight(1f)
            )
        }
    }
    if (state.mapaVisible) {
        Text(
            if (state.ubicacionEntrega == null) {
                "Toca el mapa para marcar dónde entregar."
            } else {
                "Arrastra el pin o toca otro punto para corregirlo."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TioChepePalette.MutedText
        )
        MapaEntrega(
            destino = state.ubicacionEntrega,
            modifier = Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(8.dp)),
            onMoverPin = if (state.isBusy) null else { punto -> onEvent(ClienteScreenEvent.MarcarUbicacion(punto)) }
        )
    }
}

/** M7: elegir una direccion guardada llena direccion y referencia; editar los campos la deselecciona. */
@Composable
private fun SavedAddressPicker(
    state: ClienteScreenState,
    onEvent: (ClienteScreenEvent) -> Unit
) {
    if (state.direccionesGuardadas.isEmpty()) return
    Text("Direcciones guardadas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        state.direccionesGuardadas.forEach { direccion ->
            if (direccion.id == state.direccionSeleccionadaId) {
                PrimaryButton(text = direccion.alias, enabled = !state.isBusy, onClick = {})
            } else {
                SecondaryButton(
                    text = direccion.alias,
                    enabled = !state.isBusy,
                    onClick = { onEvent(ClienteScreenEvent.SelectSavedAddress(direccion.id)) }
                )
            }
        }
    }
    Text(
        text = "O escribe una dirección nueva abajo.",
        style = MaterialTheme.typography.bodySmall,
        color = TioChepePalette.MutedText
    )
}

@Composable
private fun CartItemCard(
    item: CarritoItemUi,
    busy: Boolean,
    onEvent: (ClienteScreenEvent) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Card)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(item.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Precio unitario: ${item.precioUnitarioTexto}", color = TioChepePalette.MutedText)
            Text("Subtotal: ${item.subtotalTexto}", color = TioChepePalette.Burgundy, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    text = "-",
                    enabled = !busy,
                    onClick = { onEvent(ClienteScreenEvent.DecreaseQuantity(item.productId)) },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Cantidad: ${item.cantidad}",
                    modifier = Modifier
                        .weight(2f)
                        .padding(top = 13.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
                SecondaryButton(
                    text = "+",
                    enabled = !busy,
                    onClick = { onEvent(ClienteScreenEvent.IncreaseQuantity(item.productId)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CartTotals(state: ClienteScreenState) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.GoldenSoft)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryLine("Subtotal", state.subtotalTexto)
            SummaryLine("Delivery", state.deliveryTexto)
            Text(
                text = "Total final: ${state.totalTexto}",
                style = MaterialTheme.typography.headlineSmall,
                color = TioChepePalette.Burgundy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TioChepePalette.MutedText)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OrdersSection(
    state: ClienteScreenState,
    onVerEnMapa: ((String) -> Unit)?,
    onEvent: (ClienteScreenEvent) -> Unit
) {
    SectionTitle(
        title = "Mis pedidos / Seguimiento",
        subtitle = "Consulta el avance de tus pedidos registrados."
    )
    StateContent(
        state = state.historyState,
        emptyMessage = "Todav\u00EDa no hay pedidos registrados.",
        onRetry = { onEvent(ClienteScreenEvent.RetryHistory) }
    ) { orders ->
        BoundedLazyList(items = orders) { order ->
            PedidoCard(order = order) {
                if (order.estado == EstadoPedido.EN_CAMINO && onVerEnMapa != null) {
                    PrimaryButton(
                        text = "Ver en el mapa",
                        onClick = { onVerEnMapa(order.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private enum class CatalogCategory(
    val label: String,
    val icon: String
) {
    ALL("Todo", "\uD83C\uDFE0"),
    POLLOS("Pollos", "\uD83C\uDF57"),
    PARRILLAS("Parrillas", "\uD83D\uDD25"),
    COMBOS("Combos", "\uD83C\uDF81"),
    BEBIDAS("Bebidas", "\uD83E\uDD64");

    fun matches(product: ProductoUi): Boolean {
        if (this == ALL) return true
        val text = "${product.nombre} ${product.categoria} ${product.descripcion}".lowercase()
        return when (this) {
            ALL -> true
            POLLOS -> text.contains("pollo")
            PARRILLAS -> text.contains("parrilla") || text.contains("brasa")
            COMBOS -> text.contains("combo") || text.contains("familiar") || text.contains("entero")
            BEBIDAS -> text.contains("bebida") || text.contains("gaseosa")
        }
    }
}

private fun ProductoUi.iconText(): String {
    val text = "$nombre $categoria $descripcion".lowercase()
    return when {
        text.contains("bebida") || text.contains("gaseosa") -> "\uD83E\uDD64"
        text.contains("parrilla") -> "\uD83D\uDD25"
        text.contains("salchi") -> "\uD83C\uDF5F"
        text.contains("familiar") || text.contains("entero") || text.contains("combo") -> "\uD83C\uDF57"
        text.contains("pollo") -> "\uD83C\uDF57"
        else -> "\uD83C\uDF7D\uFE0F"
    }
}

private fun ProductoUi.categoryLabel(): String {
    val text = "$nombre $categoria $descripcion".lowercase()
    return when {
        text.contains("bebida") || text.contains("gaseosa") -> "Bebidas"
        text.contains("parrilla") -> "Parrillas"
        text.contains("familiar") || text.contains("entero") || text.contains("combo") -> "Combos"
        text.contains("pollo") -> "Pollos"
        else -> "Especial"
    }
}

private fun ProductoUi.visualColor(): Color {
    val text = "$nombre $categoria $descripcion".lowercase()
    return when {
        text.contains("bebida") || text.contains("gaseosa") -> Color(0xFF236192)
        text.contains("parrilla") -> Color(0xFFE57A20)
        text.contains("salchi") -> Color(0xFFFFB547)
        else -> Color(0xFF7B1E1E)
    }
}

private fun String?.firstNameOrDefault(): String {
    return this?.trim()?.takeIf { it.isNotBlank() }?.substringBefore(" ") ?: "Cliente"
}
