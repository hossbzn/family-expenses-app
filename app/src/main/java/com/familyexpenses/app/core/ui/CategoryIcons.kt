package com.familyexpenses.app.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Toys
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
    IconOption("directions_car", "Transporte"),
    IconOption("restaurant", "Comida"),
    IconOption("medical_services", "Salud"),
    IconOption("sports_esports", "Ocio"),
    IconOption("receipt_long", "Facturas"),
    IconOption("checkroom", "Ropa"),
    IconOption("child_care", "Niños"),
    IconOption("child_friendly", "Carrito bebé"),
    IconOption("toys", "Juguetes"),
    IconOption("family_restroom", "Familia"),
    IconOption("school", "Educación"),
    IconOption("payments", "Pagos"),
    IconOption("savings", "Ahorro"),
    IconOption("local_cafe", "Café"),
    IconOption("flight", "Viajes"),
    IconOption("pets", "Mascotas"),
    IconOption("fitness_center", "Deporte"),
    IconOption("work", "Trabajo"),
    IconOption("card_giftcard", "Regalos"),
    IconOption("build", "Mantenimiento"),
    IconOption("person", "Personal"),
    IconOption("category", "General"),
)

fun resolveAppIcon(iconName: String): ImageVector = when (iconName) {
    "shopping_cart" -> Icons.Default.ShoppingCart
    "home" -> Icons.Default.Home
    "directions_car" -> Icons.Default.DirectionsCar
    "restaurant" -> Icons.Default.Restaurant
    "medical_services" -> Icons.Default.MedicalServices
    "sports_esports" -> Icons.Default.SportsEsports
    "receipt_long" -> Icons.AutoMirrored.Filled.ReceiptLong
    "checkroom" -> Icons.Default.Checkroom
    "child_care" -> Icons.Default.ChildCare
    "child_friendly" -> Icons.Default.ChildFriendly
    "toys" -> Icons.Default.Toys
    "family_restroom" -> Icons.Default.FamilyRestroom
    "school" -> Icons.Default.School
    "payments" -> Icons.Default.Payments
    "savings" -> Icons.Default.Savings
    "local_cafe" -> Icons.Default.LocalCafe
    "flight" -> Icons.Default.Flight
    "pets" -> Icons.Default.Pets
    "fitness_center" -> Icons.Default.FitnessCenter
    "work" -> Icons.Default.Work
    "card_giftcard" -> Icons.Default.CardGiftcard
    "build" -> Icons.Default.Build
    "person" -> Icons.Default.Person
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
        listOf("nino", "nina", "bebe", "hijo", "hija", "peque", "guarderia", "infantil", "juguete", "panal")
            .any { normalized.contains(it) } -> "child_care"
        listOf("super", "mercadona", "compra", "alimen", "frut")
            .any { normalized.contains(it) } -> "shopping_cart"
        listOf("hogar", "casa", "alquiler", "hipoteca", "mueble")
            .any { normalized.contains(it) } -> "home"
        listOf("transporte", "coche", "gasolina", "metro", "bus", "parking", "taxi")
            .any { normalized.contains(it) } -> "directions_car"
        listOf("restaurante", "cena", "comida", "bar")
            .any { normalized.contains(it) } -> "restaurant"
        listOf("cafe", "desayuno", "merienda", "panaderia")
            .any { normalized.contains(it) } -> "local_cafe"
        listOf("salud", "farmacia", "medico", "dentista")
            .any { normalized.contains(it) } -> "medical_services"
        listOf("ocio", "cine", "juego")
            .any { normalized.contains(it) } -> "sports_esports"
        listOf("ropa", "calzado", "zapato")
            .any { normalized.contains(it) } -> "checkroom"
        listOf("mascota", "perro", "gato", "vet")
            .any { normalized.contains(it) } -> "pets"
        listOf("deporte", "gimnasio", "gym")
            .any { normalized.contains(it) } -> "fitness_center"
        listOf("viaje", "vuelo", "hotel", "vacacion")
            .any { normalized.contains(it) } -> "flight"
        normalized.contains("regalo") -> "card_giftcard"
        listOf("factura", "luz", "agua", "gas", "internet", "suministro")
            .any { normalized.contains(it) } -> "receipt_long"
        listOf("colegio", "cole", "educacion", "curso", "libro")
            .any { normalized.contains(it) } -> "school"
        normalized.contains("familia") -> "family_restroom"
        else -> if (isIncome) "payments" else "category"
    }
}
