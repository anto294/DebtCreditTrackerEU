package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavBackStackEntry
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
    val oggi by vm.oggi.collectAsState()

    // Chiude la schermata solo se è ancora quella corrente: un doppio tocco non svuota la pila.
    fun chiudi(entry: NavBackStackEntry) {
        if (nav.currentBackStackEntry?.id == entry.id) nav.popBackStack()
    }

    // Un doppio tocco non deve aprire due volte la stessa schermata.
    fun apri(rotta: String) = nav.navigate(rotta) { launchSingleTop = true }

    NavHost(navController = nav, startDestination = "lista/${TipoPosizione.DEBITO.name}") {

        composable("archivio") { entry ->
            ArchivioScreen(
                posizioni = posizioni,
                pagamenti = pagamenti,
                oggi = oggi,
                onApri = { id -> apri("dettaglio/$id") },
                onRipristina = vm::ripristina,
                onElimina = { vm.elimina(it) {} },
                onIndietro = { chiudi(entry) },
            )
        }

        composable("panoramica") { entry ->
            PanoramicaScreen(
                posizioni = posizioni,
                pagamenti = pagamenti,
                oggi = oggi,
                onApri = { id -> apri("dettaglio/$id") },
                onIndietro = { chiudi(entry) },
            )
        }

        composable("impostazioni") { entry ->
            val messaggio by vm.messaggio.collectAsState()
            ImpostazioniScreen(
                sezioni = {
                    val notifiche by vm.notifiche.collectAsState()
                    SezioneNotifiche(notifiche, onCambia = vm::impostaNotifiche)
                    val blocco by vm.bloccoAttivo.collectAsState()
                    SezioneBlocco(blocco, onCambia = vm::impostaBlocco)
                    SezioneBackup(
                        messaggio = messaggio,
                        onEsporta = vm::esportaBackup,
                        onImporta = vm::importaBackup,
                    )
                    SezionePrivacy()
                },
                impostazioni = impostazioni,
                onModalita = { vm.impostaModalita(it) },
                onPalette = { vm.impostaPalette(it) },
                onIndietro = { chiudi(entry) },
            )
        }

        composable("lista/{tipo}") { entry ->
            val tipo = TipoPosizione.valueOf(entry.arguments?.getString("tipo") ?: TipoPosizione.DEBITO.name)
            ListaScreen(
                tipo = tipo,
                posizioni = posizioni,
                pagamenti = pagamenti,
                oggi = oggi,
                onApri = { id -> apri("dettaglio/$id") },
                onNuova = { apri("form/${tipo.name}/0") },
                onImpostazioni = { apri("impostazioni") },
                onPanoramica = { apri("panoramica") },
                onArchivio = { apri("archivio") },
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
                onIndietro = { chiudi(entry) },
                onModifica = { p -> apri("form/${p.tipo.name}/${p.id}") },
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
                onFatto = { chiudi(entry) },
            )
        }
    }
}
