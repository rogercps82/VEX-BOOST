package com.vexboost.app

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.vexboost.app.apps.InstalledAppInfo
import com.vexboost.app.apps.ShizukuAppManagerConnection
import com.vexboost.app.apps.InstalledAppsRepository
import com.vexboost.app.monitoring.SystemMonitor
import com.vexboost.app.monitoring.SystemSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

private val Black = Color(0xFF090B0D)
private val Panel = Color(0xFF171C20)
private val Orange = Color(0xFFFF781F)
private val Steel = Color(0xFFB8C0C8)
private const val SHIZUKU_REQUEST_CODE = 4102

class MainActivity : ComponentActivity() {
    private val shizukuConnected = mutableStateOf(false)
    private val shizukuAuthorized = mutableStateOf(false)
    private val shizukuMessage = mutableStateOf("Verificando serviço Shizuku…")
    private val snapshot = mutableStateOf<SystemSnapshot?>(null)
    private val apps = mutableStateOf<List<InstalledAppInfo>>(emptyList())
    private val isLoadingApps = mutableStateOf(false)
    private val currentScreen = mutableStateOf("home")
    private val loadError = mutableStateOf<String?>(null)
    private val selectedPackages = mutableStateOf<Set<String>>(emptySet())
    private val showSelectionReview = mutableStateOf(false)
    private val appOperationMessage = mutableStateOf("Selecione apps que podem ficar sem execução em segundo plano.")
    private val boostSystemApplied = mutableStateOf(false)
    private val boostOperationStatus = mutableStateOf("Nenhum ajuste aplicado nesta sessão.")
    private val shizukuManager by lazy { ShizukuAppManagerConnection(this) }

