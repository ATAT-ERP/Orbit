package com.example.orbit.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.orbit.dto.NetworkModule
import com.example.orbit.ui.billing.BillingDocumentKind
import com.example.orbit.ui.billing.InvoiceDetailScreen
import com.example.orbit.ui.billing.InvoiceDetailViewModel
import com.example.orbit.ui.billing.InvoicesScreen
import com.example.orbit.ui.billing.InvoicesViewModel
import com.example.orbit.ui.cloud.CloudScreen
import com.example.orbit.ui.cloud.CloudViewModel
import com.example.orbit.ui.company.CompanySelectionScreen
import com.example.orbit.ui.company.CompanySelectionViewModel
import com.example.orbit.ui.home.HomeScreen
import com.example.orbit.ui.home.HomeViewModel
import com.example.orbit.ui.login.LoginScreen
import com.example.orbit.ui.login.LoginViewModel
import com.example.orbit.ui.profile.ProfileScreen
import com.example.orbit.ui.profile.ProfileViewModel

@Composable
fun AppNavigation(
    navController: NavHostController,
    startDestination: String,
    onLogout: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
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
                            NetworkModule.billingRepository
                        ) as T
                    }
                }
            )
            HomeScreen(
                viewModel = homeViewModel,
                onLogout = {
                    onLogout()
                    // Navegamos a LOGIN y limpiamos TODO el historial
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0)
                    }
                },
                onChangeCompany = {
                    // Volvemos a elegir empresa, sacando Home del historial
                    navController.navigate(Routes.COMPANY_SELECTION) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
                onOpenProfile = {
                    // Home queda en el historial: Atrás desde el perfil vuelve a Home
                    navController.navigate(Routes.PROFILE)
                },
                onOpenCloud = {
                    // Igual que el perfil: Atrás desde Archivos vuelve a Home
                    navController.navigate(Routes.CLOUD)
                },
                onOpenInvoices = {
                    // Igual que Archivos: Atrás desde Comprobantes vuelve a Home
                    navController.navigate(Routes.INVOICES)
                }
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

        composable(Routes.CLOUD) {
            val cloudViewModel: CloudViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return CloudViewModel(NetworkModule.cloudRepository) as T
                    }
                }
            )
            CloudScreen(viewModel = cloudViewModel)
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
    }
}