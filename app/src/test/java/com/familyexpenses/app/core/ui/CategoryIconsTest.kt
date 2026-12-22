package com.familyexpenses.app.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Toys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CategoryIconsTest {

    @Test
    fun `suggestIconForCategoryName detects kids, supermarket, and safe defaults`() {
        assertEquals("child_care", suggestIconForCategoryName("Niños"))
        assertEquals("child_care", suggestIconForCategoryName("Gastos niños"))
        assertEquals("child_care", suggestIconForCategoryName("Bebé"))
        assertEquals("toys", suggestIconForCategoryName("Juguetes"))
        assertEquals("shopping_cart", suggestIconForCategoryName("Supermercado"))
        assertEquals("category", suggestIconForCategoryName("Varios", isIncome = false))
        assertEquals("payments", suggestIconForCategoryName("Bonus", isIncome = true))
    }

    @Test
    fun `suggestIconForCategoryName covers household, utility, subscription and finance categories`() {
        assertEquals("bolt", suggestIconForCategoryName("Suministros"))
        assertEquals("bolt", suggestIconForCategoryName("Luz"))
        assertEquals("water_drop", suggestIconForCategoryName("Agua"))
        assertEquals("wifi", suggestIconForCategoryName("Internet"))
        assertEquals("subscriptions", suggestIconForCategoryName("Netflix"))
        assertEquals("celebration", suggestIconForCategoryName("Ocio"))
        assertEquals("local_gas_station", suggestIconForCategoryName("Gasolina"))
        assertEquals("directions_transit", suggestIconForCategoryName("Metro"))
        assertEquals("medication", suggestIconForCategoryName("Farmacia"))
        assertEquals("content_cut", suggestIconForCategoryName("Peluquería"))
        assertEquals("shield", suggestIconForCategoryName("Seguro coche"))
        assertEquals("account_balance", suggestIconForCategoryName("Banco"))
    }

    @Test
    fun `resolveAppIcon maps kids, family, and swap_horiz icons`() {
        assertEquals(Icons.Default.ChildCare, resolveAppIcon("child_care"))
        assertEquals(Icons.Default.ChildFriendly, resolveAppIcon("child_friendly"))
        assertEquals(Icons.Default.Toys, resolveAppIcon("toys"))
        assertEquals(Icons.Default.FamilyRestroom, resolveAppIcon("family_restroom"))
        assertEquals(Icons.Default.SwapHoriz, resolveAppIcon("swap_horiz"))
    }

    @Test
    fun `catalog keys are unique and map to distinct non-fallback icons`() {
        val categoryKeys = AVAILABLE_CATEGORY_ICONS.map { it.key }
        assertEquals(categoryKeys.size, categoryKeys.toSet().size)

        val accountKeys = AVAILABLE_ACCOUNT_ICONS.map { it.key }
        assertEquals(accountKeys.size, accountKeys.toSet().size)
        assertEquals(categoryKeys.toSet(), accountKeys.toSet())

        AVAILABLE_CATEGORY_ICONS
            .filter { it.key != "category" }
            .forEach { option ->
                assertNotEquals(
                    "Icon key '${option.key}' unexpectedly fell back to Category",
                    Icons.Default.Category,
                    resolveAppIcon(option.key),
                )
            }
    }
}