    private val binderReceived = Shizuku.OnBinderReceivedListener { refreshShizukuState() }
    private val binderDead = Shizuku.OnBinderDeadListener {
        shizukuConnected.value = false
        shizukuAuthorized.value = false
        shizukuMessage.value = "Serviço Shizuku desconectado"
    }
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_REQUEST_CODE) {
            // O resultado do diálogo é imediato; a consulta ao Binder confirma o estado persistido.
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                shizukuAuthorized.value = true
                shizukuMessage.value = "Permissão concedida; confirmando com o Shizuku…"
                lifecycleScope.launch {
                    repeat(5) {
                        delay(250)
                        refreshShizukuState()
                        if (shizukuAuthorized.value) return@launch
                    }
                    if (!shizukuAuthorized.value) {
                        shizukuMessage.value = "O Shizuku informou concessão, mas a permissão ainda não foi confirmada. Confira VEX BOOST na lista de apps autorizados do Shizuku."
                    }
                }
            } else {
                refreshShizukuState()
                if (!shizukuAuthorized.value) {
                    shizukuMessage.value = "O Shizuku não concedeu a permissão ao VEX BOOST."
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permissionResult)
        boostSystemApplied.value = getSharedPreferences("vex_boost_profiles", MODE_PRIVATE).contains("original_animation_scales")
        if (boostSystemApplied.value) boostOperationStatus.value = "Há um ajuste de animações ativo. Use RESTAURAR para recuperar os valores originais."
        refreshShizukuState()
        refreshDiagnostics()
        setContent {
            VexBoostScreen(
                shizukuConnected = shizukuConnected.value,
                shizukuAuthorized = shizukuAuthorized.value,
                shizukuMessage = shizukuMessage.value,
                snapshot = snapshot.value,
                apps = apps.value,
                isLoadingApps = isLoadingApps.value,
                currentScreen = currentScreen.value,
                loadError = loadError.value,
                selectedPackages = selectedPackages.value,
                showSelectionReview = showSelectionReview.value,
                appOperationMessage = appOperationMessage.value,
                boostSystemApplied = boostSystemApplied.value,
                boostOperationStatus = boostOperationStatus.value,
                onRequestShizuku = ::requestShizukuPermission,
                onRefresh = ::refreshDiagnostics,
                onOpenApps = ::loadApps,
                onToggleSelection = { packageName, checked ->
                    selectedPackages.value = if (checked) selectedPackages.value + packageName else selectedPackages.value - packageName
                },
                onReviewSelection = { showSelectionReview.value = true },
                onDismissReview = { showSelectionReview.value = false },
                onApplyBackgroundRestriction = ::applyBackgroundRestriction,
                onApplyBoost = ::applyBoostProfile,
                onRestoreBoost = ::restoreBoostProfile,
                onBack = { currentScreen.value = "home" }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshShizukuState()
        refreshDiagnostics()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        Shizuku.removeRequestPermissionResultListener(permissionResult)
        super.onDestroy()
    }

    private fun refreshShizukuState() {
        val connected = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        shizukuConnected.value = connected
        if (!connected) {
            shizukuAuthorized.value = false
            shizukuMessage.value = "Abra o Shizuku e inicie o serviço"
            return
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        shizukuAuthorized.value = granted
        shizukuMessage.value = if (granted) {
            "VEX BOOST autorizado pelo Shizuku"
        } else {
            "Serviço ativo; falta autorizar o VEX BOOST"
        }
    }

    private fun requestShizukuPermission() {
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            shizukuMessage.value = "Inicie o serviço no aplicativo Shizuku primeiro"
            return
        }
        runCatching {
            refreshShizukuState()
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                shizukuAuthorized.value = true
                shizukuMessage.value = "VEX BOOST já está autorizado"
            } else {
                shizukuMessage.value = "Aguardando confirmação de autorização do Shizuku…"
                Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
            }
        }.onFailure {
            shizukuMessage.value = "Não foi possível solicitar autorização: serviço indisponível"
        }
    }

    private fun applyBoostProfile(mode: String, level: String) {
        if (!shizukuConnected.value || !shizukuAuthorized.value) {
            boostOperationStatus.value = "Inicie e autorize o Shizuku para aplicar o ajuste."
            return
        }
        boostOperationStatus.value = "Conectando ao serviço Shizuku…"
        lifecycleScope.launch(Dispatchers.IO) {
            val prefs = getSharedPreferences("vex_boost_profiles", MODE_PRIVATE)
            try {
                val original = shizukuManager.readAnimationScales()
                check(!original.startsWith("ERROR:")) {
                    "Não foi possível ler os valores originais do Android: $original"
                }
                check(original.split(",").size == 3) {
                    "O Android retornou valores originais inválidos: $original"
                }
                if (!prefs.contains("original_animation_scales")) {
                    check(prefs.edit().putString("original_animation_scales", original).commit()) {
                        "Não foi possível guardar os valores originais."
                    }
                }
                val modeBase = when (mode) {
                    "PERFORMANCE" -> 0.5f
                    "BATTERY" -> 0.75f
                    else -> 1.0f
                }
                val levelFactor = when (level) {
                    "MODERATE" -> 0.5f
                    "EXTREME" -> 0.0f
                    else -> 1.0f
                }
                val scale = modeBase * levelFactor
                val value = "$scale,$scale,$scale"
                val result = shizukuManager.writeAnimationScales(value)
                if (result.startsWith("SUCCESS")) {
                    withContext(Dispatchers.Main) {
                        boostSystemApplied.value = true
                        boostOperationStatus.value = "CONFIRMADO: escalas do Android = $value. Apenas animações da interface foram ajustadas."
                    }
                } else {
                    shizukuManager.writeAnimationScales(original)
                    withContext(Dispatchers.Main) {
                        boostSystemApplied.value = false
                        boostOperationStatus.value = "Falha ao aplicar. Os valores anteriores foram restaurados: $result"
                    }
                }
            } catch (error: Exception) {
                withContext(Dispatchers.Main) {
                    boostSystemApplied.value = false
                    boostOperationStatus.value = "Não aplicado: ${error.message ?: "falha de conexão Shizuku"}"
                }
            }
        }
    }

    private fun restoreBoostProfile() {
        val prefs = getSharedPreferences("vex_boost_profiles", MODE_PRIVATE)
        val original = prefs.getString("original_animation_scales", null)
        if (original == null) {
            boostOperationStatus.value = "Não há valores originais salvos para restaurar."
            return
        }
        if (!shizukuConnected.value || !shizukuAuthorized.value) {
            boostOperationStatus.value = "Conecte e autorize o Shizuku para restaurar."
            return
        }
        boostOperationStatus.value = "Restaurando valores originais…"
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val result = shizukuManager.writeAnimationScales(original)
                withContext(Dispatchers.Main) {
                    if (result.startsWith("SUCCESS")) {
                        prefs.edit().remove("original_animation_scales").apply()
                        boostSystemApplied.value = false
                        boostOperationStatus.value = "RESTAURADO: valores originais do Android ($original)."
                    } else {
                        boostOperationStatus.value = "Restauração não confirmada: $result"
                    }
                }
            } catch (error: Exception) {
                withContext(Dispatchers.Main) {
                    boostOperationStatus.value = "Falha ao restaurar: ${error.message ?: "erro desconhecido"}"
                }
            }
        }
    }

    private fun applyBackgroundRestriction(packages: List<String>, restricted: Boolean) {
        if (!shizukuConnected.value || !shizukuAuthorized.value) {
            appOperationMessage.value = "Inicie e autorize o Shizuku antes desta operação."
            return
        }
        appOperationMessage.value = "Lendo estado original e processando ${packages.size} aplicativo(s)…"
        lifecycleScope.launch(Dispatchers.IO) {
            val prefs = getSharedPreferences("vex_boost_appops_originals", MODE_PRIVATE)
            val results = packages.map { pkg ->
                pkg to runCatching {
                    val key = "run_in_background:$pkg"
                    if (restricted) {
                        // Preserve the first known state; never replace it with VEX BOOST's own "ignore".
                        if (!prefs.contains(key)) {
                            val before = shizukuManager.readBackgroundMode(pkg)
                            check(before.startsWith("MODE:")) {
                                "Estado original não pôde ser lido; nada foi alterado ($before)"
                            }
                            check(prefs.edit().putString(key, before.removePrefix("MODE:")).commit()) {
                                "Não foi possível salvar o estado original; nada foi alterado"
                            }
                        }
                        shizukuManager.setBackgroundMode(pkg, "ignore")
                    } else {
                        val original = prefs.getString(key, null)
                            ?: error("Sem estado original salvo. Restauração automática bloqueada para não presumir 'default'.")
                        val result = shizukuManager.setBackgroundMode(pkg, original)
                        if (result.startsWith("SUCCESS_VERIFIED")) {
                            check(prefs.edit().remove(key).commit()) {
                                "Estado restaurado, mas não foi possível limpar o registro local"
                            }
                        }
                        result
                    }
                }.getOrElse { "ERROR: ${it.message ?: "falha"}" }
            }
            val success = results.count { it.second.startsWith("SUCCESS_VERIFIED") }
            val blocked = results.count { it.second.contains("BLOCKED") }
            val failed = results.size - success - blocked
            val summary = results.joinToString("\n") { "${it.first}: ${it.second}" }
            withContext(Dispatchers.Main) {
                appOperationMessage.value = "${if (restricted) "Restrição verificada" else "Restauração verificada"}: $success sucesso(s), $blocked bloqueado(s), $failed falha(s).\n$summary"
                if (restricted) selectedPackages.value = selectedPackages.value - packages.toSet()
            }
        }
    }

    private fun refreshDiagnostics() {
        lifecycleScope.launch {
            snapshot.value = runCatching { SystemMonitor.read(this@MainActivity) }.getOrNull()
        }
    }

    private fun loadApps() {
        currentScreen.value = "apps"
        if (apps.value.isNotEmpty() || isLoadingApps.value) return
        isLoadingApps.value = true
        loadError.value = null
        lifecycleScope.launch {
            try {
                apps.value = withContext(Dispatchers.IO) {
                    InstalledAppsRepository.load(this@MainActivity)
                }
            } catch (_: Exception) {
                loadError.value = "Não foi possível listar os aplicativos instalados."
            } finally {
                isLoadingApps.value = false
            }
        }
    }
}

