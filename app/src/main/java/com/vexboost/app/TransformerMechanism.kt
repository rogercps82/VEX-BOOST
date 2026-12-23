package com.vexboost.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ArmorGraphite = Color(0xFF252D33)
private val ArmorSteel = Color(0xFFB7C1C8)
private val ArmorHighlight = Color(0xFFE0E5E8)
private val ArmorShadow = Color(0xFF080B0D)
private val EnergyAmber = Color(0xFFFF781F)
private val EnergyBlue = Color(0xFF4BA6C8)

/**
 * Animated humanoid mech silhouette. Articulated shoulder plates, head crest,
 * chest armor, forearms and a pulsing reactor make the transformation identity
 * visible even on compact 360dp screens.
 */
@Composable
fun TransformerMechanism(active: Boolean, modeLabel: String) {
    val motion = rememberInfiniteTransition(label = "mechTransformation")
    val cycle = motion.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "transformationCycle"
    )
    val reactor = motion.animateFloat(
        initialValue = .35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "reactorPulse"
    )
    val servo = if (active) cycle.value else cycle.value * .18f

    Column(
        Modifier.fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF303A41), Color(0xFF11171B), Color(0xFF070A0C))),
                CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp)
            )
            .border(1.dp, ArmorSteel.copy(alpha = .65f), CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("VEX // MECH CORE", color = ArmorHighlight, fontSize = 10.sp)
            Text(if (active) "MODO ATIVO" else "EM ESPERA", color = if (active) EnergyAmber else ArmorSteel, fontSize = 9.sp)
        }

        // Robot upper body: head, shoulder armor, chest and articulated arms.
        Box(Modifier.fillMaxWidth().height(154.dp), contentAlignment = Alignment.Center) {
            // Rear silhouette and shoulder joints
            Row(
                Modifier.fillMaxWidth(.94f).align(Alignment.Center).padding(top = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                MechShoulder(Modifier.rotate(if (active) -10f + servo * 15f else -4f))
                MechShoulder(Modifier.rotate(if (active) 10f - servo * 15f else 4f))
            }
            Row(
                Modifier.fillMaxWidth(.88f).align(Alignment.Center).padding(top = 55.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                MechArm(Modifier.graphicsLayer { rotationZ = if (active) -7f + servo * 13f else 0f })
                MechArm(Modifier.graphicsLayer { rotationZ = if (active) 7f - servo * 13f else 0f })
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                // Helmet / angular faceplate
                Box(
                    Modifier.size(width = 56.dp, height = 43.dp)
                        .shadow(7.dp, CutCornerShape(topStart = 15.dp, topEnd = 15.dp, bottomStart = 5.dp, bottomEnd = 5.dp))
                        .background(Brush.linearGradient(listOf(ArmorHighlight, ArmorGraphite, Color(0xFF101519))), CutCornerShape(12.dp))
                        .border(1.dp, ArmorHighlight, CutCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.width(25.dp).height(4.dp).background(ArmorShadow, RoundedCornerShape(2.dp)))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(width = 9.dp, height = 4.dp).background(EnergyBlue.copy(alpha = reactor.value), RoundedCornerShape(2.dp)))
                            Box(Modifier.size(width = 9.dp, height = 4.dp).background(EnergyBlue.copy(alpha = reactor.value), RoundedCornerShape(2.dp)))
                        }
                        Box(Modifier.width(15.dp).height(3.dp).background(ArmorShadow, RoundedCornerShape(2.dp)))
                    }
                }
                // Neck coupling
                Box(Modifier.width(22.dp).height(8.dp).background(ArmorSteel, RoundedCornerShape(2.dp)))
                // Chest plate with illuminated reactor
                Box(
                    Modifier.size(width = 112.dp, height = 64.dp)
                        .shadow(8.dp, CutCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF68747C), ArmorGraphite, Color(0xFF11171B))), CutCornerShape(12.dp))
                        .border(1.dp, ArmorHighlight.copy(alpha = .8f), CutCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).height(37.dp).background(ArmorShadow, CutCornerShape(5.dp)).border(1.dp, ArmorSteel.copy(alpha = .6f), CutCornerShape(5.dp)))
                        Box(
                            Modifier.padding(horizontal = 6.dp).size(34.dp)
                                .background(Color(0xFF101A20), RoundedCornerShape(50))
                                .border(3.dp, EnergyAmber.copy(alpha = reactor.value), RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.size(13.dp).background(EnergyAmber.copy(alpha = reactor.value), RoundedCornerShape(50)))
                        }
                        Box(Modifier.weight(1f).height(37.dp).background(ArmorShadow, CutCornerShape(5.dp)).border(1.dp, ArmorSteel.copy(alpha = .6f), CutCornerShape(5.dp)))
                    }
                }
                // Waist / lower armor
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) {
                        Box(Modifier.width(31.dp).height(15.dp).background(ArmorGraphite, CutCornerShape(4.dp)).border(1.dp, ArmorSteel.copy(alpha = .7f), CutCornerShape(4.dp)))
                    }
                }
            }
            // Side energy vents
            Row(Modifier.fillMaxWidth(.78f).align(Alignment.Center), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(2) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(3) { Box(Modifier.width(7.dp).height(3.dp).background(EnergyAmber.copy(alpha = reactor.value), RoundedCornerShape(1.dp))) }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("SERVO OMBRO", "REATOR", "PLACAS").forEachIndexed { index, label ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.fillMaxWidth().height(5.dp).background(Color(0xFF414B51), RoundedCornerShape(2.dp))) {
                        Box(
                            Modifier.fillMaxWidth(when (index) { 0 -> .35f + servo * .65f; 1 -> reactor.value; else -> .85f - servo * .35f })
                                .fillMaxHeight()
                                .background(if (index == 1) EnergyAmber else ArmorSteel, RoundedCornerShape(2.dp))
                        )
                    }
                    Text(label, color = ArmorSteel, fontSize = 8.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("PROTOCOLO DE TRANSFORMAÇÃO", color = ArmorHighlight, fontSize = 8.sp)
            Text(modeLabel, color = EnergyAmber, fontSize = 9.sp)
        }
    }
}

@Composable
private fun MechShoulder(modifier: Modifier = Modifier) {
    Box(
        modifier.width(69.dp).height(43.dp)
            .shadow(6.dp, CutCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(ArmorHighlight, ArmorGraphite, Color(0xFF11171B))), CutCornerShape(12.dp))
            .border(1.dp, ArmorSteel, CutCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.fillMaxWidth(.72f).height(5.dp).background(EnergyAmber, RoundedCornerShape(2.dp)))
    }
}

@Composable
private fun MechArm(modifier: Modifier = Modifier) {
    Column(modifier.width(29.dp).height(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(22.dp).background(ArmorShadow, RoundedCornerShape(50)).border(2.dp, ArmorSteel, RoundedCornerShape(50)))
        Box(
            Modifier.width(25.dp).weight(1f)
                .background(Brush.horizontalGradient(listOf(Color(0xFF11171B), ArmorSteel, ArmorGraphite)), CutCornerShape(6.dp))
                .border(1.dp, ArmorSteel, CutCornerShape(6.dp))
        )
        Box(Modifier.width(29.dp).height(19.dp).background(ArmorGraphite, CutCornerShape(5.dp)).border(1.dp, ArmorHighlight, CutCornerShape(5.dp)))
    }
}
