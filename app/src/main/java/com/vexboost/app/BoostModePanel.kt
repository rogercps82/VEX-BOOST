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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ModeOrange = Color(0xFFFF781F)
private val ModeSteel = Color(0xFFD0D7DC)
private val ModePanel = Color(0xFF20282E)
private val ModeBlack = Color(0xFF080B0D)
private val ModeTitanium = Color(0xFF66737B)
private val ModeCarbon = Color(0xFF11171B)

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
fun BoostModePanel(isApplied: Boolean, operationStatus: String, onApply: (String, String) -> Unit, onRestore: () -> Unit) {
    var selectedModeName by rememberSaveable { mutableStateOf(BoostMode.HYBRID.name) }
    var selectedLevelName by rememberSaveable { mutableStateOf(BoostLevel.BALANCED.name) }
    val selectedMode = BoostMode.valueOf(selectedModeName)
    val selectedLevel = BoostLevel.valueOf(selectedLevelName)

    SectionCard(title = "CENTRAL DE MODOS — HYBRID PERFORMANCE") {
        Text("SELECIONE O PROTOCOLO DE OPERAÇÃO", color = ModeSteel, fontSize = 10.sp)
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            BoostMode.values().forEach { mode ->
                val chosen = selectedMode == mode
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .border(1.dp, if (chosen) ModeOrange else Color(0xFF66737B), RoundedCornerShape(10.dp))
                        .background(if (chosen) Color(0xFF354149) else ModePanel, RoundedCornerShape(10.dp))
                        .clickable {
                            selectedModeName = mode.name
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
                    }, colors = RadioButtonDefaults.colors(selectedColor = ModeOrange))
                }
            }
        }
        Divider(color = Color(0xFF394148))
        Text("NÍVEL DE POTÊNCIA DO PROTOCOLO", color = ModeSteel, fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            BoostLevel.values().forEach { level ->
                val chosen = selectedLevel == level
                Column(
                    modifier = Modifier.weight(1f)
                        .border(1.dp, if (chosen) ModeOrange else Color(0xFF3A4248), RoundedCornerShape(8.dp))
                        .background(if (chosen) Color(0xFF292018) else ModePanel, RoundedCornerShape(8.dp))
                        .clickable {
                            selectedLevelName = level.name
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
        TransformerMechanism(isApplied, "${selectedMode.title} / ${selectedLevel.title}")
        AnimatedContent(targetState = isApplied, label = "profileStatus") { enabled ->
            Text(
                if (enabled) "AJUSTE DO ANDROID APLICADO E CONFIRMADO PELO SHIZUKU." else "O mecanismo anima; o ajuste do Android só é aplicado ao pressionar o botão.",
                color = if (enabled) ModeOrange else ModeSteel,
                fontSize = 10.sp
            )
        }
        Text(operationStatus, color = if (isApplied) ModeOrange else Color(0xFFFFC266), fontSize = 10.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onApply(selectedMode.name, selectedLevel.name) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = ModeOrange, contentColor = ModeBlack)
            ) { Text("INICIAR PROTOCOLO", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = onRestore, modifier = Modifier.weight(1f)) {
                Text("RESTAURAR", fontSize = 10.sp)
            }
        }
        Text(
            "ESTE AJUSTE REAL controla somente as três escalas de animação do Android. Não altera frequência da CPU, RAM, temperatura nem encerra processos. O valor original é guardado para restauração.",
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
