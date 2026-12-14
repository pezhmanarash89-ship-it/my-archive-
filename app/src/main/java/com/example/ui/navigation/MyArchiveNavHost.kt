package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.TransactionType
import com.example.ui.screens.archive.ArchiveMainScreen
import com.example.ui.screens.archive.CategoryDetailScreen
import com.example.ui.screens.archive.CategoryFormScreen
import com.example.ui.screens.archive.CustomFieldEditorScreen
import com.example.ui.screens.archive.NestedCategoryBrowserScreen
import com.example.ui.screens.attachment.AttachmentGalleryScreen
import com.example.ui.screens.attachment.ImageViewerScreen
import com.example.ui.screens.finance.FinanceDashboardScreen
import com.example.ui.screens.finance.TransactionDetailScreen
import com.example.ui.screens.finance.TransactionFormScreen
import com.example.ui.screens.finance.TransactionListScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.record.RecordDetailScreen
import com.example.ui.screens.record.RecordFormScreen
import com.example.ui.screens.record.RecordListScreen
import com.example.ui.screens.search.GlobalSearchScreen
import com.example.ui.screens.search.SearchResultsScreen
import com.example.ui.screens.search.TagsManagerScreen
import com.example.ui.screens.settings.BackupScreen
import com.example.ui.screens.settings.RestoreScreen
import com.example.ui.screens.settings.SecuritySettingsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.TrashScreen
import com.example.ui.viewmodel.ArchiveViewModel

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val mainTabs = listOf(
    BottomNavItem(AppRoutes.HOME, "خانه", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavItem(AppRoutes.ARCHIVE, "بایگانی", Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_archive"),
    BottomNavItem(AppRoutes.FINANCE, "مالی", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
    BottomNavItem(AppRoutes.SEARCH, "جستجو", Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
    BottomNavItem(AppRoutes.SETTINGS, "تنظیمات", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun MyArchiveNavHost(viewModel: ArchiveViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute in setOf(
        AppRoutes.HOME,
        AppRoutes.ARCHIVE,
        AppRoutes.FINANCE,
        AppRoutes.SEARCH,
        AppRoutes.SETTINGS
    )

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    val currentDest = backStackEntry?.destination
                    mainTabs.forEach { tab ->
                        val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { switchTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoutes.HOME
            ) {
                // 1. Home
                composable(AppRoutes.HOME) {
                    HomeScreen(
                        viewModel = viewModel,
                        onCreateCategory = { navController.navigate(AppRoutes.createCategory()) },
                        onCreateRecord = { navController.navigate(AppRoutes.createRecord()) },
                        onAddExpense = { navController.navigate(AppRoutes.ADD_EXPENSE) },
                        onAddIncome = { navController.navigate(AppRoutes.ADD_INCOME) },
                        onOpenSearch = { switchTab(AppRoutes.SEARCH) },
                        onOpenCategory = { id -> navController.navigate(AppRoutes.categoryDetail(id)) },
                        onOpenRecord = { id -> navController.navigate(AppRoutes.recordDetail(id)) },
                        onOpenAllRecords = { navController.navigate(AppRoutes.recordList()) },
                        onOpenArchive = { switchTab(AppRoutes.ARCHIVE) },
                        onOpenFinance = { switchTab(AppRoutes.FINANCE) },
                        onOpenAttachments = { navController.navigate(AppRoutes.attachmentGallery()) }
                    )
                }

                // 2. Archive Main
                composable(AppRoutes.ARCHIVE) {
                    ArchiveMainScreen(
                        viewModel = viewModel,
                        onOpenCategory = { id -> navController.navigate(AppRoutes.categoryDetail(id)) },
                        onCreateCategory = { navController.navigate(AppRoutes.createCategory()) },
                        onOpenNestedBrowser = { navController.navigate(AppRoutes.nestedBrowser()) },
                        onOpenAllRecords = { navController.navigate(AppRoutes.recordList()) },
                        onOpenUncategorizedRecords = {
                            navController.navigate(AppRoutes.recordList(mode = "uncategorized"))
                        },
                        onOpenArchivedRecords = {
                            navController.navigate(AppRoutes.recordList(mode = "archived"))
                        },
                        onOpenTagsManager = { navController.navigate(AppRoutes.TAGS_MANAGER) }
                    )
                }

                // 3. Category Detail
                composable(
                    route = AppRoutes.CATEGORY_DETAIL,
                    arguments = listOf(navArgument("categoryId") { type = NavType.LongType })
                ) { entry ->
                    val categoryId = entry.arguments?.getLong("categoryId") ?: 0L
                    CategoryDetailScreen(
                        categoryId = categoryId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenCategory = { id -> navController.navigate(AppRoutes.categoryDetail(id)) },
                        onCreateSubcategory = { parentId ->
                            navController.navigate(AppRoutes.createCategory(parentId))
                        },
                        onEditCategory = { id -> navController.navigate(AppRoutes.editCategory(id)) },
                        onOpenCustomFields = { id -> navController.navigate(AppRoutes.customFieldEditor(id)) },
                        onCreateRecord = { catId -> navController.navigate(AppRoutes.createRecord(catId)) },
                        onOpenRecord = { recId -> navController.navigate(AppRoutes.recordDetail(recId)) }
                    )
                }

                // 4. Nested Category Browser
                composable(
                    route = AppRoutes.NESTED_BROWSER,
                    arguments = listOf(
                        navArgument("parentId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    val parentId = entry.arguments?.getString("parentId")?.toLongOrNull()
                    NestedCategoryBrowserScreen(
                        initialParentId = parentId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenCategory = { id -> navController.navigate(AppRoutes.categoryDetail(id)) },
                        onCreateCategory = { pId -> navController.navigate(AppRoutes.createCategory(pId)) }
                    )
                }

                // 5. Create Category
                composable(
                    route = AppRoutes.CREATE_CATEGORY,
                    arguments = listOf(
                        navArgument("parentId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    val parentId = entry.arguments?.getString("parentId")?.toLongOrNull()
                    CategoryFormScreen(
                        editingCategoryId = null,
                        initialParentId = parentId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // 6. Edit Category
                composable(
                    route = AppRoutes.EDIT_CATEGORY,
                    arguments = listOf(navArgument("categoryId") { type = NavType.LongType })
                ) { entry ->
                    val categoryId = entry.arguments?.getLong("categoryId") ?: 0L
                    CategoryFormScreen(
                        editingCategoryId = categoryId,
                        initialParentId = null,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // 7. Record List
                composable(
                    route = AppRoutes.RECORD_LIST,
                    arguments = listOf(
                        navArgument("categoryId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("mode") {
                            type = NavType.StringType
                            defaultValue = "all"
                        },
                        navArgument("tagId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    val categoryId = entry.arguments?.getString("categoryId")?.toLongOrNull()
                    val mode = entry.arguments?.getString("mode") ?: "all"
                    val tagId = entry.arguments?.getString("tagId")?.toLongOrNull()
                    RecordListScreen(
                        categoryId = categoryId,
                        mode = mode,
                        tagId = tagId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenRecord = { id -> navController.navigate(AppRoutes.recordDetail(id)) },
                        onCreateRecord = { catId -> navController.navigate(AppRoutes.createRecord(catId)) }
                    )
                }

                // 8. Record Detail
                composable(
                    route = AppRoutes.RECORD_DETAIL,
                    arguments = listOf(navArgument("recordId") { type = NavType.LongType })
                ) { entry ->
                    val recordId = entry.arguments?.getLong("recordId") ?: 0L
                    RecordDetailScreen(
                        recordId = recordId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onEditRecord = { id -> navController.navigate(AppRoutes.editRecord(id)) },
                        onOpenRecord = { id -> navController.navigate(AppRoutes.recordDetail(id)) },
                        onOpenAttachmentGallery = { id ->
                            navController.navigate(AppRoutes.attachmentGallery(recordId = id))
                        },
                        onOpenImageViewer = { attId ->
                            navController.navigate(AppRoutes.imageViewer(attId))
                        },
                        onOpenTransaction = { txId ->
                            navController.navigate(AppRoutes.transactionDetail(txId))
                        },
                        onOpenCategory = { catId ->
                            navController.navigate(AppRoutes.categoryDetail(catId))
                        }
                    )
                }

                // 9. Create Record
                composable(
                    route = AppRoutes.CREATE_RECORD,
                    arguments = listOf(
                        navArgument("categoryId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    val categoryId = entry.arguments?.getString("categoryId")?.toLongOrNull()
                    RecordFormScreen(
                        editingRecordId = null,
                        initialCategoryId = categoryId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onSaved = { savedId ->
                            navController.popBackStack()
                            navController.navigate(AppRoutes.recordDetail(savedId))
                        }
                    )
                }

                // 10. Edit Record
                composable(
                    route = AppRoutes.EDIT_RECORD,
                    arguments = listOf(navArgument("recordId") { type = NavType.LongType })
                ) { entry ->
                    val recordId = entry.arguments?.getLong("recordId") ?: 0L
                    RecordFormScreen(
                        editingRecordId = recordId,
                        initialCategoryId = null,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // 11. Custom Field Editor
                composable(
                    route = AppRoutes.CUSTOM_FIELD_EDITOR,
                    arguments = listOf(navArgument("categoryId") { type = NavType.LongType })
                ) { entry ->
                    val categoryId = entry.arguments?.getLong("categoryId") ?: 0L
                    CustomFieldEditorScreen(
                        categoryId = categoryId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 12. Attachment Gallery
                composable(
                    route = AppRoutes.ATTACHMENT_GALLERY,
                    arguments = listOf(
                        navArgument("recordId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("transactionId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    val recordId = entry.arguments?.getString("recordId")?.toLongOrNull()
                    val transactionId = entry.arguments?.getString("transactionId")?.toLongOrNull()
                    AttachmentGalleryScreen(
                        recordId = recordId,
                        transactionId = transactionId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenImageViewer = { attId -> navController.navigate(AppRoutes.imageViewer(attId)) }
                    )
                }

                // 13. Image Viewer
                composable(
                    route = AppRoutes.IMAGE_VIEWER,
                    arguments = listOf(navArgument("attachmentId") { type = NavType.LongType })
                ) { entry ->
                    val attachmentId = entry.arguments?.getLong("attachmentId") ?: 0L
                    ImageViewerScreen(
                        attachmentId = attachmentId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 14. Financial Dashboard
                composable(AppRoutes.FINANCE) {
                    FinanceDashboardScreen(
                        viewModel = viewModel,
                        onAddIncome = { navController.navigate(AppRoutes.ADD_INCOME) },
                        onAddExpense = { navController.navigate(AppRoutes.ADD_EXPENSE) },
                        onOpenTransactionList = { type ->
                            navController.navigate(AppRoutes.transactionList(type))
                        },
                        onOpenTransactionDetail = { id ->
                            navController.navigate(AppRoutes.transactionDetail(id))
                        }
                    )
                }

                // 15. Transaction List
                composable(
                    route = AppRoutes.TRANSACTION_LIST,
                    arguments = listOf(
                        navArgument("type") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    val type = entry.arguments?.getString("type")
                    TransactionListScreen(
                        initialType = type,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenDetail = { id -> navController.navigate(AppRoutes.transactionDetail(id)) },
                        onAddIncome = { navController.navigate(AppRoutes.ADD_INCOME) },
                        onAddExpense = { navController.navigate(AppRoutes.ADD_EXPENSE) }
                    )
                }

                // 16. Add Income
                composable(AppRoutes.ADD_INCOME) {
                    TransactionFormScreen(
                        editingTransactionId = null,
                        initialType = TransactionType.INCOME,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // 17. Add Expense
                composable(AppRoutes.ADD_EXPENSE) {
                    TransactionFormScreen(
                        editingTransactionId = null,
                        initialType = TransactionType.EXPENSE,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // Edit Transaction
                composable(
                    route = AppRoutes.EDIT_TRANSACTION,
                    arguments = listOf(navArgument("transactionId") { type = NavType.LongType })
                ) { entry ->
                    val txId = entry.arguments?.getLong("transactionId") ?: 0L
                    TransactionFormScreen(
                        editingTransactionId = txId,
                        initialType = TransactionType.EXPENSE,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // 18. Transaction Detail
                composable(
                    route = AppRoutes.TRANSACTION_DETAIL,
                    arguments = listOf(navArgument("transactionId") { type = NavType.LongType })
                ) { entry ->
                    val txId = entry.arguments?.getLong("transactionId") ?: 0L
                    TransactionDetailScreen(
                        transactionId = txId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onEdit = { id -> navController.navigate(AppRoutes.editTransaction(id)) },
                        onOpenRecord = { recId -> navController.navigate(AppRoutes.recordDetail(recId)) },
                        onOpenAttachmentGallery = { id ->
                            navController.navigate(AppRoutes.attachmentGallery(transactionId = id))
                        }
                    )
                }

                // 19. Global Search
                composable(AppRoutes.SEARCH) {
                    GlobalSearchScreen(
                        viewModel = viewModel,
                        onOpenSearchResults = { navController.navigate(AppRoutes.SEARCH_RESULTS) },
                        onOpenRecord = { id -> navController.navigate(AppRoutes.recordDetail(id)) },
                        onOpenTransaction = { id -> navController.navigate(AppRoutes.transactionDetail(id)) }
                    )
                }

                // 20. Search Results
                composable(AppRoutes.SEARCH_RESULTS) {
                    SearchResultsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenRecord = { id -> navController.navigate(AppRoutes.recordDetail(id)) },
                        onOpenTransaction = { id -> navController.navigate(AppRoutes.transactionDetail(id)) }
                    )
                }

                // 21. Tags Manager
                composable(AppRoutes.TAGS_MANAGER) {
                    TagsManagerScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenRecordsForTag = { tagId ->
                            navController.navigate(AppRoutes.recordList(tagId = tagId))
                        }
                    )
                }

                // 22. Backup
                composable(AppRoutes.BACKUP) {
                    BackupScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 23. Restore
                composable(AppRoutes.RESTORE) {
                    RestoreScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 24. Security Settings
                composable(AppRoutes.SECURITY_SETTINGS) {
                    SecuritySettingsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 25. General Settings
                composable(AppRoutes.SETTINGS) {
                    SettingsScreen(
                        viewModel = viewModel,
                        onOpenBackup = { navController.navigate(AppRoutes.BACKUP) },
                        onOpenRestore = { navController.navigate(AppRoutes.RESTORE) },
                        onOpenSecurity = { navController.navigate(AppRoutes.SECURITY_SETTINGS) },
                        onOpenTrash = { navController.navigate(AppRoutes.TRASH) },
                        onOpenTags = { navController.navigate(AppRoutes.TAGS_MANAGER) },
                        onOpenAttachments = { navController.navigate(AppRoutes.attachmentGallery()) }
                    )
                }

                // 26. Trash Screen
                composable(AppRoutes.TRASH) {
                    TrashScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
