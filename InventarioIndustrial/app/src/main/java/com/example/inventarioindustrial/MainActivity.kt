package com.example.inventarioindustrial

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.inventarioindustrial.model.Usuario
import com.example.inventarioindustrial.model.categoriasMaterial
import com.example.inventarioindustrial.ui.components.FormularioMaterial
import com.example.inventarioindustrial.ui.screens.PantallaAlmacen
import com.example.inventarioindustrial.ui.screens.PantallaDetalleMaterial
import com.example.inventarioindustrial.ui.screens.PantallaHistorial
import com.example.inventarioindustrial.ui.screens.PantallaInicio
import com.example.inventarioindustrial.ui.screens.PantallaLogin
import com.example.inventarioindustrial.ui.screens.PantallaSolicitud
import com.example.inventarioindustrial.ui.theme.InventarioIndustrialTema
import com.example.inventarioindustrial.viewmodel.EstadoCarga
import com.example.inventarioindustrial.viewmodel.InventarioViewModel
import com.example.inventarioindustrial.viewmodel.InventarioViewModelFactory
import com.example.inventarioindustrial.viewmodel.SesionViewModel
import com.example.inventarioindustrial.viewmodel.TasaCambioViewModel

// Nombres de las pantallas para la navegación
object Rutas {
    const val INICIO = "inicio"
    const val ALMACEN = "almacen"
    const val SOLICITUD = "solicitud"
    const val HISTORIAL = "historial"
    const val DETALLE = "detalle_material/{idMaterial}"

    fun detalle(idMaterial: Int): String {
        return "detalle_material/$idMaterial"
    }
}

// Botones de la barra inferior
private data class Pestana(val ruta: String, val titulo: String, val icono: ImageVector)

