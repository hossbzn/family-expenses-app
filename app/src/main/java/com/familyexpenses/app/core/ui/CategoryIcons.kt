package com.familyexpenses.app.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.Normalizer
import java.util.Locale

data class IconOption(
    val key: String,
    val label: String,
)

val AVAILABLE_CATEGORY_ICONS: List<IconOption> = listOf(
    IconOption("shopping_cart", "Compra"),
    IconOption("home", "Hogar"),
    IconOption("directions_car", "Coche"),
    IconOption("restaurant", "Comida"),
    IconOption("medical_services", "Salud"),
    IconOption("celebration", "Ocio"),
    IconOption("bolt", "Suministros"),
    IconOption("checkroom", "Ropa"),
    IconOption("child_care", "Niños"),
    IconOption("child_friendly", "Bebé"),
    IconOption("toys", "Juguetes"),
    IconOption("family_restroom", "Familia"),
    IconOption("school", "Educación"),
    IconOption("receipt_long", "Facturas"),
    IconOption("water_drop", "Agua"),
    IconOption("wifi", "Internet"),
    IconOption("subscriptions", "Suscrip."),
    IconOption("movie", "Cine / TV"),
    IconOption("sports_esports", "Juegos"),
    IconOption("local_gas_station", "Gasolina"),
    IconOption("directions_transit", "Transporte"),
    IconOption("local_cafe", "Café"),
    IconOption("shopping_bag", "Compras"),
    IconOption("medication", "Farmacia"),
    IconOption("content_cut", "Peluquería"),
    IconOption("devices", "Tecnología"),
    IconOption("flight", "Viajes"),
    IconOption("pets", "Mascotas"),
    IconOption("fitness_center", "Deporte"),
    IconOption("card_giftcard", "Regalos"),
    IconOption("build", "Arreglos"),
    IconOption("payments", "Pagos"),
    IconOption("savings", "Ahorro"),
    IconOption("work", "Trabajo"),
    IconOption("account_balance", "Banco"),
    IconOption("credit_card", "Tarjeta"),
    IconOption("shield", "Seguros"),
    IconOption("home_work", "Casa/Fam."),
    IconOption("account_balance_wallet", "Cartera"),
    IconOption("person", "Personal"),
    IconOption("category", "General"),
)

private val ACCOUNT_PRIORITY_KEYS = listOf(
    "home_work",
    "family_restroom",
    "home",
    "person",
    "account_balance_wallet",
    "account_balance",
    "savings",
    "credit_card",
    "payments",
    "work",
)

val AVAILABLE_ACCOUNT_ICONS: List<IconOption> = run {
    val byKey = AVAILABLE_CATEGORY_ICONS.associateBy { it.key }
    val priority = ACCOUNT_PRIORITY_KEYS.mapNotNull { byKey[it] }
    val prioritySet = priority.map { it.key }.toSet()
    priority + AVAILABLE_CATEGORY_ICONS.filterNot { it.key in prioritySet }
}

fun resolveAppIcon(iconName: String): ImageVector = when (iconName) {
    "shopping_cart" -> Icons.Default.ShoppingCart
    "home" -> Icons.Default.Home
    "directions_car" -> Icons.Default.DirectionsCar
    "restaurant" -> Icons.Default.Restaurant
    "medical_services" -> Icons.Default.MedicalServices
    "celebration" -> Icons.Default.Celebration
    "bolt" -> Icons.Default.Bolt
    "checkroom" -> Icons.Default.Checkroom
    "child_care" -> Icons.Default.ChildCare
    "child_friendly" -> Icons.Default.ChildFriendly
    "toys" -> Icons.Default.Toys
    "family_restroom" -> Icons.Default.FamilyRestroom
    "school" -> Icons.Default.School
    "receipt_long", "receipt" -> Icons.AutoMirrored.Filled.ReceiptLong
    "water_drop" -> Icons.Default.WaterDrop
    "wifi" -> Icons.Default.Wifi
    "subscriptions" -> Icons.Default.Subscriptions
    "movie" -> Icons.Default.Movie
    "sports_esports" -> Icons.Default.SportsEsports
    "local_gas_station" -> Icons.Default.LocalGasStation
    "directions_transit" -> Icons.Default.DirectionsTransit
    "local_cafe" -> Icons.Default.LocalCafe
    "shopping_bag" -> Icons.Default.ShoppingBag
    "medication" -> Icons.Default.Medication
    "content_cut" -> Icons.Default.ContentCut
    "devices" -> Icons.Default.Devices
    "flight" -> Icons.Default.Flight
    "pets" -> Icons.Default.Pets
    "fitness_center" -> Icons.Default.FitnessCenter
    "card_giftcard" -> Icons.Default.CardGiftcard
    "build" -> Icons.Default.Build
    "payments" -> Icons.Default.Payments
    "savings" -> Icons.Default.Savings
    "work" -> Icons.Default.Work
    "account_balance" -> Icons.Default.AccountBalance
    "credit_card" -> Icons.Default.CreditCard
    "shield" -> Icons.Default.Shield
    "home_work" -> Icons.Default.HomeWork
    "account_balance_wallet" -> Icons.Default.AccountBalanceWallet
    "person" -> Icons.Default.Person
    "swap_horiz" -> Icons.Default.SwapHoriz
    else -> Icons.Default.Category
}

