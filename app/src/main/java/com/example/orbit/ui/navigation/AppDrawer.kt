package com.example.orbit.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orbit.R
import com.example.orbit.ui.common.SocialLinks
import com.example.orbit.ui.theme.NavigationActive
import com.example.orbit.ui.theme.NavigationTextMuted
import com.example.orbit.ui.theme.TextPrimary

// Menú lateral: encabezado, empresa activa, secciones en el medio y cuenta abajo
@Composable
fun AppDrawerContent(
    companyName: String,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onChangeCompany: () -> Unit,
    onLogout: () -> Unit,
    onClose: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = TextPrimary,
        drawerContentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(12.dp)
        ) {
            // Encabezado: logo y nombre de la app, y botón para cerrar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_atat),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "A.T.A.T. ERP",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cerrar menú",
                        tint = NavigationTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigationActive)
                    .clickable(onClick = onChangeCompany)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Business, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Empresa activa",
                        style = MaterialTheme.typography.labelSmall,
                        color = NavigationTextMuted
                    )
                    Text(
                        text = companyName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.SwapHoriz,
                    contentDescription = "Cambiar de empresa",
                    tint = NavigationTextMuted
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            DrawerItem("Inicio", Icons.Outlined.Home, currentRoute == Routes.HOME) {
                onNavigate(Routes.HOME)
            }
            DrawerItem("Archivos", Icons.Outlined.Cloud, currentRoute == Routes.CLOUD) {
                onNavigate(Routes.CLOUD)
            }
            DrawerItem("Comprobantes", Icons.Outlined.Receipt, currentRoute == Routes.INVOICES) {
                onNavigate(Routes.INVOICES)
            }
            DrawerItem("Asientos contables", Icons.Outlined.Description, currentRoute == Routes.JOURNAL_ENTRIES) {
                onNavigate(Routes.JOURNAL_ENTRIES)
            }
            DrawerItem("Plan de cuentas", Icons.Outlined.AccountTree, currentRoute == Routes.CHART_OF_ACCOUNTS) {
                onNavigate(Routes.CHART_OF_ACCOUNTS)
            }
            DrawerItem("Reportes contables", Icons.Outlined.BarChart, currentRoute == Routes.REPORTS) {
                onNavigate(Routes.REPORTS)
            }
            DrawerItem("Vencimientos", Icons.Outlined.CalendarMonth, currentRoute == Routes.DEADLINES) {
                onNavigate(Routes.DEADLINES)
            }

            Spacer(modifier = Modifier.weight(1f))

            DrawerItem("Mi perfil", Icons.Outlined.Person, currentRoute == Routes.PROFILE) {
                onNavigate(Routes.PROFILE)
            }
            DrawerItem("Cerrar sesión", Icons.AutoMirrored.Outlined.Logout, selected = false, onClick = onLogout)

            SocialLinks(
                color = NavigationTextMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        icon = { Icon(icon, contentDescription = null) },
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = NavigationActive,
            unselectedContainerColor = Color.Transparent,
            selectedIconColor = Color.White,
            unselectedIconColor = NavigationTextMuted,
            selectedTextColor = Color.White,
            unselectedTextColor = NavigationTextMuted
        )
    )
}