@Composable
private fun VexBoostScreen(
    shizukuConnected: Boolean,
    shizukuAuthorized: Boolean,
    shizukuMessage: String,
    snapshot: SystemSnapshot?,
    apps: List<InstalledAppInfo>,
    isLoadingApps: Boolean,
    currentScreen: String,
    loadError: String?,
    selectedPackages: Set<String>,
    showSelectionReview: Boolean,
    appOperationMessage: String,
    boostSystemApplied: Boolean,
    boostOperationStatus: String,
    onRequestShizuku: () -> Unit,
    onRefresh: () -> Unit,
    onOpenApps: () -> Unit,
    onToggleSelection: (String, Boolean) -> Unit,
    onReviewSelection: () -> Unit,
    onDismissReview: () -> Unit,
    onApplyBackgroundRestriction: (List<String>, Boolean) -> Unit,
    onApplyBoost: (String, String) -> Unit,
    onRestoreBoost: () -> Unit,
    onBack: () -> Unit
) {
    MaterialTheme(colorScheme = darkColorScheme(
        background = Black, surface = Panel, primary = Orange,
        onBackground = Color.White, onSurface = Color.White
    )) {
        if (currentScreen == "apps") {
            AppsScreen(apps, isLoadingApps, loadError, selectedPackages, showSelectionReview, appOperationMessage, onToggleSelection, onReviewSelection, onDismissReview, onApplyBackgroundRestriction, onBack)
        } else {
            DashboardScreen(
                shizukuConnected, shizukuAuthorized, shizukuMessage,
                snapshot, boostSystemApplied, boostOperationStatus, onRequestShizuku, onRefresh, onOpenApps, onApplyBoost, onRestoreBoost
            )
        }
    }
}

