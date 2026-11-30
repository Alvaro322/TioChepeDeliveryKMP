package com.tiochepe.delivery.audit

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AndroidDeliveryAuditTest {
    @Test
    fun android_manifest_no_declara_permisos_innecesarios() {
        val manifest = projectRoot()
            .resolve("androidApp")
            .resolve("src")
            .resolve("main")
            .resolve("AndroidManifest.xml")
            .readText()

        val forbiddenPermissions = listOf(
            // M11A: ACCESS_FINE_LOCATION y ACCESS_COARSE_LOCATION ya no se prohiben (punto de entrega
            // del cliente y posicion del repartidor; se piden en tiempo de ejecucion).
            "android.permission.CAMERA",
            "android.permission.READ_CONTACTS",
            "android.permission.RECORD_AUDIO",
            // M11B: POST_NOTIFICATIONS se permite (notificacion visible del seguimiento del reparto).
            // La ubicacion en segundo plano sigue prohibida: solo se comparte con servicio en primer plano.
            "android.permission.ACCESS_BACKGROUND_LOCATION",
            "android.permission.BODY_SENSORS",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO"
        )

        forbiddenPermissions.forEach { permission ->
            assertFalse(manifest.contains(permission), "Permiso innecesario detectado: $permission")
        }
    }

    @Test
    fun android_manifest_no_declara_servicios_o_receptores_en_segundo_plano() {
        val manifest = projectRoot()
            .resolve("androidApp")
            .resolve("src")
            .resolve("main")
            .resolve("AndroidManifest.xml")
            .readText()

        // M11B: el unico servicio permitido es el seguimiento del reparto, en primer plano y no exportado.
        assertEquals(1, Regex("<service").findAll(manifest).count(), "Solo se espera el servicio de seguimiento.")
        val servicio = manifest.substringAfter("<service").substringBefore("/>")
        assertTrue(servicio.contains("SeguimientoUbicacionService"))
        assertTrue(servicio.contains("android:foregroundServiceType=\"location\""))
        assertTrue(servicio.contains("android:exported=\"false\""))
        assertTrue(manifest.contains("android.permission.FOREGROUND_SERVICE_LOCATION"))
        assertFalse(manifest.contains("<receiver"), "No se esperan receptores para automatizacion en segundo plano.")
    }

    @Test
    fun seguimiento_en_vivo_m11b_solo_durante_el_reparto() {
        val root = projectRoot()
        val rules = root.resolve("firestore.rules").readText()
        val escritura = rules.substringAfter("function canWriteTracking(order)").substringBefore("function validTrackingData")
        assertTrue(escritura.contains("hasRole(\"repartidor\")"))
        assertTrue(escritura.contains("order.estado == \"en_camino\""))
        assertTrue(escritura.contains("order.get(\"repartidorId\", \"\") == request.auth.uid"))

        val datos = rules.substringAfter("function validTrackingData(data)").substringBefore("function canReadTracking")
        assertTrue(datos.contains("hasOnly(["))
        assertTrue(datos.contains("data.fechaActualizacion == request.time"))
        assertTrue(datos.contains("data.finalizado is bool"))

        val lectura = rules.substringAfter("function canReadTracking(order)").substringBefore("function validTransition")
        assertTrue(lectura.contains("role() == \"cliente\" && order.clienteId == request.auth.uid"))
        assertTrue(lectura.contains("role() == \"admin\""))
        assertFalse(lectura.contains("recepcion"))
        assertFalse(lectura.contains("cocina"))

        val match = rules.substringAfter("match /seguimiento/{pedidoId}").substringBefore("}")
        assertTrue(match.contains("allow read: if canReadTracking(orderData(pedidoId))"))
        assertTrue(match.contains("canWriteTracking(orderData(pedidoId))"))
        assertTrue(match.contains("allow delete: if false"))

        val servicio = root.resolve(
            "shared/src/androidMain/kotlin/com/tiochepe/delivery/seguimiento/SeguimientoUbicacionService.kt"
        ).readText()
        assertTrue(servicio.contains("Compartiendo ubicación del reparto"))
        assertTrue(servicio.contains("FOREGROUND_SERVICE_TYPE_LOCATION"))
        assertFalse(servicio.contains("ACCESS_BACKGROUND_LOCATION"))

        val docs = root.resolve("README.md").readText().lowercase()
        assertTrue(docs.contains("solo se comparte durante el reparto"))
    }

    @Test
    fun codigo_principal_no_imprime_logs_tecnicos() {
        val roots = listOf(
            projectRoot().resolve("shared/src/commonMain/kotlin"),
            projectRoot().resolve("shared/src/androidMain/kotlin"),
            projectRoot().resolve("androidApp/src/main/kotlin")
        )
        val forbiddenCalls = listOf("Log.", "println(", "printStackTrace", "Timber.")
        val findings = roots
            .flatMap { root -> root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() }
            .flatMap { file ->
                val text = file.readText()
                forbiddenCalls.filter { call -> text.contains(call) }.map { call -> "${file.name}:$call" }
            }

        assertTrue(findings.isEmpty(), "No debe haber logs técnicos en código principal: $findings")
    }

    @Test
    fun login_registro_y_header_usan_logo_compartido() {
        val commonMain = projectRoot().resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation")
        val login = commonMain.resolve("login/LoginScreen.kt").readText()
        val register = commonMain.resolve("register/RegisterScreen.kt").readText()
        val header = commonMain.resolve("screen/ModuleLayout.kt").readText()

        assertTrue(login.contains("TioChepeLogo("))
        assertTrue(register.contains("TioChepeLogo("))
        assertTrue(header.contains("TioChepeLogo("))
    }

    @Test
    fun login_y_registro_no_muestran_textos_demo() {
        val commonMain = projectRoot().resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation")
        val login = commonMain.resolve("login/LoginScreen.kt").readText().lowercase()
        val register = commonMain.resolve("register/RegisterScreen.kt").readText().lowercase()
        val forbidden = listOf("demo", "demostraci", "prototipo", "fake")

        forbidden.forEach { word ->
            assertFalse(login.contains(word), "Login contiene texto no final: $word")
            assertFalse(register.contains(word), "Registro contiene texto no final: $word")
        }
    }

    @Test
    fun common_main_no_depende_de_android_ni_firebase() {
        val root = projectRoot().resolve("shared/src/commonMain/kotlin")
        val forbidden = listOf("android.", "com.google.firebase", "FirebaseAuth", "FirebaseFirestore")
        val findings = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                val text = file.readText()
                forbidden.filter { text.contains(it) }.map { "${file.name}:$it" }
            }
            .toList()

        assertTrue(findings.isEmpty(), "commonMain no debe depender de Android/Firebase: $findings")
    }

    @Test
    fun no_existe_nombre_de_sesion_fijo_en_pantallas_reales() {
        val fixedSessionName = "Al" + "varo"
        val root = projectRoot().resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation")
        val findings = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { file -> file.readText().contains(fixedSessionName) }
            .map { it.name }
            .toList()

        assertTrue(findings.isEmpty(), "No debe quedar nombre fijo de sesion en UI: $findings")
    }

    @Test
    fun pantallas_con_listas_potenciales_usan_lista_perezosa_acotada() {
        val commonMain = projectRoot().resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation")
        val files = listOf(
            commonMain.resolve("client/ClienteScreen.kt"),
            commonMain.resolve("recepcion/RecepcionScreen.kt"),
            commonMain.resolve("cocina/CocinaScreen.kt"),
            commonMain.resolve("repartidor/RepartidorScreen.kt"),
            commonMain.resolve("admin/AdministradorScreen.kt")
        )

        files.forEach { file ->
            assertTrue(file.readText().contains("BoundedLazyList"), "${file.name} debe usar lista perezosa acotada")
        }
    }

    @Test
    fun launcher_icon_no_usa_colores_del_icono_android_por_defecto() {
        val root = projectRoot()
        val background = root.resolve("androidApp/src/main/res/drawable/ic_launcher_background.xml").readText()
        val foreground = root.resolve("androidApp/src/main/res/drawable-v24/ic_launcher_foreground.xml").readText()

        assertFalse(background.contains("#3DDC84"))
        assertTrue(background.contains("#7B1E1E") || background.contains("#4E1414"))
        assertTrue(foreground.contains("#FFB547"))
        assertTrue(foreground.contains("#7B1E1E"))
    }

    @Test
    fun readme_principal_es_honesto_para_auditoria() {
        val readme = projectRoot().resolve("README.md").readText().lowercase()
        val forbiddenClaims = listOf(
            "todo " + "fake",
            "ios " + "funcional",
            "administracion " + "completa",
            "administraci" + "\u00f3n completa",
            "tiempo " + "real",
            "backend rest " + "propio"
        )

        forbiddenClaims.forEach { claim ->
            assertFalse(readme.contains(claim), "README contiene afirmacion no defendible: $claim")
        }
        assertTrue(readme.contains("firebase authentication android"))
        assertTrue(readme.contains("cloud firestore android"))
        assertTrue(readme.contains("apk debug"))
        assertTrue(readme.contains("v1.0.0-rc1"))
    }

    @Test
    fun firestore_rules_y_firebase_json_estan_preparados_para_publicacion_manual() {
        val root = projectRoot()
        val rulesFile = root.resolve("firestore.rules")
        val firebaseJson = root.resolve("firebase.json")

        assertTrue(rulesFile.exists(), "Debe existir firestore.rules")
        assertTrue(firebaseJson.exists(), "Debe existir firebase.json")

        val rules = rulesFile.readText()
        assertTrue(rules.contains("match /usuarios/{uid}"))
        assertTrue(rules.contains("match /productos/{productoId}"))
        assertTrue(rules.contains("match /pedidos/{pedidoId}"))
        assertTrue(rules.contains("match /items/{itemId}"))
        assertTrue(rules.contains("match /historialEstados/{historialId}"))
        assertTrue(rules.contains("validPayment"))
        assertTrue(rules.contains("validRoleValue"))
        assertTrue(rules.contains("validDriverTake"))
        assertTrue(rules.contains("allow delete: if false"))
        assertTrue(firebaseJson.readText().contains("\"rules\": \"firestore.rules\""))
    }

    @Test
    fun reglas_aceptan_resumen_items_al_crear_pedido_m4() {
        val rules = projectRoot().resolve("firestore.rules").readText()
        val create = rules.substringAfter("function validOrderCreate(orderId)").substringBefore("function validOrderUpdate()")
        assertTrue(create.contains("request.resource.data.resumenItems is string"))
        assertTrue(create.contains("request.resource.data.resumenItems.size() <= 300"))
        assertTrue(create.contains("request.resource.data.cantidadItems is int"))
        assertTrue(create.contains("\"resumenItems\","))
        assertTrue(create.contains("\"cantidadItems\","))
        // El resumen solo se escribe al crear: la actualizacion de estado no puede tocarlo.
        val update = rules.substringAfter("function validOrderUpdate()").substringBefore("function validProductData")
        assertTrue(!update.contains("resumenItems"))
    }

    @Test
    fun reglas_separan_datos_de_entrega_m5() {
        val rules = projectRoot().resolve("firestore.rules").readText()
        val create = rules.substringAfter("function validOrderCreate(orderId)").substringBefore("function validOrderUpdate()")
        // El documento del pedido (que lee cocina) ya no acepta datos sensibles.
        assertFalse(create.contains("clienteTelefono"))
        assertFalse(create.contains("\"direccion\""))
        assertFalse(create.contains("\"referencia\""))
        assertTrue(create.contains("existsAfter(deliveryPath(orderId))"))

        assertTrue(rules.contains("match /privado/{privadoId}"))
        val lectura = rules.substringAfter("function canReadDelivery(order)").substringBefore("function deliveryPath")
        assertFalse(lectura.contains("cocina"))
        assertTrue(lectura.contains("(role() == \"recepcion\" && order.estado == \"recibido\")"))
        assertTrue(lectura.contains("order.get(\"repartidorId\", \"\") == request.auth.uid"))
        assertTrue(lectura.contains("order.clienteId == request.auth.uid"))
        assertTrue(lectura.contains("role() == \"admin\""))
        val privado = rules.substringAfter("match /privado/{privadoId}").substringBefore("match /historialEstados")
        assertTrue(privado.contains("allow update, delete: if false;"))
    }

    @Test
    fun reglas_validan_perfil_y_direcciones_solo_del_dueno_m7() {
        val rules = projectRoot().resolve("firestore.rules").readText()
        val perfil = rules.substringAfter("function validProfileFields(data)").substringBefore("function validAddressData")
        assertTrue(perfil.contains("data.telefono.matches('^9[0-9]{8}$')"))
        assertTrue(perfil.contains("data.nombre.size() >= 3"))

        val usuarios = rules.substringAfter("match /usuarios/{uid}").substringBefore("match /direcciones/{direccionId}")
        assertTrue(usuarios.substringAfter("allow create").substringBefore("allow update").contains("validProfileFields(request.resource.data)"))
        assertTrue(usuarios.substringAfter("allow update").contains("validProfileFields(request.resource.data)"))

        val direcciones = rules.substringAfter("match /direcciones/{direccionId}").substringBefore("match /productos/{productoId}")
        assertTrue(direcciones.contains("allow read, delete: if signedIn() && uid == request.auth.uid;"))
        assertTrue(direcciones.substringAfter("allow create").contains("uid == request.auth.uid"))
        assertTrue(direcciones.substringAfter("allow update").contains("uid == request.auth.uid"))
        val campos = rules.substringAfter("function validAddressData(data)").substringBefore("match /usuarios/{uid}")
        assertTrue(campos.contains("data.keys().hasOnly(["))

        val doc = projectRoot().resolve("FIRESTORE_ESTRUCTURA.md").readText()
        assertTrue(doc.contains("usuarios/{uid}/direcciones/{direccionId}"))
    }

    @Test
    fun repositorio_android_escribe_entrega_en_el_mismo_batch_m5() {
        val source = projectRoot()
            .resolve("shared/src/androidMain/kotlin/com/tiochepe/delivery/data/firebase/AndroidFirestoreOrderRepository.kt")
            .readText()
        val create = source.substringAfter("override suspend fun createOrder").substringBefore("batch.commit()")
        assertTrue(create.contains("batch.set(entregaReference(orderReference)"))
        assertFalse(create.contains("FIELD_CLIENTE_TELEFONO to"))
        assertFalse(create.contains("FIELD_DIRECCION to"))
        assertTrue(source.contains("const val PRIVATE_COLLECTION = \"privado\""))
        assertTrue(source.contains("const val DELIVERY_DOCUMENT = \"entrega\""))
    }

    @Test
    fun repositorio_android_no_lee_items_en_las_listas_m4() {
        val source = projectRoot()
            .resolve("shared/src/androidMain/kotlin/com/tiochepe/delivery/data/firebase/AndroidFirestoreOrderRepository.kt")
            .readText()
        val observe = source.substringAfter("private fun observeQuery").substringBefore("private fun sortByNewest")
        assertTrue(!observe.contains("ITEMS_COLLECTION"))
        assertTrue(!observe.contains("loadHistory"))
        assertTrue(source.contains(".limit(limite.toLong())"))
        assertTrue(source.contains("startAfter("))
        assertTrue(source.contains("AggregateField.sum(FIELD_TOTAL_CENTIMOS)"))
    }

    @Test
    fun reglas_permiten_tomar_pedido_con_campos_agregados_por_repartidor() {
        val rules = projectRoot().resolve("firestore.rules").readText()

        assertTrue(rules.contains("let affected = request.resource.data.diff(resource.data).affectedKeys();"))
        assertTrue(rules.contains("function validDriverTake(affected)"))
        assertTrue(rules.contains("resource.data.estado == \"listo_entrega\""))
        assertTrue(rules.contains("request.resource.data.estado == \"en_camino\""))
        assertTrue(rules.contains("request.resource.data.repartidorId == request.auth.uid"))
        assertTrue(rules.contains("request.resource.data.fechaAsignacion == request.time"))
        assertTrue(rules.contains("request.resource.data.fechaActualizacion == request.time"))
        assertTrue(rules.contains("affected.hasOnly(["))
        assertTrue(rules.contains("affected.hasAll(["))
        assertTrue(rules.contains("resource.data.repartidorId == null"))
    }

    @Test
    fun reglas_de_productos_solo_permiten_escribir_al_admin() {
        val rules = projectRoot().resolve("firestore.rules").readText()
        val productos = rules.substringAfter("match /productos/{productoId}").substringBefore("match /pedidos/{pedidoId}")

        assertTrue(productos.contains("allow create: if validProductCreate();"))
        assertTrue(productos.contains("allow update: if validProductUpdate();"))
        assertTrue(productos.contains("allow delete: if hasRole(\"admin\");"))
        assertFalse(productos.contains("allow create, update, delete: if false;"))
        assertTrue(rules.contains("function validProductData(data)"))
        assertTrue(rules.contains("data.precioCentimos is int"))
        assertTrue(rules.contains("data.keys().hasOnly(["))
        assertTrue(rules.substringAfter("function validProductCreate()").substringBefore("}").contains("hasRole(\"admin\")"))
        assertTrue(rules.substringAfter("function validProductUpdate()").substringBefore("}").contains("hasRole(\"admin\")"))
    }

    @Test
    fun reglas_bloquean_asignacion_de_repartidor_a_roles_distintos() {
        val rules = projectRoot().resolve("firestore.rules").readText()

        assertTrue(rules.contains("role() == \"repartidor\" && toStatus in [\"en_camino\", \"entregado\"]"))
        assertTrue(rules.contains("driverUnassigned()"))
        assertTrue(rules.contains("allow delete: if false"))
        assertTrue(rules.contains("validDriverDelivery(affected)"))
    }

    @Test
    fun repositorio_android_envia_campos_firestore_de_asignacion() {
        val repository = projectRoot()
            .resolve("shared/src/androidMain/kotlin/com/tiochepe/delivery/data/firebase/AndroidFirestoreOrderRepository.kt")
            .readText()

        assertTrue(repository.contains("FIELD_ESTADO to nextStatus.toFirestoreValue()"))
        assertTrue(repository.contains("FIELD_FECHA_ACTUALIZACION to FieldValue.serverTimestamp()"))
        assertTrue(repository.contains("updateData[FIELD_REPARTIDOR_ID] = userId"))
        assertTrue(repository.contains("updateData[FIELD_REPARTIDOR_NOMBRE] = actor.nombre"))
        assertTrue(repository.contains("updateData[FIELD_FECHA_ASIGNACION] = FieldValue.serverTimestamp()"))
    }

    @Test
    fun repositorio_android_guarda_estados_firestore_no_textos_visuales() {
        val repository = projectRoot()
            .resolve("shared/src/androidMain/kotlin/com/tiochepe/delivery/data/firebase/AndroidFirestoreOrderRepository.kt")
            .readText()

        assertTrue(repository.contains("EstadoPedido.LISTO_ENTREGA -> \"listo_entrega\""))
        assertTrue(repository.contains("EstadoPedido.EN_CAMINO -> \"en_camino\""))
        assertTrue(repository.contains("\"listo_entrega\" -> EstadoPedido.LISTO_ENTREGA"))
        assertTrue(repository.contains("\"en_camino\" -> EstadoPedido.EN_CAMINO"))
        assertFalse(repository.contains("Listo para entrega"))
        assertFalse(repository.contains("En camino"))
    }

    @Test
    fun seguimiento_esta_documentado_segun_implementacion_actual() {
        val root = projectRoot()
        val docs = listOf(
            root.resolve("SEGUIMIENTO_ESTADOS.md"),
            root.resolve("SINCRONIZACION_DATOS.md"),
            root.resolve("NOTIFICACIONES_EFICIENCIA.md")
        ).joinToString(separator = "\n") { file -> file.readText().lowercase() }

        // M1: las bandejas usan listeners Firestore; la documentacion debe describir ese mecanismo.
        assertTrue(docs.contains("addsnapshotlistener"))
        assertTrue(docs.contains("awaitclose"))
        assertTrue(docs.contains("avisos in-app"))
        assertTrue(docs.contains("actualizacion al refrescar"), "Debe aclarar que catalogo y admin siguen al refrescar.")
    }

    @Test
    fun entrega_zip_y_release_documentan_apk_debug_y_exclusiones() {
        val root = projectRoot()
        val docs = listOf(
            root.resolve("GUIA_ZIP_ENTREGA.md"),
            root.resolve("GUIA_RELEASE_ANDROID.md"),
            root.resolve("RELEASE_CANDIDATE.md")
        ).joinToString(separator = "\n") { file -> file.readText().lowercase() }

        assertTrue(docs.contains("apk debug"))
        assertTrue(docs.contains("v1.0.0-rc1"))
        assertTrue(docs.contains("release firmado"))
        assertTrue(docs.contains("excluir"))
        assertTrue(docs.contains("build/"))
        assertTrue(docs.contains(".gradle/"))
        assertTrue(docs.contains("local.properties"))
    }

    @Test
    fun flujo_principal_abre_modulo_por_rol_sin_selector_visible() {
        // M9: la navegacion por rol se movio de App.kt a AppNavegacion.kt.
        val appDir = projectRoot().resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery")
        val app = listOf("App.kt", "AppNavegacion.kt", "AppEfectos.kt")
            .joinToString(separator = "\n") { name -> appDir.resolve(name).readText() }

        assertTrue(app.contains("SessionRouter.moduleFor(session.rol)"))
        assertFalse(app.contains("Selector de modulos"))
        assertFalse(app.contains("Selector de módulos"))
    }

    @Test
    fun catalogo_cliente_tiene_diseno_delivery_sin_cambiar_firebase() {
        val screen = projectRoot()
            .resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation/client/ClienteScreen.kt")
            .readText()

        assertTrue(screen.contains("FeaturedCatalogBanner"))
        assertTrue(screen.contains("CatalogCategoryChips"))
        assertTrue(screen.contains("LazyVerticalGrid"))
        assertTrue(screen.contains("DeliveryProductCard"))
        assertTrue(screen.contains("CatalogCartBar"))
        assertTrue(screen.contains("ClienteScreenEvent.AddProduct"))
        assertTrue(screen.contains("ClienteScreenEvent.SelectSection(ClienteSection.CARRITO)"))
        assertFalse(screen.contains("FirebaseFirestore"))
        assertFalse(screen.contains("firestore.rules"))
    }

    @Test
    fun mejora_visual_global_usa_componentes_compartidos_y_no_toca_datos() {
        val root = projectRoot()
        val doc = root.resolve("MEJORA_VISUAL_GLOBAL.md").readText()
        val moduleLayout = root.resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation/screen/ModuleLayout.kt").readText()
        val orderCards = root.resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation/screen/OrderCards.kt").readText()
        val login = root.resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation/login/LoginScreen.kt").readText()
        val register = root.resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation/register/RegisterScreen.kt").readText()
        val admin = root.resolve("shared/src/commonMain/kotlin/com/tiochepe/delivery/presentation/admin/AdministradorScreen.kt").readText()

        assertTrue(doc.contains("Login"))
        assertTrue(doc.contains("Registro"))
        assertTrue(doc.contains("Recepcion"))
        assertTrue(doc.contains("Repartidor"))
        assertTrue(moduleLayout.contains("fun AppHeader"))
        assertTrue(moduleLayout.contains("fun RoleHeader"))
        assertTrue(orderCards.contains("fun OrderCard"))
        assertTrue(orderCards.contains("StatusBadge"))
        assertTrue(login.contains("TioChepeLogo("))
        assertTrue(register.contains("TioChepeLogo("))
        assertTrue(admin.contains("Dashboard de supervisi"))
        assertFalse(login.contains("Firebase"))
        assertFalse(register.contains("Firebase"))
        assertFalse(orderCards.contains("Firebase"))
    }

    @Test
    fun ubicacion_m11a_usa_osm_valida_rango_y_no_usa_google_maps_sdk() {
        val root = projectRoot()
        val rules = root.resolve("firestore.rules").readText()
        val ubicacion = rules.substringAfter("function validDeliveryLocation(data)").substringBefore("function validTransition")
        assertTrue(rules.substringAfter("function validDeliveryCreate").contains("validDeliveryLocation(request.resource.data)"))
        assertTrue(ubicacion.contains("data.lat >= -90 && data.lat <= 90"))
        assertTrue(ubicacion.contains("data.lng >= -180 && data.lng <= 180"))
        assertTrue(ubicacion.contains("data.lat is number && data.lng is number"))

        val mapa = root.resolve(
            "shared/src/androidMain/kotlin/com/tiochepe/delivery/presentation/common/MapaEntrega.android.kt"
        ).readText()
        assertTrue(mapa.contains("© OpenStreetMap contributors"))
        assertTrue(mapa.contains("userAgentValue"))
        assertTrue(mapa.contains("FusedLocationProviderClient") || mapa.contains("getFusedLocationProviderClient"))

        val gradle = root.resolve("gradle/libs.versions.toml").readText()
        assertTrue(gradle.contains("org.osmdroid:osmdroid-android"))
        assertFalse(gradle.contains("play-services-maps"), "No se usa Google Maps SDK.")
        assertFalse(gradle.contains("maps-compose"), "No se usa Google Maps SDK.")
    }

    private fun projectRoot(): File {
        val userDir = System.getProperty("user.dir") ?: error("No se encontró user.dir.")
        var current: File? = File(userDir).canonicalFile
        while (current != null) {
            if (current.resolve("settings.gradle.kts").exists()) return current
            current = current.parentFile
        }
        error("No se encontró settings.gradle.kts para ubicar la raíz del proyecto.")
    }
}
