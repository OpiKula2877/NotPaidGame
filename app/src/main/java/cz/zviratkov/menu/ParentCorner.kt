package cz.zviratkov.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.zviratkov.R
import cz.zviratkov.core.Activity
import cz.zviratkov.core.Game
import cz.zviratkov.core.Screen
import cz.zviratkov.core.Sound
import cz.zviratkov.core.TabletAudio
import kotlin.math.roundToInt

private val INK = Color(0xFF4A3560)

@Composable
private fun Words(text: String, size: Int = 18, bold: Boolean = false, color: Color = INK, modifier: Modifier = Modifier) =
    BasicText(text, modifier, TextStyle(color = color, fontSize = size.sp, lineHeight = (size * 1.35f).sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal))

@Composable
private fun Choice(text: String, on: Boolean = false, color: Color = Color(0xFF7A5BD0), onClick: () -> Unit) = Box(
    Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) color else Color(0xFFEDE7F8)).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
    Alignment.Center,
) { Words(text, 18, true, if (on) Color.White else INK) }

@Composable
private fun Setting(title: String, content: @Composable () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) {
    Words(title, 18, modifier = Modifier.weight(1f))
    content()
}

/** Settings for adults, opened by holding the lock on the map for three seconds. */
@Composable
fun ParentCorner(g: Game, audio: TabletAudio, close: () -> Unit) {
    val p = g.progress
    var volume by remember { mutableStateOf(p.volume) }
    var music by remember { mutableStateOf(p.music) }
    var minutes by remember { mutableStateOf(p.playMinutes) }
    var asking by remember { mutableStateOf(false) }
    var licence by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(Modifier.fillMaxSize().background(Color(0xCC2B1B55)).clickable(enabled = false) {}, Alignment.Center) {
        Column(
            Modifier.padding(20.dp).widthIn(max = 760.dp).clip(RoundedCornerShape(28.dp)).background(Color.White)
                .verticalScroll(rememberScrollState()).padding(28.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Words("Pro rodiče", 28, true)
                Choice("Zavřít", true) { close() }
            }
            if (licence) {
                val text = remember { context.resources.openRawResource(R.raw.license_fluent).bufferedReader().readText() }
                Choice("Zpět") { licence = false }
                Words("Obrázky: Fluent Emoji, Microsoft. Část obrázků je upravená, další jsou vlastní.", 16, true, modifier = Modifier.padding(top = 12.dp))
                Words(text, 14, modifier = Modifier.padding(vertical = 10.dp))
                Words("Knihovny Kotlin a AndroidX (Jetpack Compose): Apache License 2.0, apache.org/licenses/LICENSE-2.0. Zvuky a hudba jsou vlastní; písnička Skákal pes je lidová.", 14)
                return@Column
            }
            Setting("Hlasitost") {
                fun set(v: Float) { volume = v.coerceIn(0f, 1f); p.volume = volume; audio.volume = volume; audio.play(Sound.GOOD) }
                Choice("−") { set(volume - 0.1f) }
                Words("${(volume * 100).roundToInt()} %", 20, true)
                Choice("+") { set(volume + 0.1f) }
            }
            Setting("Hudba") {
                Choice("Hraje", music) { music = true; p.music = true; audio.musicOn = true }
                Choice("Ticho", !music) { music = false; p.music = false; audio.musicOn = false }
            }
            Setting("Zvířátko usne po (min)") {
                for (m in listOf(0, 15, 30, 45)) Choice(if (m == 0) "Nikdy" else "$m", minutes == m) { minutes = m; p.playMinutes = m }
            }
            Words("Rozehraná hra se vždy nejdřív dohraje. Spící zvířátko probudíte podržením zámku.", 14, color = Color(0xFF7B6B94))
            Setting("Postup: ${p.stars} hvězdiček, ${Activity.entries.count { p.hasSticker(it) }} z ${Activity.entries.size} samolepek") {
                if (!asking) Choice("Smazat postup") { asking = true } else {
                    Choice("Opravdu smazat", true, Color(0xFFD9364F)) { p.reset(); asking = false; close(); g.go(Screen.Heroes) }
                    Choice("Nechat") { asking = false }
                }
            }
            Words("Aby dítě neodešlo ze hry", 18, true, modifier = Modifier.padding(top = 14.dp))
            Words("V Nastavení tabletu vyhledejte „Připnutí aplikace“ (nebo „Připnutí okna“) a zapněte ho. Potom otevřete přehled spuštěných aplikací, klepněte na ikonu Zvířátkova a zvolte Připnout.", 16)
            Words("Hra nemá přístup k internetu, neobsahuje reklamy ani platby a nic nikam neposílá.", 16, modifier = Modifier.padding(vertical = 14.dp))
            Choice("Licence") { licence = true }
        }
    }
}
