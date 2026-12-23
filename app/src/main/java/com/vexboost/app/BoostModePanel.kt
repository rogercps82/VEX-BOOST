package com.vexboost.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ModeOrange = Color(0xFFFF781F)
private val ModeSteel = Color(0xFFB8C0C8)
private val ModePanel = Color(0xFF171C20)
private val ModeBlack = Color(0xFF090B0D)

private enum class BoostMode(val title: String, val subtitle: String, val icon: String) {
    PERFORMANCE("PERFORMANCE", "Prioriza resposta e fluidez", "⚡"),
    BATTERY("BATERIA", "Prioriza economia de energia", "▰"),
    HYBRID("HÍBRIDO", "Equilibra desempenho e autonomia", "◈")
}
private enum class BoostLevel(val title: String, val detail: String) {
    BALANCED("EQUILÍBRIO", "Ajustes conservadores"),
    MODERATE("MODERADO", "Ajustes intermediários"),
    EXTREME("EXTREMO", "Somente ações compatíveis e validadas")
}

@Composable
fun BoostModePanel() {
    var selectedModeName by rememberSaveable { mutableStateOf(BoostMode.HYBRID.name) }
    var selectedLevelName by rememberSaveable { mutableStateOf(BoostLevel.BALANCED.name) }
    var profileEnabled by rememberSaveable { mutableStateOf(false) }
    val selectedMode = BoostMode.valueOf(selectedModeName)
    val selectedLevel = BoostLevel.valueOf(selectedLevelName)
    val rotation by animateFloatAsState(
        targetValue = if (profileEnabled) 90f else 0f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "mechanicalRotation"
    )

    SectionCard(title = "CENTRAL DE MODOS — HYBRID PERFORMANCE") {
        Text("SELECIONE O COMPORTAMENTO DO VEX BOOST", color = ModeSteel, fontSize = 10.sp)
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            BoostMode.values().forEach { mode ->
                val chosen = selectedMode == mode
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .border(1.dp, if (chosen) ModeOrange else Color(0xFF3A4248), RoundedCornerShape(10.dp))
                        .background(if (chosen) Color(0xFF292018) else ModePanel, RoundedCornerShape(10.dp))
                        .clickable {
                            selectedModeName = mode.name
                            profileEnabled = false
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(mode.icon, color = ModeOrange, fontSize = 21.sp, modifier = Modifier.width(34.dp))
                    Column(Modifier.weight(1f)) {
                        Text(mode.title, color = if (chosen) ModeOrange else Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        Text(mode.subtitle, color = ModeSteel, fontSize = 10.sp)
                    }
                    RadioButton(selected = chosen, onClick = {
                        selectedModeName = mode.name
                        profileEnabled = false
                    }, colors = RadioButtonDefaults.colors(selectedColor = ModeOrange))
                }
            }
        }
        Divider(color = Color(0xFF394148))
        Text("INTENSIDADE DO PERFIL", color = ModeSteel, fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            BoostLevel.values().forEach { level ->
                val chosen = selectedLevel == level
                Column(
                    modifier = Modifier.weight(1f)
                        .border(1.dp, if (chosen) ModeOrange else Color(0xFF3A4248), RoundedCornerShape(8.dp))
                        .background(if (chosen) Color(0xFF292018) else ModePanel, RoundedCornerShape(8.dp))
                        .clickable {
                            selectedLevelName = level.name
                            profileEnabled = false
                        }
                        .padding(vertical = 10.dp, horizontal = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(level.title, color = if (chosen) ModeOrange else Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    if (chosen) Text("●", color = ModeOrange, fontSize = 9.sp)
                }
            }
        }
        Text(selectedLevel.detail, color = ModeSteel, fontSize = 10.sp)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                "⚙",
                color = ModeOrange,
                fontSize = 28.sp,
                modifier = Modifier.rotate(rotation).padding(end = 10.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(if (profileEnabled) "PERFIL SELECIONADO" else "PERFIL PRONTO PARA ATIVAÇÃO", color = if (profileEnabled) ModeOrange else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("${selectedMode.title} / ${selectedLevel.title}", color = ModeSteel, fontSize = 10.sp)
            }
            Switch(
                checked = profileEnabled,
                onCheckedChange = { profileEnabled = it },
                colors = SwitchDefaults.colors(checkedThumbColor = ModeOrange, checkedTrackColor = Color(0xFF70401F))
            )
        }
        AnimatedContent(targetState = profileEnabled, label = "profileStatus") { enabled ->
            Text(
                if (enabled) "Perfil selecionado nesta sessão. As otimizações do sistema ainda não foram aplicadas." else "Escolha o modo e o nível; ative para manter o perfil selecionado.",
                color = if (enabled) ModeOrange else ModeSteel,
                fontSize = 10.sp
            )
        }
        Text(
            "SEGURANÇA: esta seleção ainda não altera CPU, processos, temperatura ou configurações do Android. Nenhuma otimização é aplicada sem implementação e validação específicas.",
            color = Color(0xFFFFC266),
            fontSize = 10.sp
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = ModePanel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = ModeOrange, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            content()
        }
    }
}
