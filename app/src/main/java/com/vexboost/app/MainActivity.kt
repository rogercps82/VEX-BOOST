package com.vexboost.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rikka.shizuku.Shizuku

private val Black = Color(0xFF090B0D)
private val Panel = Color(0xFF171C20)
private val Orange = Color(0xFFFF781F)
private val Steel = Color(0xFFB8C0C8)

class MainActivity : ComponentActivity() {
    private val binderReceived = Shizuku.OnBinderReceivedListener { refreshShizuku() }
    private val binderDead = Shizuku.OnBinderDeadListener { refreshShizuku() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        setContent { VexBoostScreen(shizukuReady = Shizuku.pingBinder()) }
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        super.onDestroy()
    }

    private fun refreshShizuku() {
        // A tela consulta o estado novamente ao ser recriada/retomada.
    }
}

@Composable
private fun VexBoostScreen(shizukuReady: Boolean) {
    MaterialTheme(colorScheme = darkColorScheme(
        background = Black, surface = Panel, primary = Orange,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(Black).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("VEX BOOST", color = Orange, fontSize = 27.sp, fontWeight = FontWeight.Black)
            Text("HYBRID PERFORMANCE  /  ANDROID 11", color = Steel, fontSize = 10.sp)
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CENTRAL DE SISTEMA", color = Steel, fontSize = 11.sp)
                    Text("Diagnóstico aguardando leitura", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("RAM, CPU, armazenamento e bateria serão exibidos somente após coleta real.", color = Steel, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("SHIZUKU", color = Orange, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Text(if (shizukuReady) "SERVIÇO DETECTADO" else "AGUARDANDO SERVIÇO", color = if (shizukuReady) Color(0xFF75D69A) else Steel, fontSize = 11.sp)
                    }
                }
            }
            Text("MÓDULOS", color = Orange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            ModuleCard("MONITORAMENTO", "Leitura real de recursos do aparelho")
            ModuleCard("BLOATWARE HUNTER", "Inventário e classificação com proteção de apps essenciais")
            ModuleCard("GERENCIADOR DE APPS", "Ações individuais e em lote com confirmação")
            ModuleCard("LIMPEZA E BACKUP", "Análise de arquivos e cópias quando tecnicamente possível")
            Spacer(Modifier.weight(1f))
            Text("Nenhuma alteração será aplicada sem confirmação.", color = Steel, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ModuleCard(title: String, subtitle: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(subtitle, color = Steel, fontSize = 11.sp)
        }
    }
}
