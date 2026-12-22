package com.familyexpenses.app.data.seed

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.data.local.AppDatabase
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseSeederTest {

    private lateinit var database: AppDatabase
    private lateinit var fakePrefs: FakeMigrationPrefs
    private lateinit var seeder: DatabaseSeeder

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        )
            .allowMainThreadQueries()
            .build()
        fakePrefs = FakeMigrationPrefs()
        seeder = DatabaseSeeder(
            database = database,
            accountDao = database.accountDao(),
            categoryDao = database.categoryDao(),
            userPreferencesRepository = fakePrefs,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `fresh install seeds accounts, categories with v6_1 icons, and marks migration applied`() = runBlocking {
        seeder.seedDefaultsIfNeeded()

        val accounts = database.accountDao().getAllAccounts()
        val categories = database.categoryDao().observeCategories().first()

        assertEquals(2, accounts.size)
        assertEquals(11, categories.size)
        assertEquals("celebration", categories.first { it.id == "cat-leisure" }.icon)
        assertEquals("bolt", categories.first { it.id == "cat-bills" }.icon)
        assertTrue(fakePrefs.hasAppliedIconV61Migration())
    }

    @Test
    fun `existing database migrates kids, bills, and leisure once without deadlock and preserves manual edits`() = runBlocking {
        val now = 1_000L
        database.accountDao().upsertAll(
            listOf(
                AccountEntity(
                    id = DatabaseSeeder.PERSONAL_ACCOUNT_ID,
                    name = "Personal",
                    type = AccountType.PERSONAL,
                    currencyCode = "EUR",
                    initialBalanceMinor = 0L,
                    createdAt = now,
                ),
                AccountEntity(
                    id = DatabaseSeeder.FAMILY_ACCOUNT_ID,
                    name = "Familia",
                    type = AccountType.FAMILY,
                    currencyCode = "EUR",
                    initialBalanceMinor = 0L,
                    createdAt = now,
                ),
            ),
        )
        database.categoryDao().upsertAll(
            listOf(
                CategoryEntity(
                    id = "cat-groceries",
                    name = "Supermercado",
                    icon = "shopping_cart",
                    type = CategoryType.EXPENSE,
                    orderIndex = 1,
                    isFavorite = true,
                    favoritePosition = 1,
                    createdAt = now,
                ),
                CategoryEntity(
                    id = "cat-kids",
                    name = "Niños",
                    icon = "shopping_cart",
                    type = CategoryType.EXPENSE,
                    orderIndex = 2,
                    isFavorite = false,
                    favoritePosition = null,
                    createdAt = now,
                ),
                CategoryEntity(
                    id = "cat-bills",
                    name = "Suministros",
                    icon = "receipt_long",
                    type = CategoryType.EXPENSE,
                    orderIndex = 3,
                    isFavorite = true,
                    favoritePosition = 2,
                    createdAt = now,
                ),
                CategoryEntity(
                    id = "cat-leisure",
                    name = "Ocio",
                    icon = "sports_esports",
                    type = CategoryType.EXPENSE,
                    orderIndex = 4,
                    isFavorite = true,
                    favoritePosition = 3,
                    createdAt = now,
                ),
                CategoryEntity(
                    id = "cat-gifts",
                    name = "regalos",
                    icon = "category",
                    type = CategoryType.EXPENSE,
                    orderIndex = 5,
                    isFavorite = false,
                    favoritePosition = null,
                    createdAt = now,
                ),
            ),
        )

        seeder.seedDefaultsIfNeeded()

        val afterMigration = database.categoryDao().observeCategories().first().associateBy { it.id }
        assertEquals("child_care", afterMigration.getValue("cat-kids").icon)
        assertEquals("bolt", afterMigration.getValue("cat-bills").icon)
        assertEquals("celebration", afterMigration.getValue("cat-leisure").icon)
        assertEquals("card_giftcard", afterMigration.getValue("cat-gifts").icon)
        assertEquals("shopping_cart", afterMigration.getValue("cat-groceries").icon)
        assertTrue(fakePrefs.hasAppliedIconV61Migration())

        // User manually reverts Ocio back to sports_esports; second startup must preserve it.
        database.categoryDao().upsert(afterMigration.getValue("cat-leisure").copy(icon = "sports_esports"))
        seeder.seedDefaultsIfNeeded()

        val afterSecondRun = database.categoryDao().observeCategories().first().associateBy { it.id }
        assertEquals("sports_esports", afterSecondRun.getValue("cat-leisure").icon)
    }

    private class FakeMigrationPrefs : UserPreferencesRepository {
        private var iconMigrationApplied = false
        private val privacyFlow = MutableStateFlow(false)
        private val notificationsFlow = MutableStateFlow(true)
        override fun observePrivacyModeEnabled(): Flow<Boolean> = privacyFlow
        override fun setPrivacyModeEnabled(enabled: Boolean) { privacyFlow.value = enabled }
        override fun observeNotificationsEnabled(): Flow<Boolean> = notificationsFlow
        override fun setNotificationsEnabled(enabled: Boolean) { notificationsFlow.value = enabled }
        override fun getLastNotifiedPendingFingerprint(): String = ""
        override fun setLastNotifiedPendingFingerprint(fingerprint: String) {}
        override fun getLastExpensePayingAccountId(): String? = null
        override fun setLastExpensePayingAccountId(accountId: String) {}
        override fun getLastExpenseResponsibleAccountId(): String? = null
        override fun setLastExpenseResponsibleAccountId(accountId: String) {}
        override fun getLastExpenseCategoryId(): String? = null
        override fun setLastExpenseCategoryId(categoryId: String) {}
        override fun getLastIncomeAccountId(): String? = null
        override fun setLastIncomeAccountId(accountId: String) {}
        override fun getLastIncomeCategoryId(): String? = null
        override fun setLastIncomeCategoryId(categoryId: String) {}
        override fun getAccountIcon(accountId: String): String? = null
        override fun setAccountIcon(accountId: String, icon: String) {}
        override fun hasAppliedIconV61Migration(): Boolean = iconMigrationApplied
        override fun setIconV61MigrationApplied() {
            iconMigrationApplied = true
        }
    }
}
