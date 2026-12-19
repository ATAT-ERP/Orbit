package com.example.orbit.ui.navigation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.example.orbit.data.network.NetworkModule
import com.example.orbit.data.session.ActiveCompany
import com.example.orbit.reminders.ReminderConfig
import com.example.orbit.reminders.ReminderScheduler
import com.example.orbit.reminders.ReminderSettings
import com.example.orbit.ui.accounting.ChartOfAccountsScreen
import com.example.orbit.ui.accounting.ChartOfAccountsViewModel
import com.example.orbit.ui.accounting.JournalEntriesScreen
import com.example.orbit.ui.accounting.JournalEntriesViewModel
import com.example.orbit.ui.accounting.JournalEntryDetailScreen
import com.example.orbit.ui.accounting.JournalEntryDetailViewModel
import com.example.orbit.ui.accounting.ReportsScreen
import com.example.orbit.ui.accounting.ReportsViewModel
import com.example.orbit.ui.billing.BillingDocumentKind
import com.example.orbit.ui.billing.InvoiceDetailScreen
import com.example.orbit.ui.billing.InvoiceDetailViewModel
import com.example.orbit.ui.billing.InvoicesScreen
import com.example.orbit.ui.billing.InvoicesViewModel
import com.example.orbit.ui.cloud.CloudScreen
import com.example.orbit.ui.cloud.CloudUploadScreen
import com.example.orbit.ui.cloud.CloudUploadViewModel
import com.example.orbit.ui.cloud.CloudViewModel
import com.example.orbit.ui.company.CompanySelectionScreen
import com.example.orbit.ui.company.CompanySelectionViewModel
import com.example.orbit.ui.deadlines.DeadlineDetailScreen
import com.example.orbit.ui.deadlines.DeadlineDetailViewModel
import com.example.orbit.ui.deadlines.DeadlinesScreen
import com.example.orbit.ui.deadlines.DeadlinesViewModel
import com.example.orbit.ui.deadlines.ReminderSettingsDialog
import com.example.orbit.ui.home.HomeScreen
import com.example.orbit.ui.home.HomeViewModel
import com.example.orbit.ui.login.LoginScreen
import com.example.orbit.ui.login.LoginViewModel
import com.example.orbit.ui.profile.ProfileScreen
import com.example.orbit.ui.profile.ProfileViewModel
import kotlinx.coroutines.launch

// Secciones del menú lateral: muestran la barra con el botón de menú
private val drawerRoutes = setOf(
    Routes.HOME,
    Routes.CLOUD,
    Routes.INVOICES,
    Routes.JOURNAL_ENTRIES,
    Routes.CHART_OF_ACCOUNTS,
    Routes.REPORTS,
    Routes.DEADLINES,
    Routes.PROFILE
)

// Marca que deja la pantalla de subida en Archivos al volver con un documento cargado
private const val CLOUD_UPLOADED_KEY = "cloud_uploaded"

// Marca que deja el detalle en Vencimientos al completar una tarea
private const val DEADLINE_COMPLETED_KEY = "deadline_completed"

// Título de la barra superior; null en las pantallas que no la muestran
private fun screenTitle(route: String?): String? = when (route) {
    Routes.HOME -> "Panel de trabajo"
    Routes.CLOUD -> "Archivos"
    Routes.CLOUD_UPLOAD -> "Subir documento"
    Routes.INVOICES -> "Comprobantes"
    Routes.PROFILE -> "Mi perfil"
    Routes.INVOICE_DETAIL -> "Detalle del comprobante"
    Routes.JOURNAL_ENTRIES -> "Asientos contables"
    Routes.JOURNAL_ENTRY_DETAIL -> "Detalle del asiento"
    Routes.CHART_OF_ACCOUNTS -> "Plan de cuentas"
    Routes.REPORTS -> "Libros y balances"
    Routes.DEADLINES -> "Vencimientos"
    Routes.DEADLINE_DETAIL -> "Detalle del vencimiento"
    else -> null
}