@Composable
private fun DashboardScreen(
    shizukuConnected: Boolean,
    shizukuAuthorized: Boolean,
    shizukuMessage: String,
    snapshot: SystemSnapshot?,
    boostSystemApplied: Boolean,
    boostOperationStatus: String,
    onRequestShizuku: () -> Unit,
    onRefresh: () -> Unit,
    onOpenApps: () -> Unit,
    onApplyBoost: (String, String) -> Unit,
    onRestoreBoost: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(Black).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("VEX BOOST", color = Orange, fontSize = 27.sp, fontWeight = FontWeight.Black)
        Text("HYBRID PERFORMANCE  /  MOTO E20", color = Steel, fontSize = 10.sp)
        BoostModePanel(boostSystemApplied, boostOperationStatus, onApplyBoost, onRestoreBoost)
        SectionCard("DIAGNÓSTICO EM TEMPO REAL") {
            MetricLine("CPU", snapshot?.cpuPercent?.let { "$it%" } ?: "Indisponível")
            MetricLine("RAM", snapshot?.let { "${it.ramUsedMb} / ${it.ramTotalMb} MB" } ?: "Lendo…")
            MetricLine("ARMAZENAMENTO", snapshot?.let { "${"%.1f".format(it.storageUsedGb)} / ${"%.1f".format(it.storageTotalGb)} GB" } ?: "Lendo…")
            MetricLine("BATERIA", snapshot?.batteryPercent?.let { "$it%" } ?: "Indisponível")
            MetricLine("TEMPERATURA DA BATERIA", snapshot?.batteryTemperatureC?.let { "${"%.1f".format(it)} °C" } ?: "Indisponível")
            Text("Leituras locais do Android; CPU pode não estar disponível em algumas versões.", color = Steel, fontSize = 10.sp)
            OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) { Text("ATUALIZAR LEITURAS") }
        }
        SectionCard("ACESSO SHIZUKU") {
            MetricLine("SERVIÇO", if (shizukuConnected) "Conectado" else "Desconectado")
            MetricLine("PERMISSÃO DO VEX BOOST", if (shizukuAuthorized) "Concedida" else "Pendente")
            Text(shizukuMessage, color = Steel, fontSize = 11.sp)
            Button(
                onClick = onRequestShizuku,
                enabled = shizukuConnected && !shizukuAuthorized,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Black)
            ) { Text(if (shizukuAuthorized) "AUTORIZADO" else "AUTORIZAR VEX BOOST", fontWeight = FontWeight.Bold) }
            Text("A permissão é solicitada pelo próprio Android/Shizuku. Nenhum comando é executado nesta etapa.", color = Steel, fontSize = 10.sp)
        }
        SectionCard("FERRAMENTAS") {
            Button(
                onClick = onOpenApps,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Orange)
            ) { Text("BLOATWARE HUNTER — INVENTÁRIO DE APPS") }
            Text("A lista identifica apps do sistema e do usuário. Não presume que apps pré-instalados sejam seguros para remover.", color = Steel, fontSize = 10.sp)
        }
        Text("VEX BOOST não encerra processos nem remove aplicativos automaticamente.", color = Steel, fontSize = 10.sp)
    }
}