private val pestanas = listOf(
    Pestana(Rutas.INICIO, "Inicio", Icons.Filled.Home),
    Pestana(Rutas.ALMACEN, "Almacén", Icons.Filled.Place),
    Pestana(Rutas.SOLICITUD, "Solicitud", Icons.Filled.ShoppingCart),
    Pestana(Rutas.HISTORIAL, "Historial", Icons.AutoMirrored.Filled.List)
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // La Factory crea la base de datos, Retrofit y los repositorios
        val factory = InventarioViewModelFactory(applicationContext)

        setContent {
            val sesionViewModel: SesionViewModel = viewModel(factory = factory)
            val inventarioViewModel: InventarioViewModel = viewModel(factory = factory)
            val tasaViewModel: TasaCambioViewModel = viewModel(factory = factory)

            val sesion by sesionViewModel.estado.collectAsStateWithLifecycle()

            InventarioIndustrialTema {

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val usuario = sesion.usuario

                    when {
                        sesion.comprobando -> Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }

                        usuario == null -> PantallaLogin(
                            ingresando = sesion.ingresando,
                            error = sesion.error,
                            alCambiarDatos = sesionViewModel::limpiarError,
                            alIngresar = sesionViewModel::iniciarSesion
                        )

                        // key: cada usuario empieza con su propia navegación
                        else -> key(usuario.id) {
                            InventarioIndustrialApp(
                                usuario = usuario,
                                viewModel = inventarioViewModel,
                                tasaViewModel = tasaViewModel,
                                alCerrarSesion = {
                                    inventarioViewModel.limpiarDatosDeSesion()
                                    sesionViewModel.cerrarSesion()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventarioIndustrialApp(
    usuario: Usuario,
    viewModel: InventarioViewModel,
    tasaViewModel: TasaCambioViewModel,
    alCerrarSesion: () -> Unit
) {
    // Datos que vienen de los ViewModel
    val materiales by viewModel.materiales.collectAsStateWithLifecycle()
    val textoBusqueda by viewModel.textoBusqueda.collectAsStateWithLifecycle()
    val categoriaInicio by viewModel.categoriaInicio.collectAsStateWithLifecycle()
    val categoriaAlmacen by viewModel.categoriaAlmacen.collectAsStateWithLifecycle()
    val filtroStock by viewModel.filtroStock.collectAsStateWithLifecycle()
    val cantidadesSolicitud by viewModel.cantidadesSolicitud.collectAsStateWithLifecycle()
    val carga by viewModel.carga.collectAsStateWithLifecycle()
    val ocupado by viewModel.ocupado.collectAsStateWithLifecycle()
    val aviso by viewModel.aviso.collectAsStateWithLifecycle()
    val formulario by viewModel.formulario.collectAsStateWithLifecycle()
    val estadoTasa by tasaViewModel.estado.collectAsStateWithLifecycle()

    var confirmarSalida by rememberSaveable { mutableStateOf(false) }

    // Al entrar se consultan los materiales del servidor
    LaunchedEffect(Unit) {
        viewModel.sincronizar()
    }

    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    fun navegarA(ruta: String) {
        navController.navigate(ruta) {
            popUpTo(
                navController.graph.findStartDestination().id
            ) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Número que se ve sobre el carrito: cuántos materiales distintos hay en la solicitud
    val cantidadEnSolicitud = cantidadesSolicitud.size

    // La barra inferior solo se ve en las pantallas principales
    val mostrarBarraInferior = pestanas.any { it.ruta == rutaActual }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Inventario Industrial",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Sesión: ${usuario.nombre}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::sincronizar,
                        enabled = carga != EstadoCarga.Cargando && !ocupado
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                    }
                    IconButton(
                        onClick = { confirmarSalida = true },
                        enabled = !ocupado
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (mostrarBarraInferior) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    val colores = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    for (pestana in pestanas) {
                        NavigationBarItem(
                            selected = rutaActual == pestana.ruta,
                            onClick = { navegarA(pestana.ruta) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pestana.ruta == Rutas.SOLICITUD && cantidadEnSolicitud > 0) {
                                            Badge {
                                                Text(cantidadEnSolicitud.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(pestana.icono, contentDescription = null)
                                }
                            },
                            label = { Text(pestana.titulo) },
                            colors = colores
                        )
                    }
                }
            }
        }

    ) { espaciado ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espaciado)
        ) {
            // CARGA Y ERRORES DE RED
            if (carga == EstadoCarga.Cargando || ocupado) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            val estadoCarga = carga
            if (estadoCarga is EstadoCarga.Error) {
                Surface(color = MaterialTheme.colorScheme.errorContainer) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = estadoCarga.mensaje +
                                if (materiales.isNotEmpty()) " Se muestran los datos guardados." else "",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::sincronizar) {
                            Text("Reintentar")
                        }
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = Rutas.INICIO,
                modifier = Modifier.weight(1f)
            ) {
                // PANTALLA DE INICIO
                composable(Rutas.INICIO) {
                    PantallaInicio(
                        categorias = categoriasMaterial,
                        materiales = materiales,
                        categoriaSeleccionada = categoriaInicio,
                        alCambiarCategoria = viewModel::cambiarCategoriaInicio,
                        filtroStock = filtroStock,
                        alCambiarFiltro = viewModel::cambiarFiltroStock,
                        alSolicitar = {
                            navegarA(Rutas.ALMACEN)
                        },
                        alAbrirMaterial = { idMaterial ->
                            navController.navigate(Rutas.detalle(idMaterial))
                        },
                        alNuevoMaterial = {
                            if (!ocupado) viewModel.abrirFormulario(null)
                        },
                        carga = carga,
                        ocupado = ocupado,
                        alCargarEjemplos = viewModel::cargarEjemplos,
                        estadoTasa = estadoTasa,
                        alActualizarTasa = tasaViewModel::consultar
                    )
                }

                // PANTALLA DEL ALMACÉN
                composable(Rutas.ALMACEN) {
                    PantallaAlmacen(
                        textoBusqueda = textoBusqueda,
                        alCambiarBusqueda = viewModel::cambiarBusqueda,
                        categorias = categoriasMaterial,
                        categoriaSeleccionada = categoriaAlmacen,
                        alCambiarCategoria = viewModel::cambiarCategoriaAlmacen,
                        materiales = materiales,
                        cantidades = cantidadesSolicitud,
                        alAumentar = viewModel::aumentarCantidad,
                        alDisminuir = viewModel::disminuirCantidad,
                        ocupado = ocupado,
                        alIngresarStock = { idMaterial, cantidad ->
                            viewModel.ingresarStock(idMaterial, cantidad, usuario.id)
                        }
                    )
                }

                // PANTALLA DE LA SOLICITUD
                composable(Rutas.SOLICITUD) {
                    PantallaSolicitud(
                        materiales = materiales,
                        cantidades = cantidadesSolicitud,
                        ocupado = ocupado,
                        alAumentar = viewModel::aumentarCantidad,
                        alDisminuir = viewModel::disminuirCantidad,
                        alVaciar = viewModel::vaciarSolicitud,
                        alConfirmar = { viewModel.confirmarSolicitud(usuario.id) },
                        alIrAlAlmacen = {
                            navegarA(Rutas.ALMACEN)
                        }
                    )
                }

                // SOLICITUDES DEL USUARIO ACTIVO
                composable(Rutas.HISTORIAL) {
                    val solicitudes by remember(usuario.id) {
                        viewModel.observarSolicitudes(usuario.id)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())

                    PantallaHistorial(
                        nombreUsuario = usuario.nombre,
                        solicitudes = solicitudes
                    )
                }

                // PANTALLA DE DETALLE DE UN MATERIAL
                composable(
                    route = Rutas.DETALLE,
                    arguments = listOf(
                        navArgument("idMaterial") {
                            type = NavType.IntType
                        }
                    )
                ) { entrada ->
                    val idMaterial = entrada.arguments?.getInt("idMaterial") ?: 0

                    // Se consulta solo este material y los movimientos del usuario activo
                    val material by remember(idMaterial) {
                        viewModel.observarMaterial(idMaterial)
                    }.collectAsStateWithLifecycle(initialValue = null)

                    val movimientos by remember(idMaterial, usuario.id) {
                        viewModel.observarMovimientos(idMaterial, usuario.id)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())

                    PantallaDetalleMaterial(
                        material = material,
                        movimientos = movimientos,
                        pesosPorDolar = estadoTasa.tasa?.pesosPorDolar,
                        ocupado = ocupado,
                        alVolver = {
                            navController.popBackStack()
                        },
                        alEditar = { materialSeleccionado ->
                            viewModel.abrirFormulario(materialSeleccionado.id)
                        },
                        alEliminar = { id ->
                            viewModel.eliminarMaterial(id) {
                                navController.popBackStack(Rutas.DETALLE, inclusive = true)
                            }
                        }
                    )
                }
            }
        }
    }

    // FORMULARIO PARA REGISTRAR O EDITAR UN MATERIAL
    val formularioAbierto = formulario
    if (formularioAbierto != null) {
        val materialEditado = materiales.firstOrNull { it.id == formularioAbierto.idMaterial }

        if (formularioAbierto.idMaterial == null || materialEditado != null) {
            // Mientras se guarda, la hoja no se puede cerrar deslizando
            val guardando by rememberUpdatedState(ocupado)
            val estadoHoja = rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
                confirmValueChange = { it != SheetValue.Hidden || !guardando }
            )

            ModalBottomSheet(
                onDismissRequest = viewModel::cancelarFormulario,
                sheetState = estadoHoja
            ) {
                FormularioMaterial(
                    materialInicial = materialEditado,
                    codigoRepetido = formularioAbierto.codigoRepetido,
                    ocupado = ocupado,
                    errorServidor = formularioAbierto.error,
                    fotoNueva = formularioAbierto.fotoNueva,
                    alCambiarFoto = viewModel::cambiarFoto,
                    alCambiarCodigo = viewModel::limpiarErrorFormulario,
                    alGuardar = viewModel::guardarMaterial,
                    alCancelar = viewModel::cancelarFormulario
                )
            }
        }
    }

    // RESULTADO DE LAS OPERACIONES
    aviso?.let {
        AlertDialog(
            onDismissRequest = viewModel::cerrarAviso,
            title = { Text(it.titulo) },
            text = { Text(it.mensaje) },
            confirmButton = {
                Button(onClick = viewModel::cerrarAviso) {
                    Text("Aceptar")
                }
            }
        )
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("Cerrar sesión") },
            text = { Text("Se vaciará la solicitud que no hayas confirmado.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmarSalida = false
                        alCerrarSesion()
                    }
                ) {
                    Text("Cerrar sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
