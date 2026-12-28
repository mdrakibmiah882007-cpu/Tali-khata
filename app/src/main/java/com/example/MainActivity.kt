package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.PartyType
import com.example.data.TaliKhataRepository
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.PartyEditorSheet
import com.example.ui.screens.CashboxScreen
import com.example.ui.screens.KhataHomeScreen
import com.example.ui.screens.PartyDetailScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TaliKhataTheme
import com.example.ui.viewmodel.TaliKhataViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val KHATA = "khata"
    const val CASHBOX = "cashbox"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val PARTY_DETAIL = "party/{partyId}"
    fun partyDetail(partyId: String) = "party/$partyId"
}

private data class BottomNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navItems = listOf(
    BottomNavItem(Routes.KHATA, R.string.nav_khata, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_khata"),
    BottomNavItem(Routes.CASHBOX, R.string.nav_cashbox, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_cashbox"),
    BottomNavItem(Routes.REPORTS, R.string.nav_reports, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    BottomNavItem(Routes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TaliKhataTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            TaliKhataAuthenticatedApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
            )
        }
    }
}

@Composable
private fun TaliKhataAuthenticatedApp(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TaliKhataViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = TaliKhataRepository(db = db, auth = Firebase.auth)
                TaliKhataViewModel(
                    repository = repository,
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                )
            }
        },
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val partiesState by viewModel.partiesState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val cashState by viewModel.cashEntriesState.collectAsStateWithLifecycle()
    val filteredParties by viewModel.filteredParties.collectAsStateWithLifecycle()
    val khataSummary by viewModel.khataSummary.collectAsStateWithLifecycle()
    val cashboxSummary by viewModel.cashboxSummary.collectAsStateWithLifecycle()
    val last7DaysFlow by viewModel.last7DaysCashFlow.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val partyFilter by viewModel.partyFilter.collectAsStateWithLifecycle()
    val partySort by viewModel.partySort.collectAsStateWithLifecycle()
    val cashPeriod by viewModel.cashPeriod.collectAsStateWithLifecycle()
    val reportPeriod by viewModel.reportPeriod.collectAsStateWithLifecycle()

    var showAddPartySheet by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in navItems.map { it.route }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.KHATA,
                    ) {
                        composable(Routes.KHATA) {
                            KhataHomeScreen(
                                profile = profile,
                                summary = khataSummary,
                                partiesState = partiesState,
                                filteredParties = filteredParties,
                                searchQuery = searchQuery,
                                activeFilter = partyFilter,
                                activeSort = partySort,
                                onSearchChange = viewModel::setSearchQuery,
                                onFilterChange = viewModel::setPartyFilter,
                                onSortChange = viewModel::setPartySort,
                                onPartyClick = { party ->
                                    navController.navigate(Routes.partyDetail(party.id))
                                },
                                onAddPartyClick = { showAddPartySheet = true },
                            )
                        }

                        composable(Routes.CASHBOX) {
                            CashboxScreen(
                                profile = profile,
                                summary = cashboxSummary,
                                cashState = cashState,
                                selectedPeriod = cashPeriod,
                                onPeriodChange = viewModel::setCashPeriod,
                                onAddCashEntry = { type, amount, category, note, millis ->
                                    viewModel.addCashEntry(type, amount, category, note, millis)
                                },
                                onUpdateCashEntry = { id, type, amount, category, note, millis ->
                                    viewModel.updateCashEntry(id, type, amount, category, note, millis)
                                },
                                onDeleteCashEntry = { id ->
                                    viewModel.deleteCashEntry(id)
                                },
                            )
                        }

                        composable(Routes.REPORTS) {
                            val allParties = (partiesState as? UiState.Success)?.data ?: emptyList()
                            val allTxs = (transactionsState as? UiState.Success)?.data ?: emptyList()
                            ReportsScreen(
                                profile = profile,
                                khataSummary = khataSummary,
                                cashboxSummary = cashboxSummary,
                                parties = allParties,
                                transactions = allTxs,
                                last7DaysFlow = last7DaysFlow,
                                selectedPeriod = reportPeriod,
                                onPeriodChange = viewModel::setReportPeriod,
                                onPartyClick = { party ->
                                    navController.navigate(Routes.partyDetail(party.id))
                                },
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                profile = profile,
                                userEmail = userEmail,
                                onSaveProfile = { name, owner, phone, address, openingCash, template, useBn ->
                                    viewModel.saveProfile(
                                        name, owner, phone, address, openingCash, template, useBn
                                    )
                                },
                                onToggleBengaliDigits = viewModel::toggleBengaliDigits,
                                onSignOutClick = {
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                },
                            )
                        }

                        composable(
                            route = Routes.PARTY_DETAIL,
                            arguments = listOf(navArgument("partyId") { type = NavType.StringType }),
                        ) { entry ->
                            val partyId = entry.arguments?.getString("partyId").orEmpty()
                            val allParties = (partiesState as? UiState.Success)?.data ?: emptyList()
                            val allTxs = (transactionsState as? UiState.Success)?.data ?: emptyList()
                            val party = allParties.firstOrNull { it.id == partyId }

                            if (party == null) {
                                LaunchedEffect(partyId, partiesState) {
                                    if (partiesState is UiState.Success) {
                                        navController.popBackStack()
                                    }
                                }
                            } else {
                                val partyTxs = remember(allTxs, partyId) {
                                    allTxs.filter { it.partyId == partyId }
                                }
                                PartyDetailScreen(
                                    party = party,
                                    transactions = partyTxs,
                                    profile = profile,
                                    onBack = { navController.popBackStack() },
                                    onAddTransaction = { direction, amount, note, millis ->
                                        viewModel.addTransaction(party, direction, amount, note, millis)
                                    },
                                    onUpdateTransaction = { tx, direction, amount, note, millis ->
                                        viewModel.updateTransaction(tx, direction, amount, note, millis)
                                    },
                                    onDeleteTransaction = { tx ->
                                        viewModel.deleteTransaction(tx)
                                    },
                                    onUpdateParty = { name, phone, address, type, note ->
                                        viewModel.updateParty(party.id, name, phone, address, type, note)
                                    },
                                    onDeleteParty = {
                                        viewModel.deleteParty(party.id) {
                                            navController.popBackStack()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPartySheet) {
        PartyEditorSheet(
            defaultType = PartyType.CUSTOMER,
            onDismiss = { showAddPartySheet = false },
            onSave = { name, phone, address, type, note ->
                showAddPartySheet = false
                viewModel.addParty(name, phone, address, type, note) { newId ->
                    navController.navigate(Routes.partyDetail(newId))
                }
            },
        )
    }
}
