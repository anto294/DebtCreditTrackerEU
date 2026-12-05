package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.runtime.collectAsState
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione

@Composable
fun AppNavigazione(vm: MonitoraggioViewModel) {
    val nav = rememberNavController()
    val posizioni by vm.posizioni.collectAsState()
    val pagamenti by vm.pagamenti.collectAsState()
    val impostazioni by vm.impostazioni.collectAsState()

    NavHost(navController = nav, startDestination = "lista/${TipoPosizione.DEBITO.name}") {

        composable("impostazioni") {
            ImpostazioniScreen(
                impostazioni = impostazioni,
                onModalita = { vm.impostaModalita(it) },
                onPalette = { vm.impostaPalette(it) },
                onIndietro = { nav.popBackStack() },
            )
        }

        composable("lista/{tipo}") { entry ->
            val tipo = TipoPosizione.valueOf(entry.arguments?.getString("tipo") ?: TipoPosizione.DEBITO.name)
            ListaScreen(
                tipo = tipo,
                posizioni = posizioni,
                pagamenti = pagamenti,
                onApri = { id -> nav.navigate("dettaglio/$id") },
                onNuova = { nav.navigate("form/${tipo.name}/0") },
                onImpostazioni = { nav.navigate("impostazioni") },
                onCambiaTipo = { nuovo ->
                    nav.navigate("lista/${nuovo.name}") {
                        popUpTo("lista/{tipo}") { inclusive = true }
                    }
                },
            )
        }

        composable(
            "dettaglio/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            DettaglioScreen(
                id = id,
                vm = vm,
                pagamenti = pagamenti,
                onIndietro = { nav.popBackStack() },
                onModifica = { p -> nav.navigate("form/${p.tipo.name}/${p.id}") },
            )
        }

        composable(
            "form/{tipo}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val tipo = TipoPosizione.valueOf(entry.arguments?.getString("tipo") ?: TipoPosizione.DEBITO.name)
            val id = entry.arguments?.getLong("id") ?: 0L
            FormScreen(
                tipo = tipo,
                id = id,
                vm = vm,
                onFatto = { nav.popBackStack() },
            )
        }
    }
}