// Crea el ViewModel de una pantalla con las dependencias que recibe
@Composable
private inline fun <reified VM : ViewModel> screenViewModel(noinline create: () -> VM): VM =
    viewModel(factory = viewModelFactory { initializer { create() } })

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppNavigation(
    navController: NavHostController,
    startDestination: String,
    onLogout: () -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route
    val activeCompany by ActiveCompany.current.collectAsState()
    val title = screenTitle(currentRoute)
    val isSection = currentRoute in drawerRoutes
    val context = LocalContext.current.applicationContext
    var showReminders by remember { mutableStateOf(false) }

    val logout: () -> Unit = {
        // Los recordatorios son de este usuario: se apagan al salir
        ReminderSettings(context).save(ReminderConfig())
        ReminderScheduler.cancel(context)
        onLogout()
        navController.navigate(Routes.LOGIN) {
            popUpTo(0)
        }
    }
    val changeCompany: () -> Unit = {
        // Vuelve a la selección de empresa y saca Home del historial
        navController.navigate(Routes.COMPANY_SELECTION) {
            popUpTo(Routes.HOME) { inclusive = true }
        }
    }
    val openSection: (String) -> Unit = { route ->
        // Home queda siempre debajo: Atrás desde cualquier sección vuelve a Home
        navController.navigate(route) {
            popUpTo(Routes.HOME)
            launchSingleTop = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isSection,
        drawerContent = {
            AppDrawerContent(
                companyName = activeCompany?.name.orEmpty(),
                currentRoute = currentRoute,
                onNavigate = { route ->
                    scope.launch { drawerState.close() }
                    openSection(route)
                },
                onChangeCompany = {
                    scope.launch { drawerState.close() }
                    changeCompany()
                },
                onLogout = {
                    scope.launch { drawerState.close() }
                    logout()
                },
                onClose = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                if (title != null) {
                    TopAppBar(
                        title = { Text(title) },
                        navigationIcon = {
                            if (isSection) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Abrir menú")
                                }
                            } else {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver")
                                }
                            }
                        },
                        actions = {
                            if (currentRoute == Routes.DEADLINES) {
                                IconButton(onClick = { showReminders = true }) {
                                    Icon(Icons.Outlined.Settings, contentDescription = "Recordatorios")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                // Las pantallas no vuelven a sumar el espacio de la barra de estado
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                // Rutas públicas
                composable(Routes.LOGIN) {
                    val loginViewModel = screenViewModel { LoginViewModel(NetworkModule.authRepository) }
                    LoginScreen(
                        viewModel = loginViewModel,
                        onLoginSuccess = {
                            // Tras loguearse, va a elegir empresa (no directo a Home)
                            navController.navigate(Routes.COMPANY_SELECTION) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        }
                    )
                }

                // Rutas protegidas
                composable(Routes.COMPANY_SELECTION) {
                    val companySelectionViewModel = screenViewModel { CompanySelectionViewModel(NetworkModule.companyRepository) }
                    CompanySelectionScreen(
                        viewModel = companySelectionViewModel,
                        onCompanySelected = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.COMPANY_SELECTION) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.HOME) {
                    val homeViewModel = screenViewModel {
                        HomeViewModel(
                            NetworkModule.accountingRepository,
                            NetworkModule.billingRepository,
                            NetworkModule.deadlineRepository
                        )
                    }
                    HomeScreen(
                        viewModel = homeViewModel,
                        onOpenCloud = { openSection(Routes.CLOUD) },
                        onOpenInvoices = { openSection(Routes.INVOICES) },
                        onOpenJournalEntries = { openSection(Routes.JOURNAL_ENTRIES) },
                        onOpenChartOfAccounts = { openSection(Routes.CHART_OF_ACCOUNTS) },
                        onOpenReports = { openSection(Routes.REPORTS) },
                        onOpenDeadlines = { openSection(Routes.DEADLINES) }
                    )
                }

                composable(Routes.PROFILE) {
                    val profileViewModel = screenViewModel { ProfileViewModel(NetworkModule.userRepository) }
                    ProfileScreen(viewModel = profileViewModel)
                }

                composable(Routes.CLOUD) { backStackEntry ->
                    val cloudViewModel = screenViewModel { CloudViewModel(NetworkModule.cloudRepository) }
                    val savedState = backStackEntry.savedStateHandle
                    val uploaded by savedState.getStateFlow(CLOUD_UPLOADED_KEY, false).collectAsState()
                    CloudScreen(
                        viewModel = cloudViewModel,
                        uploaded = uploaded,
                        onUploadedHandled = { savedState[CLOUD_UPLOADED_KEY] = false },
                        onUpload = {
                            navController.navigate(Routes.CLOUD_UPLOAD) { launchSingleTop = true }
                        }
                    )
                }

                composable(Routes.CLOUD_UPLOAD) {
                    val cloudUploadViewModel = screenViewModel { CloudUploadViewModel(NetworkModule.cloudRepository) }
                    CloudUploadScreen(
                        viewModel = cloudUploadViewModel,
                        onUploaded = {
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set(CLOUD_UPLOADED_KEY, true)
                            navController.popBackStack()
                        }
                    )
                }

                composable(Routes.INVOICES) {
                    val invoicesViewModel = screenViewModel { InvoicesViewModel(NetworkModule.billingRepository) }
                    InvoicesScreen(
                        viewModel = invoicesViewModel,
                        onOpenDetail = { kind, id ->
                            // La lista queda en el historial: Atrás desde el detalle vuelve a la lista
                            navController.navigate("invoice_detail/${kind.name}/$id")
                        }
                    )
                }

                composable(
                    route = Routes.INVOICE_DETAIL,
                    arguments = listOf(
                        navArgument("kind") { type = NavType.StringType },
                        navArgument("id") { type = NavType.IntType }
                    )
                ) { backStackEntry ->
                    val arguments = requireNotNull(backStackEntry.arguments)
                    val kind = BillingDocumentKind.valueOf(requireNotNull(arguments.getString("kind")))
                    val documentId = arguments.getInt("id")
                    val invoiceDetailViewModel = screenViewModel {
                        InvoiceDetailViewModel(
                            NetworkModule.billingRepository,
                            kind,
                            documentId
                        )
                    }
                    InvoiceDetailScreen(viewModel = invoiceDetailViewModel)
                }

                composable(Routes.JOURNAL_ENTRIES) {
                    val journalEntriesViewModel = screenViewModel { JournalEntriesViewModel(NetworkModule.accountingRepository) }
                    JournalEntriesScreen(
                        viewModel = journalEntriesViewModel,
                        onOpenDetail = { id ->
                            // La lista queda en el historial: Atrás desde el detalle vuelve a la lista
                            navController.navigate("journal_entry_detail/$id")
                        }
                    )
                }

                composable(
                    route = Routes.JOURNAL_ENTRY_DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) { backStackEntry ->
                    val entryId = requireNotNull(backStackEntry.arguments).getInt("id")
                    val journalEntryDetailViewModel = screenViewModel {
                        JournalEntryDetailViewModel(
                            NetworkModule.accountingRepository,
                            entryId
                        )
                    }
                    JournalEntryDetailScreen(viewModel = journalEntryDetailViewModel)
                }

                composable(Routes.CHART_OF_ACCOUNTS) {
                    val chartOfAccountsViewModel = screenViewModel { ChartOfAccountsViewModel(NetworkModule.accountingRepository) }
                    ChartOfAccountsScreen(viewModel = chartOfAccountsViewModel)
                }

                composable(Routes.REPORTS) {
                    val reportsViewModel = screenViewModel { ReportsViewModel(NetworkModule.accountingRepository) }
                    ReportsScreen(viewModel = reportsViewModel)
                }

                composable(Routes.DEADLINES) { backStackEntry ->
                    val deadlinesViewModel = screenViewModel { DeadlinesViewModel(NetworkModule.deadlineRepository) }
                    val savedState = backStackEntry.savedStateHandle
                    val completed by savedState.getStateFlow(DEADLINE_COMPLETED_KEY, false).collectAsState()
                    DeadlinesScreen(
                        viewModel = deadlinesViewModel,
                        completed = completed,
                        onCompletedHandled = { savedState[DEADLINE_COMPLETED_KEY] = false },
                        onOpenDetail = { id ->
                            // La lista queda en el historial: Atrás desde el detalle vuelve a la lista
                            navController.navigate("deadline_detail/$id")
                        }
                    )
                }

                composable(
                    route = Routes.DEADLINE_DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { backStackEntry ->
                    val deadlineId = requireNotNull(backStackEntry.arguments?.getString("id"))
                    val deadlineDetailViewModel = screenViewModel {
                        DeadlineDetailViewModel(
                            NetworkModule.deadlineRepository,
                            deadlineId
                        )
                    }
                    DeadlineDetailScreen(
                        viewModel = deadlineDetailViewModel,
                        // La lista se recarga cuando se vuelve a ella
                        onCompleted = {
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set(DEADLINE_COMPLETED_KEY, true)
                        }
                    )
                }
            }
        }
    }

    if (showReminders) {
        ReminderSettingsDialog(onDismiss = { showReminders = false })
    }
}