private val COMBINING_MARKS = Regex("""\p{InCombiningDiacriticalMarks}+""")

fun suggestIconForCategoryName(name: String, isIncome: Boolean = false): String {
    val normalized = Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .lowercase(Locale.ROOT)
        .trim()

    if (normalized.isEmpty()) return if (isIncome) "payments" else "category"

    return when {
        listOf("nino", "nina", "bebe", "hijo", "hija", "peque", "guarderia", "infantil", "panal")
            .any { normalized.contains(it) } -> "child_care"
        normalized.contains("juguete") -> "toys"
        listOf("super", "mercadona", "compra", "alimen", "frut")
            .any { normalized.contains(it) } -> "shopping_cart"
        listOf("seguro", "poliza")
            .any { normalized.contains(it) } -> "shield"
        listOf("impuesto", "hacienda", "banco", "comision", "ibi")
            .any { normalized.contains(it) } -> "account_balance"
        listOf("tarjeta", "credito")
            .any { normalized.contains(it) } -> "credit_card"
        listOf("gasolina", "combustible", "gasolinera", "diesel", "repostaje")
            .any { normalized.contains(it) } -> "local_gas_station"
        listOf("metro", "autobus", "bus", "tren", "renfe", "tranvia", "abono")
            .any { normalized.contains(it) } -> "directions_transit"
        listOf("transporte", "coche", "parking", "taxi")
            .any { normalized.contains(it) } -> "directions_car"
        listOf("luz", "electr", "energia", "suministro", "iberdrola", "endesa", "naturgy")
            .any { normalized.contains(it) } -> "bolt"
        normalized.contains("agua") -> "water_drop"
        listOf("internet", "wifi", "fibra", "movil", "telefono")
            .any { normalized.contains(it) } -> "wifi"
        listOf("suscrip", "netflix", "spotify", "disney", "hbo", "prime", "youtube", "icloud")
            .any { normalized.contains(it) } -> "subscriptions"
        listOf("cine", "teatro", "concierto", "pelicula")
            .any { normalized.contains(it) } -> "movie"
        listOf("videojuego", "consola", "playstation", "xbox", "nintendo", "steam")
            .any { normalized.contains(it) } -> "sports_esports"
        listOf("ocio", "fiesta", "plan", "evento")
            .any { normalized.contains(it) } -> "celebration"
        listOf("farmacia", "medicament")
            .any { normalized.contains(it) } -> "medication"
        listOf("salud", "medico", "dentista")
            .any { normalized.contains(it) } -> "medical_services"
        listOf("peluqueria", "barberia", "estetica", "belleza")
            .any { normalized.contains(it) } -> "content_cut"
        listOf("tecnologia", "informatica", "ordenador", "electronica")
            .any { normalized.contains(it) } -> "devices"
        listOf("amazon", "bazar", "tienda", "shopping")
            .any { normalized.contains(it) } -> "shopping_bag"
        listOf("hogar", "casa", "alquiler", "hipoteca", "mueble")
            .any { normalized.contains(it) } -> "home"
        listOf("restaurante", "cena", "comida", "bar")
            .any { normalized.contains(it) } -> "restaurant"
        listOf("cafe", "desayuno", "merienda", "panaderia")
            .any { normalized.contains(it) } -> "local_cafe"
        listOf("ropa", "calzado", "zapato")
            .any { normalized.contains(it) } -> "checkroom"
        listOf("mascota", "perro", "gato", "vet")
            .any { normalized.contains(it) } -> "pets"
        listOf("deporte", "gimnasio", "gym")
            .any { normalized.contains(it) } -> "fitness_center"
        listOf("viaje", "vuelo", "hotel", "vacacion")
            .any { normalized.contains(it) } -> "flight"
        normalized.contains("regalo") -> "card_giftcard"
        listOf("factura", "recibo", "gas")
            .any { normalized.contains(it) } -> "receipt_long"
        listOf("colegio", "cole", "educacion", "curso", "libro")
            .any { normalized.contains(it) } -> "school"
        normalized.contains("familia") -> "family_restroom"
        else -> if (isIncome) "payments" else "category"
    }
}
