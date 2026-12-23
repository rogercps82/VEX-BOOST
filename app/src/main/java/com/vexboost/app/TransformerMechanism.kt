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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MechOrange = Color(0xFFFF781F)
private val MechSteel = Color(0xFF9DA8B0)
private val MechDark = Color(0xFF101417)

/** Animated mechanical transformation motif: articulated side plates, pistons and rotating drive cores. */
@Composable
fun TransformerMechanism(active: Boolean, modeLabel: String) {
    val motion = rememberInfiniteTransition(label = "transformerMechanism")
    val gearAngle = motion.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "driveGear"
    )
    val pistonTravel = motion.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Reverse),
        label = "pistonTravel"
    )
    val panelAngle = motion.animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "armorPanels"
    )
    val travel = if (active) pistonTravel.value else pistonTravel.value * 0.35f
    Column(
        Modifier.fillMaxWidth()
            .background(Color(0xFF0B0E10), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFF424B51), RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TRANSFORMATION CORE", color = MechOrange, fontSize = 10.sp)
            Text(if (active) "SYSTEM ONLINE" else "STANDBY", color = if (active) MechOrange else MechSteel, fontSize = 9.sp)
        }
        Row(
            Modifier.fillMaxWidth().height(86.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left articulated armor wing
            Box(
                Modifier.weight(1f).height(58.dp)
                    .rotate(if (active) panelAngle.value else 0f)
                    .shadow(5.dp, RoundedCornerShape(topStart = 18.dp, bottomStart = 5.dp))
                    .background(Color(0xFF293238), RoundedCornerShape(topStart = 18.dp, bottomStart = 5.dp))
                    .border(1.dp, MechSteel.copy(alpha = .65f), RoundedCornerShape(topStart = 18.dp, bottomStart = 5.dp))
            ) {
                Box(Modifier.align(Alignment.Center).fillMaxWidth(.72f).height(5.dp).background(MechOrange, RoundedCornerShape(3.dp)))
            }
            // Drive core and rotating turbine
            Box(
                Modifier.padding(horizontal = 8.dp).size(76.dp)
                    .background(Color(0xFF20282D), RoundedCornerShape(18.dp))
                    .border(2.dp, MechOrange, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(56.dp).rotate(gearAngle.value)
                        .border(5.dp, MechSteel, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(28.dp).background(MechDark, RoundedCornerShape(50)).border(2.dp, MechOrange, RoundedCornerShape(50)))
                    Box(Modifier.width(5.dp).height(48.dp).background(MechOrange, RoundedCornerShape(3.dp)))
                    Box(Modifier.width(48.dp).height(5.dp).background(MechOrange, RoundedCornerShape(3.dp)))
                }
            }
            // Right articulated armor wing
            Box(
                Modifier.weight(1f).height(58.dp)
                    .rotate(if (active) -panelAngle.value else 0f)
                    .shadow(5.dp, RoundedCornerShape(topEnd = 18.dp, bottomEnd = 5.dp))
                    .background(Color(0xFF293238), RoundedCornerShape(topEnd = 18.dp, bottomEnd = 5.dp))
                    .border(1.dp, MechSteel.copy(alpha = .65f), RoundedCornerShape(topEnd = 18.dp, bottomEnd = 5.dp))
            ) {
                Box(Modifier.align(Alignment.Center).fillMaxWidth(.72f).height(5.dp).background(MechOrange, RoundedCornerShape(3.dp)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { index ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.fillMaxWidth().height(5.dp).background(Color(0xFF303A40), RoundedCornerShape(3.dp))) {
                        Box(Modifier.fillMaxWidth(if (index == 1) travel else 1f - travel).fillMaxHeight().background(MechOrange, RoundedCornerShape(3.dp)))
                    }
                    Text(listOf("PISTÃO A", "NÚCLEO", "PISTÃO B")[index], color = MechSteel, fontSize = 8.sp)
                }
            }
        }
        Text(modeLabel, color = Color.White, fontSize = 10.sp)
    }
}
