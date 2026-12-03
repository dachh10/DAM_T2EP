package com.example.dam_t2ep.ui.screens.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dam_t2ep.App
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ViewModelFactory
import com.example.dam_t2ep.ui.components.CryoBottomNav
import com.example.dam_t2ep.ui.components.CryoNavTab
import com.example.dam_t2ep.ui.components.CryoTopAppBar
import com.example.dam_t2ep.ui.theme.CryoSpacing
import com.example.dam_t2ep.ui.viewmodel.SessionViewModel
import com.example.dam_t2ep.util.AppInfo

/**
 * "Acerca de": brand, institutional record, how the app stores its data, and the
 * way out of the session.
 *
 * The session is read for one reason only: the top app bar shows the operator's
 * initials, exactly as it does on the other two top-level destinations. Everything
 * else the screen shows is either a compile-time constant or a fixed sentence, and
 * the only local state is whether the sign-out confirmation is on screen, which
 * belongs to this composition and nowhere else.
 *
 * No `Scaffold` here, for the same reason as the reports screen: [CryoTopAppBar]
 * already applies the status bar inset itself, and a scaffold would reserve it a
 * second time. The navigation bar closes the column, so it — not the scrolling
 * content — consumes the navigation-bar inset.
 *
 * @param onSelectTab switches to another top-level destination through the bar.
 */
@Composable
fun AboutScreen(
    onSelectTab: (CryoNavTab) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSignOut by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val app = context.applicationContext as App
    val sessionFactory = ViewModelFactory {
        SessionViewModel(
            operatorRepository = app.container.operatorRepository,
            operatorId = app.container.currentOperatorId
        )
    }
    val sessionViewModel: SessionViewModel = viewModel(factory = sessionFactory)
    val session by sessionViewModel.uiState.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CryoTopAppBar(
                subtitle = "Información del proyecto",
                operatorName = session.operator?.fullName ?: "Operador"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CryoSpacing.margin, vertical = CryoSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CryoSpacing.lg)
            ) {
                AboutHero(versionLabel = AppInfo.VERSION_LABEL)

                AboutSection(
                    iconRes = R.drawable.ic_badge,
                    title = "Ficha técnica e institucional",
                    subtitle = "Datos de la asignatura y del proyecto",
                    rows = listOf(
                        AboutRow(
                            iconRes = R.drawable.ic_school,
                            label = "Profesora / Titular",
                            value = AboutInfo.PROFESSOR
                        ),
                        AboutRow(
                            iconRes = R.drawable.ic_menu_book,
                            label = "Materia / Asignatura",
                            value = AboutInfo.SUBJECT
                        ),
                        AboutRow(
                            iconRes = R.drawable.ic_assignment_turned_in,
                            label = "Evaluación",
                            value = AboutInfo.EVALUATION
                        ),
                        AboutRow(
                            iconRes = R.drawable.ic_code,
                            label = "Desarrollador",
                            value = AboutInfo.DEVELOPER
                        )
                    )
                )

                AboutSection(
                    iconRes = R.drawable.ic_security,
                    title = "Seguridad y almacenamiento",
                    subtitle = "Cómo se guardan los datos en el dispositivo",
                    rows = listOf(
                        AboutRow(
                            iconRes = R.drawable.ic_lock,
                            label = "Almacenamiento local",
                            value = "Base de datos Room en el dispositivo"
                        ),
                        AboutRow(
                            iconRes = R.drawable.ic_no_photography,
                            label = "Evidencias fuera de la galería",
                            value = "Fotos, video y firma en el espacio propio de la app"
                        ),
                        AboutRow(
                            iconRes = R.drawable.ic_cloud_off_fill,
                            label = "Modo sin conexión",
                            value = "Funciona sin internet y no envía datos a servidores propios"
                        )
                    )
                )

                AboutLogoutCard(
                    caption = "Al cerrar sesión se cierra la sesión del operador y se vuelve a la " +
                        "pantalla de acceso. Las entregas registradas permanecen en el dispositivo.",
                    onLogout = { showSignOut = true }
                )
            }

            CryoBottomNav(
                selected = CryoNavTab.ABOUT,
                onSelect = onSelectTab
            )
        }
    }

    if (showSignOut) {
        SignOutDialog(
            onCancel = { showSignOut = false },
            onConfirm = {
                showSignOut = false
                onLogout()
            }
        )
    }
}
