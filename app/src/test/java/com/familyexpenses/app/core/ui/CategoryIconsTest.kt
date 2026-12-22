package com.familyexpenses.app.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Toys
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryIconsTest {

    @Test
    fun `suggestIconForCategoryName detects kids, supermarket, and safe defaults`() {
        assertEquals("child_care", suggestIconForCategoryName("Niños"))
        assertEquals("child_care", suggestIconForCategoryName("Gastos niños"))
        assertEquals("child_care", suggestIconForCategoryName("Bebé"))
        assertEquals("shopping_cart", suggestIconForCategoryName("Supermercado"))
        assertEquals("category", suggestIconForCategoryName("Varios", isIncome = false))
        assertEquals("payments", suggestIconForCategoryName("Bonus", isIncome = true))
    }

    @Test
    fun `resolveAppIcon maps kids and family icons`() {
        assertEquals(Icons.Default.ChildCare, resolveAppIcon("child_care"))
        assertEquals(Icons.Default.ChildFriendly, resolveAppIcon("child_friendly"))
        assertEquals(Icons.Default.Toys, resolveAppIcon("toys"))
        assertEquals(Icons.Default.FamilyRestroom, resolveAppIcon("family_restroom"))
    }
}
