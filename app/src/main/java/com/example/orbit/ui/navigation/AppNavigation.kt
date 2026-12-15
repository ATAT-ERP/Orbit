package com.example.orbit.ui.navigation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Menu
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.example.orbit.dto.ActiveCompany
import com.example.orbit.dto.NetworkModule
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
    Routes.REPORTS -> "Libros y balances"
    Routes.DEADLINES -> "Vencimientos"
    Routes.DEADLINE_DETAIL -> "Detalle del vencimiento"
    else -> null
}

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

    val logout: () -> Unit = {
        onLogout()
        // Navegamos a LOGIN y limpiamos TODO el historial
        navController.navigate(Routes.LOGIN) {
            popUpTo(0)
        }
    }
    val changeCompany: () -> Unit = {
        // Volvemos a elegir empresa, sacando Home del historial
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
                    val loginViewModel: LoginViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return LoginViewModel(NetworkModule.authRepository) as T
                            }
                        }
                    )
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
                    val companySelectionViewModel: CompanySelectionViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return CompanySelectionViewModel(NetworkModule.companyRepository) as T
                            }
                        }
                    )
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
                    val homeViewModel: HomeViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return HomeViewModel(
                                    NetworkModule.accountingRepository,
                                    NetworkModule.billingRepository,
                                    NetworkModule.deadlineRepository
                                ) as T
                            }
                        }
                    )
                    HomeScreen(
                        viewModel = homeViewModel,
                        onOpenCloud = { openSection(Routes.CLOUD) },
                        onOpenInvoices = { openSection(Routes.INVOICES) },
                        onOpenJournalEntries = { openSection(Routes.JOURNAL_ENTRIES) },
                        onOpenReports = { openSection(Routes.REPORTS) },
                        onOpenDeadlines = { openSection(Routes.DEADLINES) }
                    )
                }

                composable(Routes.PROFILE) {
                    val profileViewModel: ProfileViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return ProfileViewModel(NetworkModule.userRepository) as T
                            }
                        }
                    )
                    ProfileScreen(viewModel = profileViewModel)
                }

                composable(Routes.CLOUD) { backStackEntry ->
                    val cloudViewModel: CloudViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return CloudViewModel(NetworkModule.cloudRepository) as T
                            }
                        }
                    )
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
                    val cloudUploadViewModel: CloudUploadViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return CloudUploadViewModel(NetworkModule.cloudRepository) as T
                            }
                        }
                    )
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
                    val invoicesViewModel: InvoicesViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return InvoicesViewModel(NetworkModule.billingRepository) as T
                            }
                        }
                    )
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
                    val invoiceDetailViewModel: InvoiceDetailViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return InvoiceDetailViewModel(
                                    NetworkModule.billingRepository,
                                    kind,
                                    documentId
                                ) as T
                            }
                        }
                    )
                    InvoiceDetailScreen(viewModel = invoiceDetailViewModel)
                }

                composable(Routes.JOURNAL_ENTRIES) {
                    val journalEntriesViewModel: JournalEntriesViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return JournalEntriesViewModel(NetworkModule.accountingRepository) as T
                            }
                        }
                    )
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
                    val journalEntryDetailViewModel: JournalEntryDetailViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return JournalEntryDetailViewModel(
                                    NetworkModule.accountingRepository,
                                    entryId
                                ) as T
                            }
                        }
                    )
                    JournalEntryDetailScreen(viewModel = journalEntryDetailViewModel)
                }

                composable(Routes.REPORTS) {
                    val reportsViewModel: ReportsViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return ReportsViewModel(NetworkModule.accountingRepository) as T
                            }
                        }
                    )
                    ReportsScreen(viewModel = reportsViewModel)
                }

                composable(Routes.DEADLINES) { backStackEntry ->
                    val deadlinesViewModel: DeadlinesViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return DeadlinesViewModel(NetworkModule.deadlineRepository) as T
                            }
                        }
                    )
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
                    val deadlineDetailViewModel: DeadlineDetailViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return DeadlineDetailViewModel(
                                    NetworkModule.deadlineRepository,
                                    deadlineId
                                ) as T
                            }
                        }
                    )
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
}