@Composable
private fun AppsScreen(
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    error: String?,
    selectedPackages: Set<String>,
    showSelectionReview: Boolean,
    appOperationMessage: String,
    onToggleSelection: (String, Boolean) -> Unit,
    onReviewSelection: () -> Unit,
    onDismissReview: () -> Unit,
    onApplyBackgroundRestriction: (List<String>, Boolean) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Black).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ VOLTAR", color = Orange) }
            Spacer(Modifier.width(8.dp))
            Text("BLOATWARE HUNTER", color = Orange, fontWeight = FontWeight.Black, fontSize = 18.sp)
        }
        Text("${apps.size} aplicativos identificados", color = Steel, fontSize = 11.sp)
        Text(appOperationMessage, color = Color(0xFFFFC266), fontSize = 10.sp)
        Text("Verde: app do usuário. Amarelo: sistema que exige análise. Vermelho: componente protegido.", color = Steel, fontSize = 10.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${selectedPackages.size} selecionado(s)", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = onReviewSelection, enabled = selectedPackages.isNotEmpty()) { Text("REVISAR LOTE") }
        }
        when {
            isLoading -> CircularProgressIndicator(color = Orange, modifier = Modifier.padding(20.dp))
            error != null -> Text(error, color = Color(0xFFFF8A80), modifier = Modifier.padding(12.dp))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                items(apps, key = { it.packageName }) { app -> AppRow(app, selectedPackages.contains(app.packageName), onToggleSelection) }
            }
        }
    }
    if (showSelectionReview) {
        val selected = apps.filter { it.packageName in selectedPackages }
        AlertDialog(
            onDismissRequest = onDismissReview,
            title = { Text("REVISÃO DE SELEÇÃO") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${selected.size} pacote(s) selecionado(s).")
                    selected.forEach { Text("• ${it.label} — ${it.category}", fontSize = 12.sp) }
                    Text("A restrição reduz a execução em segundo plano e pode atrasar notificações, sincronização e alarmes. Só é permitida para apps do usuário; apps de sistema e componentes protegidos são bloqueados. É reversível.", fontSize = 11.sp)
                }
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { onApplyBackgroundRestriction(selected.map { it.packageName }, true) }) { Text("RESTRINGIR EM SEGUNDO PLANO") }
                    TextButton(onClick = { onApplyBackgroundRestriction(selected.map { it.packageName }, false) }) { Text("RESTAURAR EXECUÇÃO") }
                    TextButton(onClick = onDismissReview) { Text("FECHAR") }
                }
            },
            containerColor = Panel,
            titleContentColor = Orange,
            textContentColor = Color.White
        )
    }
}

@Composable
private fun AppRow(app: InstalledAppInfo, selected: Boolean, onToggleSelection: (String, Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(app.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(app.packageName, color = Steel, fontSize = 10.sp)
            Text(app.category, color = Orange, fontSize = 10.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(app.safetyNote, color = when (app.risk.name) { "PROTECTED" -> Color(0xFFFF7777); "REVIEW" -> Color(0xFFFFC266); else -> Color(0xFF75D69A) }, fontSize = 10.sp, modifier = Modifier.weight(1f))
                Checkbox(checked = selected, onCheckedChange = { onToggleSelection(app.packageName, it) }, enabled = app.risk.name != "PROTECTED", colors = CheckboxDefaults.colors(checkedColor = Orange))
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = Orange, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            content()
        }
    }
}

@Composable
private fun MetricLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Steel, fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
