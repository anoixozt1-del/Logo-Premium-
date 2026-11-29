package tm.logomaker

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import java.util.concurrent.ConcurrentHashMap

// ---------- Tema ----------
private val Violet = Color(0xFF8338EC)
private val Pink = Color(0xFFFF4D8D)
private val Scheme = darkColorScheme(
    primary = Color(0xFFB69DFF), secondary = Pink,
    background = Color(0xFF0F0B1E), surface = Color(0xFF1A1530),
    onPrimary = Color(0xFF1A0B4D), onBackground = Color.White, onSurface = Color.White,
    surfaceVariant = Color(0xFF2A2250)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val dark = true
            val p0 = DarkP
            val cs = darkColorScheme(
                primary = Color(0xFFB69DFF), onPrimary = Color(0xFF21143D),
                secondary = Color(0xFFFF6BAE), background = Color(0xFF090711),
                surface = Color(0xFF100D1B), onSurface = Color(0xFFF4F0FF),
                primaryContainer = Color(0xFF302448), onPrimaryContainer = Color(0xFFF4F0FF),
                secondaryContainer = Color(0xFF302448), onSecondaryContainer = Color(0xFFD7C8FF),
                surfaceContainer = Color(0xFF100D1B), surfaceContainerLow = Color(0xFF171326),
                surfaceVariant = Color(0xFF29213B), onSurfaceVariant = Color(0xFFAAA2C5)
            )
            val p = Pal(cs.surface, cs.surfaceContainerLow, cs.secondaryContainer, cs.primary, cs.onPrimary, cs.onSurface, cs.onSurfaceVariant)
            CompositionLocalProvider(LocalPal provides p) { MaterialTheme(colorScheme = cs) { App() } }
        }
    }
}

class Proj(val id: String, val layers: List<Layer>, val bg: Color, val time: Long, val bgs: Int = -1, val canvasW: Int = 1080, val canvasH: Int = 1080)

object Store {
    private fun dir(c: Context) = File(c.filesDir, "projects").apply { mkdirs() }

    fun save(c: Context, id: String, layers: List<Layer>, bg: Color, bgs: Int = -1, canvasW: Int = 1080, canvasH: Int = 1080) {
        val arr = JSONArray()
        layers.forEach { l ->
            arr.put(
                JSONObject().put("id", l.id).put("k", l.kind.name).put("c", l.color.toArgb()).put("t", l.text)
                    .put("x", l.cx.toDouble()).put("y", l.cy.toDouble()).put("s", l.size.toDouble())
                    .put("r", l.rot.toDouble()).put("i", l.icon).put("f", l.font)
                    .put("c2", l.color2?.toArgb() ?: JSONObject.NULL).put("sc", l.strokeColor?.toArgb() ?: JSONObject.NULL).put("sw", l.strokeWidth.toDouble()).put("sh", l.shadow).put("o", l.opacity.toDouble()).put("h", l.hidden).put("lk", l.locked).put("ap", l.assetPath).put("aa", l.assetAspect.toDouble()).put("ts", l.textSpacing.toDouble()).put("tw", l.textWeight).put("it", l.italic).put("uc", l.allCaps).put("ml", l.multiline).put("ul", l.underline).put("vt", l.vertical).put("tb", l.textBg?.toArgb() ?: JSONObject.NULL).put("tbx", l.textBgX.toDouble()).put("tby", l.textBgY.toDouble()).put("ta", l.textAlign).put("dep", l.depth.toDouble()).put("sx", l.scaleX.toDouble()).put("sy", l.scaleY.toDouble()).put("cv", l.curve.toDouble()).put("ga", l.gradientAngle.toDouble()).put("dc", l.depthColor.toArgb()).put("da", l.depthAngle.toDouble()).put("os", l.outlineStyle)
            )
        }
        val target = File(dir(c), "$id.json")
        val temp = File(dir(c), "$id.json.tmp")
        temp.writeText(JSONObject().put("bg", bg.toArgb()).put("bs", bgs).put("cw", canvasW).put("ch", canvasH).put("layers", arr).toString())
        if (!temp.renameTo(target)) {
            target.writeText(temp.readText())
            temp.delete()
        }
    }

    fun load(c: Context, id: String): Proj? = try {
        val f = File(dir(c), "$id.json")
        val j = JSONObject(f.readText())
        val a = j.getJSONArray("layers")
        Proj(id, List(a.length()) { n ->
            val o = a.getJSONObject(n)
            Layer(
                o.getInt("id"), Kind.valueOf(o.getString("k")), Color(o.getInt("c")), o.getString("t"),
                o.getDouble("x").toFloat(), o.getDouble("y").toFloat(), o.getDouble("s").toFloat(),
                o.getDouble("r").toFloat(), o.getInt("i"), o.getInt("f"),
                if (o.isNull("c2")) null else Color(o.getInt("c2")), o.getBoolean("sh"), o.getDouble("o").toFloat(),
                o.optBoolean("h"), o.optBoolean("lk"),
                if (o.isNull("sc")) null else Color(o.optInt("sc")), o.optDouble("sw", 0.0).toFloat(), o.optString("ap", ""), o.optDouble("aa", 1.0).toFloat(), o.optDouble("ts", 0.0).toFloat(), o.optInt("tw", 900), o.optBoolean("it"), o.optBoolean("uc"), o.optBoolean("ml"), o.optBoolean("ul"), o.optBoolean("vt"), if (o.isNull("tb")) null else Color(o.optInt("tb")), o.optDouble("tbx", 1.16).toFloat(), o.optDouble("tby", 1.16).toFloat(), o.optInt("ta", 1), o.optDouble("dep", 0.0).toFloat(), o.optDouble("sx", 1.0).toFloat(), o.optDouble("sy", 1.0).toFloat(), o.optDouble("cv", 0.0).toFloat(), o.optDouble("ga", 45.0).toFloat(), Color(o.optInt("dc", 0xFF34205F.toInt())), o.optDouble("da", 45.0).toFloat(), o.optInt("os", 0)
            )
        }, Color(j.getInt("bg")), f.lastModified(), j.optInt("bs", -1), j.optInt("cw", 1080), j.optInt("ch", 1080))
    } catch (e: Exception) { null }

    fun list(c: Context): List<Proj> =
        dir(c).listFiles()?.filter { it.extension == "json" }?.sortedByDescending { it.lastModified() }
            ?.mapNotNull { load(c, it.nameWithoutExtension) } ?: emptyList()

    fun delete(c: Context, id: String) { File(dir(c), "$id.json").delete() }
}

class Pal(val bg: Color, val surf: Color, val cont: Color, val pri: Color, val onPri: Color, val text: Color, val sub: Color)
val LightP = Pal(Color(0xFFF5F1FF), Color.White, Color(0xFFE9E1FF), Color(0xFF6C4CF1), Color.White, Color(0xFF1B1530), Color(0xFF7A7390))
val DarkP = Pal(Color(0xFF14111F), Color(0xFF211C33), Color(0xFF302848), Color(0xFFC9B8FF), Color(0xFF2A1A66), Color(0xFFF1EDFF), Color(0xFFA9A1C4))
val LocalPal = staticCompositionLocalOf { LightP }
private val Grad = Brush.linearGradient(listOf(Violet, Pink))
private val TabNames = listOf("Şablon", "Tekst", "Nyşan", "Reňk", "Effekt", "Gatlak")
private val TabIcons = listOf(0, 1, 2, 4, 5, 9)

private fun lname(l: Layer) = when (l.kind) {
    Kind.TEXT -> l.text.take(6)
    Kind.ICON -> IconNames[l.icon % IconNames.size]
    Kind.CIRCLE -> "Tegelek"
    Kind.SQUARE -> "Inedördül"
    Kind.ROUND -> "Ýumşak"
    Kind.TRI -> "Üçburç"
    Kind.ART -> Arts[l.icon % Arts.size].name
    Kind.IMAGE -> "Surat"
}

private fun Modifier.soft(r: Dp, e: Dp = 12.dp) = this
    .shadow(e, RoundedCornerShape(r), ambientColor = Violet.copy(alpha = .2f), spotColor = Violet.copy(alpha = .3f))
    .clip(RoundedCornerShape(r))

@Composable
fun App() {
    val p = LocalPal.current
    var page by rememberSaveable { mutableIntStateOf(0) }
    var tpl by rememberSaveable { mutableIntStateOf(-1) }
    var pid by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(page != 0) { page = 0 }
    Surface(Modifier.fillMaxSize(), color = p.bg, contentColor = p.text) {
        when (page) {
            0 -> Home({ tpl = it; pid = null; page = 1 }, { page = 2 })
            1 -> Maker(tpl, pid) { page = 0 }
            else -> Library({ pid = it; tpl = -1; page = 1 }, { pid = null; tpl = -1; page = 1 }, { page = 0 })
        }
    }
}

private fun DrawScope.pathIcon(i: Int, c: Color, px: Float, o: Offset = Offset.Zero) {
    val pt = Path().apply { addPath(IconPaths[i]) }
    val m = Matrix()
    m.translate(o.x, o.y)
    m.scale(px / 100f, px / 100f)
    pt.transform(m)
    drawPath(pt, c)
}

@Composable
private fun TabIcon(i: Int, c: Color) = Canvas(Modifier.size(24.dp)) {
    val u = size.width
    when (i) {
        0 -> for (x in 0..1) for (y in 0..1)
            drawRoundRect(c, Offset(u * (.08f + x * .48f), u * (.08f + y * .48f)), Size(u * .36f, u * .36f), CornerRadius(u * .1f))
        1 -> {
            drawRoundRect(c, Offset(u * .1f, u * .1f), Size(u * .8f, u * .2f), CornerRadius(u * .08f))
            drawRoundRect(c, Offset(u * .4f, u * .1f), Size(u * .2f, u * .8f), CornerRadius(u * .08f))
        }
        2 -> {
            drawCircle(c, u * .26f, Offset(u * .35f, u * .38f))
            drawRoundRect(c, Offset(u * .45f, u * .48f), Size(u * .42f, u * .42f), CornerRadius(u * .1f), style = Stroke(u * .1f))
        }
        3 -> pathIcon(0, c, u)
        4 -> { drawCircle(c, u * .4f, style = Stroke(u * .1f)); drawCircle(c, u * .15f) }
        5 -> pathIcon(2, c, u)
        7 -> {
            drawRoundRect(c, Offset(u * .08f, u * .28f), Size(u * .84f, u * .62f), CornerRadius(u * .12f))
            drawRoundRect(c, Offset(u * .08f, u * .12f), Size(u * .4f, u * .24f), CornerRadius(u * .06f))
        }
        9 -> {
            drawRoundRect(c, Offset(u * .22f, u * .08f), Size(u * .56f, u * .36f), CornerRadius(u * .08f))
            drawRoundRect(c, Offset(u * .08f, u * .5f), Size(u * .84f, u * .4f), CornerRadius(u * .08f))
        }
        else -> pathIcon(8, c, u)
    }
}

@Composable
private fun FloatNav(content: @Composable RowScope.() -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier.navigationBarsPadding().padding(horizontal = 10.dp, vertical = 10.dp).fillMaxWidth()
            .soft(32.dp, 16.dp).background(p.surf).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, content = content
    )
}

@Composable
private fun NavPill(icon: Int, label: String, on: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier.clip(CircleShape).background(if (on) p.cont else Color.Transparent).clickable(onClick = onClick)
            .padding(horizontal = if (on) 12.dp else 10.dp, vertical = 12.dp).animateContentSize(),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TabIcon(icon, if (on) p.pri else p.sub)
        if (on) Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.pri, maxLines = 1)
    }
}

@Composable
private fun MiniChip(t: String, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.soft(20.dp, 4.dp).background(p.surf).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(t, fontSize = 12.sp, color = p.pri, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TplCard(t: Template, tm: TextMeasurer, size: Dp, onClick: () -> Unit) {
    val p = LocalPal.current
    Column(Modifier.width(size).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(size).soft(22.dp, 8.dp)) { render(t.layers, t.bg, tm, t.bgs) }
        Spacer(Modifier.height(8.dp))
        Text(t.name, fontSize = 12.sp, color = p.sub, maxLines = 1)
    }
}

@Composable
private fun Tile(label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val p = LocalPal.current
    Column(
        Modifier.clip(RoundedCornerShape(20.dp)).background(p.cont).clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp).width(60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { content() }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 10.sp, maxLines = 1, color = p.sub)
    }
}

@Composable
private fun Feature(idx: Int, title: String, desc: String, m: Modifier) {
    val p = LocalPal.current
    Row(m.soft(22.dp, 6.dp).background(p.surf).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(p.cont), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(18.dp)) { pathIcon(idx, p.pri, size.width) }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = p.text)
            Text(desc, fontSize = 11.sp, color = p.sub, maxLines = 1)
        }
    }
}

// ---------- Baş sahypa ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Home(onStart: (Int) -> Unit, onLibrary: () -> Unit) {
    val p = LocalPal.current
    val cs = MaterialTheme.colorScheme
    val tm = rememberTextMeasurer()
    var tab by remember { mutableIntStateOf(0) }
    val ink = Color(0xFF090711)
    val panel = Color(0xFF171326)
    val muted = Color(0xFFAAA2C5)

    Scaffold(
        containerColor = ink,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("L M A K E R", fontWeight = FontWeight.Black, fontSize = 17.sp, letterSpacing = 3.sp, color = Color.White)
                        Text("CREATIVE STUDIO", fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 2.sp, color = Color(0xFFAA91FF))
                    }
                },
                navigationIcon = {
                    Box(Modifier.padding(start = 16.dp).size(38.dp).soft(13.dp, 10.dp).background(Grad), contentAlignment = Alignment.Center) {
                        Text("L", color = Color.White, fontWeight = FontWeight.Black, fontSize = 23.sp)
                    }
                },
                actions = {
                    Surface(
                        modifier = Modifier.padding(end = 14.dp),
                        shape = CircleShape,
                        color = Color(0xFF211A35),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4A3A70))
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF54E6A5)))
                            Text("OFFLINE", fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color(0xFFD8CCFF))
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = ink)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF151122), contentColor = Color.White) {
                listOf("Baş sahypa" to 6, "Şablonlar" to 0, "Taslamalar" to 7).forEachIndexed { i, (n, ic) ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { if (i == 2) onLibrary() else tab = i },
                        icon = { TabIcon(ic, if (tab == i) Color(0xFFBCA8FF) else Color(0xFF77708D)) },
                        label = { Text(n, fontSize = 10.sp, color = if (tab == i) Color(0xFFD8CCFF) else muted) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFFBCA8FF),
                            indicatorColor = Color(0xFF302448),
                            unselectedIconColor = Color(0xFF77708D)
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onStart(-1) },
                modifier = Modifier.size(62.dp),
                containerColor = Color(0xFF9B78FF),
                contentColor = Color.White,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(12.dp)
            ) {
                Canvas(Modifier.size(27.dp)) {
                    drawLine(Color.White, Offset(size.width / 2, 1f), Offset(size.width / 2, size.height - 1f), strokeWidth = 6f, cap = StrokeCap.Round)
                    drawLine(Color.White, Offset(1f, size.height / 2), Offset(size.width - 1f, size.height / 2), strokeWidth = 6f, cap = StrokeCap.Round)
                }
            }
        }
    ) { pad ->
        if (tab == 0) Column(
            Modifier.padding(pad).fillMaxSize().background(Brush.verticalGradient(listOf(ink, Color(0xFF100B20), ink)))
                .verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Hero / welcome panel
            Box(
                Modifier.fillMaxWidth().height(238.dp).soft(30.dp, 22.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF38236F), Color(0xFF21153F), Color(0xFF151024))))
                    .border(1.dp, Color(0xFF7254B9).copy(alpha = .55f), RoundedCornerShape(30.dp))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    drawCircle(Color(0xFFB58BFF).copy(alpha = .18f), w * .34f, Offset(w * .86f, h * .30f))
                    drawCircle(Color(0xFFFF5DA8).copy(alpha = .16f), w * .22f, Offset(w * .92f, h * .72f))
                    drawRoundRect(Brush.linearGradient(listOf(Color(0xFFB89AFF), Color(0xFF7144D8))), Offset(w * .69f, h * .23f), Size(w * .20f, w * .20f), CornerRadius(w * .055f))
                    drawRoundRect(Color(0xFF4B2D88).copy(alpha = .9f), Offset(w * .77f, h * .42f), Size(w * .17f, w * .17f), CornerRadius(w * .04f))
                    drawCircle(Color(0xFFFF7DB8), w * .055f, Offset(w * .72f, h * .70f))
                    drawCircle(Color(0xFFFFD27A), w * .035f, Offset(w * .93f, h * .18f))
                    drawCircle(Color.White.copy(alpha = .65f), w * .012f, Offset(w * .61f, h * .16f))
                }
                Column(Modifier.fillMaxWidth(.76f).align(Alignment.CenterStart).padding(start = 22.dp, top = 22.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(color = Color(0xFF60429A).copy(alpha = .55f), shape = CircleShape) {
                        Text("✦  YOUR CREATIVE SPACE", Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = Color(0xFFE2D5FF), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    }
                    Text("Pikiriňi\nbrende öwür.", color = Color.White, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black)
                    Text("Professional logolary öz eliň bilen döred.", color = Color(0xFFD1C5E8), fontSize = 12.sp, lineHeight = 17.sp)
                    Button(
                        onClick = { onStart(-1) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB18BFF), contentColor = Color(0xFF170D2C)),
                        contentPadding = PaddingValues(horizontal = 17.dp, vertical = 10.dp)
                    ) { Text("Döretmäge başla  →", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
                }
            }


        } else {
            LazyVerticalGrid(
                GridCells.Fixed(2), Modifier.padding(pad).fillMaxSize().background(ink),
                contentPadding = PaddingValues(18.dp, 18.dp, 18.dp, 100.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(Templates.size) { i ->
                    Column(Modifier.fillMaxWidth().soft(20.dp, 8.dp).background(panel).border(1.dp, Color(0xFF34294C), RoundedCornerShape(20.dp)).clickable { onStart(i) }.padding(9.dp)) {
                        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))) { render(Templates[i].layers, Templates[i].bg, tm, Templates[i].bgs) }
                        Text(Templates[i].name, Modifier.padding(top = 8.dp), color = Color(0xFFECE6FA), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ---------- Premium 3D nyşanlar we fonlar (hemmesi kodda) ----------
class S(val d: String, val a: Long, val b: Long)
class Art(val name: String, val theme: Int, val parts: List<S>)
class Bg(val name: String, val cols: List<Long>, val deco: Int)

private fun circ(x: Int, y: Int, r: Int) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0Z"
private fun ring(x: Int, y: Int, r: Int, q: Int) = circ(x, y, r) + "M${x - q} ${y}a$q $q 0 1 1 ${2 * q} 0a$q $q 0 1 1 ${-2 * q} 0Z"
private fun rect(x: Int, y: Int, w: Int, h: Int, r: Int = 0) =
    "M${x + r} ${y}H${x + w - r}Q${x + w} $y ${x + w} ${y + r}V${y + h - r}Q${x + w} ${y + h} ${x + w - r} ${y + h}H${x + r}Q$x ${y + h} $x ${y + h - r}V${y + r}Q$x $y ${x + r} ${y}Z"
private fun s(d: String, a: Long, b: Long = a) = S(d, a, b)

private const val GEAR = "M44 8H56L58 18L66 22L75 16L84 25L78 34L82 42L92 44V56L82 58L78 66L84 75L75 84L66 78L58 82L56 92H44L42 82L34 78L25 84L16 75L22 66L18 58L8 56V44L18 42L22 34L16 25L25 16L34 22L42 18Z"

val ThemeNames = listOf("Haker", "Programmist", "Geýmer", "Dogtar", "Mugallym", "Şahyr", "Talyp", "Çopan", "Taksi", "Uçujy", "Tikinçi", "Telefon")

private val Arts1: List<Art> = listOf(
    // 0 Haker
    Art("Terminal", 0, listOf(s(rect(8, 16, 84, 68, 10), 0xFF4B5563, 0xFF111827), s(rect(14, 28, 72, 50, 5), 0xFF0B1220, 0xFF020617),
        s("M22 38L40 52L22 66L27 70L49 52L27 34Z", 0xFF86EFAC, 0xFF16A34A), s(rect(52, 62, 24, 6, 3), 0xFF86EFAC, 0xFF16A34A))),
    Art("Kilit", 0, listOf(s("M30 46V32C30 20 38 12 50 12C62 12 70 20 70 32V46H60V32C60 26 56 22 50 22C44 22 40 26 40 32V46Z", 0xFFE2E8F0, 0xFF64748B),
        s(rect(20, 42, 60, 46, 10), 0xFF4ADE80, 0xFF15803D), s(circ(50, 60, 6), 0xFF052E16), s(rect(47, 62, 6, 14, 3), 0xFF052E16))),
    Art("Kelle", 0, listOf(s("M50 10C30 10 18 24 18 42C18 54 24 62 32 66V82C32 86 35 88 38 88H62C65 88 68 86 68 82V66C76 62 82 54 82 42C82 24 70 10 50 10Z", 0xFFF8FAFC, 0xFF94A3B8),
        s(circ(37, 46, 9), 0xFF0F172A), s(circ(63, 46, 9), 0xFF0F172A), s("M50 56L44 66H56Z", 0xFF1E293B), s(rect(44, 74, 4, 14, 2), 0xFF1E293B), s(rect(52, 74, 4, 14, 2), 0xFF1E293B))),
    // 1 Programmist
    Art("Kod", 1, listOf(s(rect(8, 14, 84, 72, 16), 0xFF93C5FD, 0xFF1D4ED8), s("M40 36L22 50L40 64L45 59L32 50L45 41Z", 0xFFFFFFFF, 0xFFDBEAFE),
        s("M60 36L78 50L60 64L55 59L68 50L55 41Z", 0xFFFFFFFF, 0xFFDBEAFE), s("M55 28L61 30L47 72L41 70Z", 0xFFFFFFFF, 0xFFDBEAFE))),
    Art("Noutbuk", 1, listOf(s(rect(16, 20, 68, 46, 6), 0xFFCBD5E1, 0xFF475569), s(rect(21, 25, 58, 36, 3), 0xFF38BDF8, 0xFF1E3A8A),
        s("M6 70H94L88 80H12Z", 0xFFF1F5F9, 0xFF94A3B8), s(rect(27, 33, 22, 4, 2), 0xFFBAE6FD), s(rect(27, 42, 32, 4, 2), 0xFFBAE6FD), s(rect(27, 51, 16, 4, 2), 0xFFBAE6FD))),
    Art("Dişli", 1, listOf(s(GEAR, 0xFFE2E8F0, 0xFF64748B), s(circ(50, 50, 14), 0xFF334155, 0xFF0F172A))),
    // 2 Geýmer
    Art("Gamepad", 2, listOf(s("M22 30H78C90 30 96 42 94 58C92 72 86 80 78 80C70 80 66 74 62 68H38C34 74 30 80 22 80C14 80 8 72 6 58C4 42 10 30 22 30Z", 0xFFC4B5FD, 0xFF5B21B6),
        s(rect(22, 44, 24, 8, 2), 0xFFF5F3FF, 0xFFC4B5FD), s(rect(30, 36, 8, 24, 2), 0xFFF5F3FF, 0xFFC4B5FD),
        s(circ(70, 42, 5), 0xFFFB7185, 0xFFE11D48), s(circ(80, 52, 5), 0xFFFDE047, 0xFFEAB308), s(circ(70, 60, 5), 0xFF4ADE80, 0xFF15803D))),
    Art("Joystik", 2, listOf(s(rect(18, 66, 64, 18, 8), 0xFF94A3B8, 0xFF1E293B), s(rect(46, 34, 8, 36, 3), 0xFFE2E8F0, 0xFF64748B),
        s(circ(50, 26, 16), 0xFFF87171, 0xFFB91C1C), s(circ(30, 75, 4), 0xFFFDE047, 0xFFEAB308), s(circ(70, 75, 4), 0xFF38BDF8, 0xFF1D4ED8))),
    Art("Kubok", 2, listOf(s("M28 20H14C14 36 20 44 30 46V40C24 38 22 32 22 28H28Z", 0xFFFDE68A, 0xFFD97706), s("M72 20H86C86 36 80 44 70 46V40C76 38 78 32 78 28H72Z", 0xFFFDE68A, 0xFFD97706),
        s("M28 14H72V40C72 54 62 62 50 62C38 62 28 54 28 40Z", 0xFFFEF08A, 0xFFD97706), s(rect(44, 60, 12, 14, 2), 0xFFFBBF24, 0xFFB45309), s(rect(30, 74, 40, 12, 5), 0xFFFBBF24, 0xFFB45309))),
    // 3 Dogtar
    Art("Haç", 3, listOf(s(rect(6, 6, 88, 88, 22), 0xFFFFFFFF, 0xFFCBD5E1), s("M38 20H62V38H80V62H62V80H38V62H20V38H38Z", 0xFFFCA5A5, 0xFFDC2626))),
    Art("Kapsul", 3, listOf(s("M50 32H32C22 32 14 40 14 50C14 60 22 68 32 68H50Z", 0xFFFB7185, 0xFFBE123C), s("M50 32H68C78 32 86 40 86 50C86 60 78 68 68 68H50Z", 0xFFFFFFFF, 0xFFCBD5E1))),
    Art("Ýürek", 3, listOf(s("M50 88C14 62 6 40 24 24C36 14 48 22 50 30C52 22 64 14 76 24C94 40 86 62 50 88Z", 0xFFFDA4AF, 0xFFBE123C),
        s("M16 50H34L41 36L52 66L60 46H84V52H64L53 76L41 48L37 56H16Z", 0xFFFFFFFF, 0xFFFFE4E6))),
    // 4 Mugallym
    Art("Kitap", 4, listOf(s("M4 30V86C22 82 38 84 50 92C62 84 78 82 96 86V30L92 24V78C76 74 62 76 52 82H48C38 76 24 74 8 78V24Z", 0xFF60A5FA, 0xFF1E3A8A),
        s("M8 24C24 20 38 22 48 30V82C38 76 24 74 8 78Z", 0xFFFFFFFF, 0xFFCBD5E1), s("M92 24C76 20 62 22 52 30V82C62 76 76 74 92 78Z", 0xFFFFFFFF, 0xFFCBD5E1))),
    Art("Galam", 4, listOf(s("M20 78L26 56L66 16L84 34L44 74Z", 0xFFFEF08A, 0xFFEAB308), s("M20 78L26 56L44 74Z", 0xFFFDE2C4, 0xFFD6A06B),
        s("M20 78L22 70L28 76Z", 0xFF1F2937), s("M66 16L74 8L92 26L84 34Z", 0xFFFB7185, 0xFFE11D48))),
    Art("Alma", 4, listOf(s("M50 30C40 22 18 26 16 50C14 72 30 90 42 88C46 87 48 86 50 86C52 86 54 87 58 88C70 90 86 72 84 50C82 26 60 22 50 30Z", 0xFFFCA5A5, 0xFFB91C1C),
        s(rect(48, 16, 4, 16, 2), 0xFF92400E), s("M52 28C52 16 60 8 70 8C70 18 62 26 52 28Z", 0xFF86EFAC, 0xFF15803D))),
    // 5 Şahyr
    Art("Perje", 5, listOf(s("M84 10C60 14 34 34 26 66L30 70C36 62 44 56 50 54C44 62 40 70 38 78L42 80C50 74 70 56 78 36C82 26 84 18 84 10Z", 0xFFF5F3FF, 0xFF7C3AED),
        s("M26 66L16 90L34 76Z", 0xFFFBBF24, 0xFFB45309))),
    Art("Sahypa", 5, listOf(s(rect(22, 16, 56, 68, 6), 0xFFFEF9C3, 0xFFFCD34D), s(rect(14, 10, 72, 14, 7), 0xFFFDE68A, 0xFFD97706), s(rect(14, 76, 72, 14, 7), 0xFFFDE68A, 0xFFD97706),
        s(rect(32, 38, 36, 4, 2), 0xFF92400E), s(rect(32, 50, 36, 4, 2), 0xFF92400E), s(rect(32, 62, 24, 4, 2), 0xFF92400E))),
    Art("Aý", 5, listOf(s("M62 10C40 14 26 32 26 54C26 76 42 90 64 90C74 90 82 86 88 82C70 82 56 68 56 50C56 34 62 20 70 12C68 10 65 10 62 10Z", 0xFFFEF08A, 0xFFEAB308),
        s("M80 14L83 24L93 24L85 30L88 40L80 34L72 40L75 30L67 24L77 24Z", 0xFFFDE047, 0xFFF59E0B))),
    // 6 Talyp
    Art("Magistr", 6, listOf(s("M24 52V70C24 78 36 84 50 84C64 84 76 78 76 70V52L50 64Z", 0xFF4B5563, 0xFF111827), s("M50 20L96 40L50 60L4 40Z", 0xFF374151, 0xFF030712),
        s(rect(88, 42, 4, 28, 2), 0xFFFDE047, 0xFFD97706), s(circ(90, 74, 5), 0xFFFDE047, 0xFFD97706))),
    Art("Ryukzak", 6, listOf(s("M36 24V20C36 12 42 8 50 8C58 8 64 12 64 20V24H58V20C58 16 55 14 50 14C45 14 42 16 42 20V24Z", 0xFF9A3412, 0xFF7C2D12),
        s(rect(20, 24, 60, 64, 18), 0xFFFDBA74, 0xFFC2410C), s(rect(30, 56, 40, 26, 8), 0xFFFED7AA, 0xFFEA580C), s(rect(30, 44, 40, 4, 2), 0xFF7C2D12))),
    Art("Pikir", 6, listOf(s(circ(50, 38, 26), 0xFFFEF9C3, 0xFFFACC15), s(rect(38, 60, 24, 18, 4), 0xFFCBD5E1, 0xFF475569), s(rect(42, 78, 16, 8, 4), 0xFF94A3B8, 0xFF334155))),
    // 7 Çopan
    Art("Goýun", 7, listOf(s(rect(34, 66, 6, 20, 2), 0xFF4B5563, 0xFF111827), s(rect(58, 66, 6, 20, 2), 0xFF4B5563, 0xFF111827),
        s(circ(40, 50, 18), 0xFFFFFFFF, 0xFFD1D5DB), s(circ(60, 50, 18), 0xFFFFFFFF, 0xFFD1D5DB), s(circ(50, 38, 18), 0xFFFFFFFF, 0xFFD1D5DB), s(circ(50, 58, 18), 0xFFFFFFFF, 0xFFD1D5DB),
        s(circ(80, 50, 11), 0xFF6B7280, 0xFF111827), s(circ(83, 48, 2), 0xFFFFFFFF))),
    Art("Hasa", 7, listOf(s("M64 92V28C64 16 58 10 48 10C38 10 32 16 32 26C32 30 34 32 38 32C42 32 44 30 44 26C44 22 46 20 48 20C52 20 54 24 54 28V92Z", 0xFFFBBF24, 0xFF78350F))),
    Art("Dag", 7, listOf(s(circ(24, 22, 10), 0xFFFEF08A, 0xFFF59E0B), s("M2 84L34 28L60 70L70 56L98 84Z", 0xFFD1D5DB, 0xFF4B5563),
        s("M30 84L58 40L92 84Z", 0xFF4ADE80, 0xFF166534), s("M58 40L66 52L58 48L50 52Z", 0xFFFFFFFF, 0xFFE5E7EB))),
    // 8 Taksi
    Art("Taksi", 8, listOf(s(rect(40, 12, 20, 10, 3), 0xFF374151, 0xFF030712),
        s("M8 62V50C8 46 10 44 14 44L24 28C26 24 30 22 34 22H66C70 22 74 24 76 28L86 44C90 44 92 46 92 50V62C92 66 90 68 86 68H14C10 68 8 66 8 62Z", 0xFFFEF08A, 0xFFCA8A04),
        s("M30 28H48V42H24Z", 0xFFE0F2FE, 0xFF0284C7), s("M52 28H68L76 42H52Z", 0xFFE0F2FE, 0xFF0284C7), s(rect(8, 52, 84, 4), 0xFF1F2937),
        s(circ(28, 70, 10), 0xFF4B5563, 0xFF030712), s(circ(72, 70, 10), 0xFF4B5563, 0xFF030712), s(circ(28, 70, 4), 0xFFE5E7EB), s(circ(72, 70, 4), 0xFFE5E7EB))),
    Art("Rul", 8, listOf(s(ring(50, 50, 42, 32), 0xFF64748B, 0xFF0F172A), s(rect(46, 50, 8, 38, 4), 0xFF64748B, 0xFF0F172A), s(rect(10, 46, 80, 8, 4), 0xFF64748B, 0xFF0F172A), s(circ(50, 50, 11), 0xFFFBBF24, 0xFFB45309))),
    Art("Ýer", 8, listOf(s("M50 92C30 66 20 54 20 38C20 20 34 8 50 8C66 8 80 20 80 38C80 54 70 66 50 92Z", 0xFFFCA5A5, 0xFFB91C1C), s(circ(50, 38, 13), 0xFFFFFFFF, 0xFFE5E7EB))),
    // 9 Uçujy
    Art("Uçar", 9, listOf(s("M50 6C54 6 56 12 56 20V40L92 62V72L56 62V80L68 88V94L50 90L32 94V88L44 80V62L8 72V62L44 40V20C44 12 46 6 50 6Z", 0xFFFFFFFF, 0xFF94A3B8),
        s("M50 6C54 6 56 12 56 20V40L92 62V72L56 62V80L68 88V94L50 90Z", 0x22000000, 0x33000000), s(rect(46, 16, 8, 8, 4), 0xFF38BDF8, 0xFF0369A1))),
    Art("Ganat", 9, listOf(s("M38 50C28 40 16 34 4 34C6 48 18 62 38 64Z", 0xFFF8FAFC, 0xFF64748B), s("M62 50C72 40 84 34 96 34C94 48 82 62 62 64Z", 0xFFF8FAFC, 0xFF64748B),
        s("M50 30L56 46H72L59 56L64 72L50 62L36 72L41 56L28 46H44Z", 0xFFFEF08A, 0xFFD97706))),
    Art("Bulut", 9, listOf(s("M26 74C12 74 6 60 14 50C16 40 28 34 38 40C42 26 62 22 72 34C86 32 96 44 92 56C98 66 90 76 78 74Z", 0xFFFFFFFF, 0xFF93C5FD))),
    // 10 Tikinçi
    Art("Ýüp", 10, listOf(s(rect(30, 22, 40, 56, 4), 0xFFF9A8D4, 0xFFBE185D), s(rect(24, 12, 52, 10, 5), 0xFFF3F4F6, 0xFF9CA3AF), s(rect(24, 78, 52, 10, 5), 0xFFF3F4F6, 0xFF9CA3AF),
        s("M70 8L75 10L61 70L58 68Z", 0xFFFFFFFF, 0xFF6B7280))),
    Art("Gaýçy", 10, listOf(s("M20 12L56 54L50 60L14 22Z", 0xFFF8FAFC, 0xFF64748B), s("M80 12L44 54L50 60L86 22Z", 0xFFF8FAFC, 0xFF64748B),
        s(ring(28, 74, 14, 8), 0xFFFCA5A5, 0xFFB91C1C), s(ring(72, 74, 14, 8), 0xFFFCA5A5, 0xFFB91C1C), s(circ(50, 56, 4), 0xFF1F2937))),
    Art("Düwme", 10, listOf(s(circ(50, 50, 42), 0xFFC4B5FD, 0xFF5B21B6), s(ring(50, 50, 30, 26), 0xFFEDE9FE, 0xFF8B5CF6),
        s(circ(40, 42, 5), 0xFF2E1065), s(circ(60, 42, 5), 0xFF2E1065), s(circ(40, 58, 5), 0xFF2E1065), s(circ(60, 58, 5), 0xFF2E1065))),
    // 11 Telefon
    Art("Telefon", 11, listOf(s(rect(28, 6, 44, 88, 10), 0xFF64748B, 0xFF020617), s(rect(32, 14, 36, 72, 6), 0xFF60A5FA, 0xFF7C3AED), s(rect(44, 9, 12, 3, 2), 0xFF020617),
        s(circ(50, 74, 5), 0xFFFFFFFF, 0xFFBFDBFE))),
    Art("Hat", 11, listOf(s("M14 22C14 16 18 12 24 12H76C82 12 86 16 86 22V58C86 64 82 68 76 68H44L26 86V68H24C18 68 14 64 14 58Z", 0xFF86EFAC, 0xFF15803D),
        s(circ(34, 40, 5), 0xFFFFFFFF), s(circ(50, 40, 5), 0xFFFFFFFF), s(circ(66, 40, 5), 0xFFFFFFFF))),
    Art("Kamera", 11, listOf(s("M34 28L40 16H60L66 28Z", 0xFF94A3B8, 0xFF334155), s(rect(8, 28, 84, 58, 12), 0xFF64748B, 0xFF0F172A),
        s(circ(50, 57, 22), 0xFF7DD3FC, 0xFF1E3A8A), s(circ(50, 57, 12), 0xFF0EA5E9, 0xFF082F49), s(circ(78, 38, 4), 0xFFFDE047))),
    Art("Wi-Fi", 11, listOf(s("M10 40C32 18 68 18 90 40L82 48C64 30 36 30 18 48Z", 0xFF7DD3FC, 0xFF1D4ED8), s("M26 56C40 44 60 44 74 56L66 64C56 56 44 56 34 64Z", 0xFF7DD3FC, 0xFF1D4ED8),
        s(circ(50, 78, 8), 0xFF7DD3FC, 0xFF1D4ED8))),
    Art("Batareýa", 11, listOf(s(rect(8, 32, 76, 38, 8), 0xFFF3F4F6, 0xFF6B7280), s(rect(86, 44, 8, 14, 3), 0xFF9CA3AF, 0xFF4B5563), s(rect(13, 37, 56, 28, 5), 0xFF86EFAC, 0xFF16A34A),
        s("M44 38L32 54H42L38 66L54 46H44Z", 0xFFFFFFFF, 0xFFDCFCE7)))
)

// ---------- Goşmaça 180 nyşan (her tema 15) ----------
private class C(val a: Long, val b: Long)
private val RD = C(0xFFFCA5A5, 0xFFB91C1C); private val BL = C(0xFF93C5FD, 0xFF1D4ED8); private val GR = C(0xFF86EFAC, 0xFF15803D)
private val YL = C(0xFFFEF08A, 0xFFCA8A04); private val OR = C(0xFFFDBA74, 0xFFC2410C); private val PU = C(0xFFC4B5FD, 0xFF6D28D9)
private val PK = C(0xFFF9A8D4, 0xFFBE185D); private val GY = C(0xFFE2E8F0, 0xFF64748B); private val WH = C(0xFFFFFFFF, 0xFFCBD5E1)
private val DK = C(0xFF4B5563, 0xFF0F172A); private val CY = C(0xFF67E8F9, 0xFF0E7490); private val BR = C(0xFFD6A06B, 0xFF78350F)
private val GD = C(0xFFFDE68A, 0xFFD97706); private val BK = C(0xFF374151, 0xFF030712); private val GRD = C(0xFF22C55E, 0xFF052E16)
private val NV = C(0xFF3B82F6, 0xFF1E3A8A)
private fun pp(d: String, c: C) = S(d, c.a, c.b)
private fun rr(x: Int, y: Int, w: Int, h: Int, r: Int = 0) = rect(x, y, w, h, r)
private fun oo(x: Int, y: Int, r: Int) = circ(x, y, r)
private const val CLOUD = "M26 74C12 74 6 60 14 50C16 40 28 34 38 40C42 26 62 22 72 34C86 32 96 44 92 56C98 66 90 76 78 74Z"
private const val SHIELD = "M50 5L88 18V50C88 72 70 88 50 96C30 88 12 72 12 50V18Z"
private const val HEART = "M50 90C14 62 6 40 24 24C36 14 48 22 50 30C52 22 64 14 76 24C94 40 86 62 50 90Z"
private const val STAR = "M50 5L61 38L96 38L68 59L79 93L50 72L21 93L32 59L4 38L39 38Z"
private const val EYE = "M6 50C20 26 80 26 94 50C80 74 20 74 6 50Z"
private const val BELL = "M50 10C34 10 26 24 26 42V60L16 74H84L74 60V42C74 24 66 10 50 10Z"

private val Arts2: List<Art> = listOf(
    // ---- Haker
    Art("Klawiatura", 0, listOf(pp(rr(6, 34, 88, 40, 8), DK), pp(rr(14, 42, 10, 8, 2) + rr(28, 42, 10, 8, 2) + rr(42, 42, 10, 8, 2) + rr(56, 42, 10, 8, 2) + rr(70, 42, 10, 8, 2) + rr(24, 58, 52, 8, 3), GY))),
    Art("Açar", 0, listOf(pp(ring(30, 50, 22, 10) + rr(48, 46, 46, 9, 3) + rr(74, 54, 7, 12, 2) + rr(86, 54, 7, 10, 2), GD))),
    Art("Binar", 0, listOf(pp(rr(10, 14, 80, 72, 10), BK), pp(ring(34, 50, 15, 8) + rr(58, 32, 9, 36, 3), GR))),
    Art("Göz", 0, listOf(pp(EYE, WH), pp(oo(50, 50, 17), CY), pp(oo(50, 50, 8), BK))),
    Art("Bug", 0, listOf(pp(rr(14, 46, 24, 5, 2) + rr(62, 46, 24, 5, 2) + rr(14, 60, 24, 5, 2) + rr(62, 60, 24, 5, 2) + rr(14, 74, 24, 5, 2) + rr(62, 74, 24, 5, 2), DK), pp(oo(50, 58, 24), GR), pp(oo(50, 30, 11), GR))),
    Art("Anonim", 0, listOf(pp("M20 14H80V52C80 72 66 88 50 92C34 88 20 72 20 52Z", WH), pp("M30 40L46 46L44 52L28 48Z", BK), pp("M70 40L54 46L56 52L72 48Z", BK), pp("M32 66C42 58 58 58 68 66C60 72 40 72 32 66Z", BK))),
    Art("Serwer", 0, listOf(pp(rr(14, 12, 72, 22, 6) + rr(14, 40, 72, 22, 6) + rr(14, 68, 72, 22, 6), GY), pp(oo(26, 23, 3) + oo(26, 51, 3), GR), pp(oo(26, 79, 3), RD))),
    Art("Data", 0, listOf(pp(CLOUD, BL), pp("M44 46H56V62H66L50 80L34 62H44Z", WH))),
    Art("Radar", 0, listOf(pp(ring(50, 50, 42, 36) + ring(50, 50, 26, 21) + oo(50, 50, 6), GR), pp(rr(50, 48, 40, 4, 2), GR))),
    Art("Çip", 0, listOf(pp(rr(30, 10, 6, 14, 2) + rr(47, 10, 6, 14, 2) + rr(64, 10, 6, 14, 2) + rr(30, 76, 6, 14, 2) + rr(47, 76, 6, 14, 2) + rr(64, 76, 6, 14, 2) + rr(10, 30, 14, 6, 2) + rr(10, 47, 14, 6, 2) + rr(10, 64, 14, 6, 2) + rr(76, 30, 14, 6, 2) + rr(76, 47, 14, 6, 2) + rr(76, 64, 14, 6, 2), GY), pp(rr(24, 24, 52, 52, 8), DK), pp(rr(38, 38, 24, 24, 4), CY))),
    Art("Bomba", 0, listOf(pp(oo(44, 58, 30), BK), pp(rr(56, 16, 8, 16, 3), GY), pp(oo(74, 12, 7), YL))),
    Art("Monitor", 0, listOf(pp(rr(42, 70, 16, 10, 2) + rr(28, 80, 44, 8, 4), GY), pp(rr(10, 14, 80, 56, 8), GY), pp(rr(16, 20, 68, 44, 4), BK), pp(rr(24, 30, 30, 4, 2) + rr(24, 40, 42, 4, 2) + rr(24, 50, 20, 4, 2), GR))),
    Art("Ýyldyrym", 0, listOf(pp("M58 4L20 55L45 55L38 96L80 40L54 40Z", YL))),
    Art("Goragçy", 0, listOf(pp(SHIELD, GR), pp("M30 50L44 64L72 36L66 30L44 52L36 44Z", WH))),
    Art("Parol", 0, listOf(pp(rr(8, 32, 84, 36, 10), DK), pp(oo(28, 50, 6) + oo(44, 50, 6) + oo(60, 50, 6) + oo(76, 50, 6), CY))),
    // ---- Programmist
    Art("Git", 1, listOf(pp(rr(46, 22, 8, 56, 3) + rr(46, 48, 32, 8, 3), GY), pp(oo(50, 20, 10) + oo(50, 80, 10) + oo(80, 52, 10), OR))),
    Art("Kalkulýator", 1, listOf(pp(rr(20, 8, 60, 84, 10), GY), pp(rr(28, 16, 44, 20, 4), BK), pp(rr(28, 44, 12, 10, 3) + rr(44, 44, 12, 10, 3) + rr(60, 44, 12, 10, 3) + rr(28, 60, 12, 10, 3) + rr(44, 60, 12, 10, 3) + rr(60, 60, 12, 10, 3) + rr(28, 76, 12, 10, 3) + rr(44, 76, 12, 10, 3), BL), pp(rr(60, 76, 12, 10, 3), OR))),
    Art("Database", 1, listOf(pp("M16 24C16 14 84 14 84 24V76C84 86 16 86 16 76Z", BL), pp("M16 24C16 34 84 34 84 24C84 14 16 14 16 24Z", CY), pp("M16 44C16 54 84 54 84 44V50C84 60 16 60 16 50Z", CY))),
    Art("API", 1, listOf(pp(CLOUD, BL), pp("M40 48L30 58L40 68L43 65L36 58L43 51Z", WH), pp("M60 48L70 58L60 68L57 65L64 58L57 51Z", WH))),
    Art("Ýalňyşlyk", 1, listOf(pp(oo(50, 50, 42), RD), pp(rr(45, 24, 10, 34, 5), WH), pp(oo(50, 72, 6), WH))),
    Art("Robot", 1, listOf(pp(rr(47, 10, 6, 16, 3), GY), pp(oo(50, 10, 6), RD), pp(rr(18, 26, 64, 52, 14), GY), pp(oo(36, 48, 8) + oo(64, 48, 8), CY), pp(rr(36, 62, 28, 6, 3), DK))),
    Art("Mobil app", 1, listOf(pp(rr(24, 8, 52, 84, 12), DK), pp(rr(32, 20, 16, 16, 4), BL), pp(rr(52, 20, 16, 16, 4), GR), pp(rr(32, 42, 16, 16, 4), OR), pp(rr(52, 42, 16, 16, 4), PK))),
    Art("Brauzer", 1, listOf(pp(rr(8, 16, 84, 68, 10), WH), pp(rr(8, 16, 84, 18, 8), BL), pp(oo(20, 25, 3) + oo(30, 25, 3), WH), pp(rr(18, 44, 40, 6, 3) + rr(18, 58, 56, 6, 3) + rr(18, 70, 30, 6, 3), GY))),
    Art("Dokument", 1, listOf(pp("M24 8H60L80 28V92H24Z", WH), pp("M60 8V28H80Z", GY), pp(rr(32, 44, 40, 5, 2) + rr(32, 56, 40, 5, 2) + rr(32, 68, 28, 5, 2), BL))),
    Art("Klyuç", 1, listOf(pp("M70 8C58 8 50 18 54 30L12 72C8 76 8 84 14 88C18 92 26 92 30 88L72 46C84 50 94 42 92 30L80 40L68 36L64 24L74 14C72 10 72 8 70 8Z", GY))),
    Art("Docker", 1, listOf(pp(rr(10, 44, 24, 16, 3) + rr(38, 44, 24, 16, 3) + rr(66, 44, 24, 16, 3) + rr(24, 26, 24, 16, 3) + rr(52, 26, 24, 16, 3), CY), pp("M6 62H94C92 82 70 92 40 90C20 88 8 78 6 62Z", BL))),
    Art("Raketa", 1, listOf(pp("M38 60L22 78V86L40 78Z", RD), pp("M62 60L78 78V86L60 78Z", RD), pp("M50 6C68 22 72 50 62 72H38C28 50 32 22 50 6Z", WH), pp(oo(50, 40, 9), BL), pp("M42 76H58L50 96Z", OR))),
    Art("Zynjyr", 1, listOf(pp(ring(34, 50, 24, 13), BL), pp(ring(66, 50, 24, 13), NV))),
    Art("Gözleg", 1, listOf(pp("M62 62L90 90L82 98L54 70Z", DK), pp(ring(42, 42, 32, 22), GY))),
    Art("Halanan", 1, listOf(pp(STAR, GD))),
    // ---- Geýmer
    Art("Zar", 2, listOf(pp(rr(14, 14, 72, 72, 16), WH), pp(oo(34, 34, 6) + oo(66, 34, 6) + oo(50, 50, 6) + oo(34, 66, 6) + oo(66, 66, 6), BK))),
    Art("Gylyç", 2, listOf(pp("M50 4L60 14V64H40V14Z", GY), pp(rr(24, 64, 52, 8, 3), GD), pp(rr(45, 72, 10, 18, 3), BR))),
    Art("Galkan", 2, listOf(pp(SHIELD, NV), pp("M50 28L56 44H72L59 54L64 70L50 60L36 70L41 54L28 44H44Z", GD))),
    Art("Jan", 2, listOf(pp(HEART, RD))),
    Art("Täç", 2, listOf(pp("M8 75L12 28L35 52L50 20L65 52L88 28L92 75Z", GD), pp(rr(8, 76, 84, 10, 4), YL), pp(oo(50, 62, 5), RD))),
    Art("Granata", 2, listOf(pp(rr(44, 12, 12, 14, 3), GY), pp("M56 16L80 12V20L56 26Z", GY), pp(oo(50, 60, 30), GR))),
    Art("Sandyk", 2, listOf(pp(rr(10, 40, 80, 46, 8), BR), pp("M10 40C10 18 90 18 90 40Z", OR), pp(rr(44, 50, 12, 16, 3), GD))),
    Art("Almaz", 2, listOf(pp("M30 14H70L94 40L50 90L6 40Z", CY), pp("M30 14H70L60 40H40Z", WH))),
    Art("Aliýen", 2, listOf(pp("M50 10C26 10 12 28 14 50C16 70 34 88 50 88C66 88 84 70 86 50C88 28 74 10 50 10Z", GR), pp("M22 44C34 40 44 48 42 58C32 60 22 54 22 44Z", BK), pp("M78 44C66 40 56 48 58 58C68 60 78 54 78 44Z", BK))),
    Art("Nyşan", 2, listOf(pp(ring(50, 50, 44, 34), RD), pp(ring(50, 50, 28, 18), WH), pp(oo(50, 50, 10), RD))),
    Art("Arwah", 2, listOf(pp("M18 90V46C18 26 32 12 50 12C68 12 82 26 82 46V90L70 80L60 90L50 80L40 90L30 80Z", PU), pp(oo(38, 44, 8) + oo(62, 44, 8), WH), pp(oo(40, 44, 4) + oo(64, 44, 4), BL))),
    Art("Eliksir", 2, listOf(pp(rr(36, 4, 28, 8, 3), BR), pp("M40 8H60V30L82 72C88 84 80 92 70 92H30C20 92 12 84 18 72L40 30Z", GR))),
    Art("Naýuş", 2, listOf(pp("M16 60V50C16 28 30 14 50 14C70 14 84 28 84 50V60H74V50C74 34 64 24 50 24C36 24 26 34 26 50V60Z", DK), pp(rr(10, 54, 18, 30, 8) + rr(72, 54, 18, 30, 8), RD), pp(rr(22, 82, 30, 5, 2), GY))),
    Art("Teňňe", 2, listOf(pp(oo(50, 50, 42), GD), pp(ring(50, 50, 32, 27), YL))),
    Art("Kart", 2, listOf(pp(rr(22, 8, 56, 84, 8), WH), pp("M50 24C40 38 26 46 30 58C33 66 44 64 48 58L44 74H56L52 58C56 64 67 66 70 58C74 46 60 38 50 24Z", BK))),
    // ---- Dogtar
    Art("Stetoskop", 3, listOf(pp("M18 12H30V36C30 46 38 52 50 52C62 52 70 46 70 36V12H82V36C82 52 70 64 56 64V70H44V64C30 64 18 52 18 36Z", GY), pp(oo(50, 82, 12), BL))),
    Art("Shpris", 3, listOf(pp(rr(28, 14, 44, 8, 3) + rr(46, 4, 8, 12, 2), GY), pp(rr(36, 24, 28, 48, 4), WH), pp(rr(40, 40, 20, 28, 2), RD), pp(rr(48, 72, 4, 22, 2), GY))),
    Art("Termometr", 3, listOf(pp(rr(42, 8, 16, 64, 8), WH), pp(oo(50, 76, 16), RD), pp(rr(46, 30, 8, 46, 4), RD))),
    Art("Tabletka", 3, listOf(pp(oo(50, 50, 40), WH), pp("M50 10A40 40 0 0 0 50 90Z", BL))),
    Art("Mikroskop", 3, listOf(pp(rr(24, 82, 52, 10, 4), GY), pp("M58 18L74 30C84 44 78 66 56 76L52 68C68 62 70 48 64 40L52 30Z", GY), pp(rr(36, 8, 18, 46, 6), DK), pp(rr(30, 56, 30, 6, 2), GY))),
    Art("Süňk", 3, listOf(pp("M24 34C14 34 12 20 24 18C28 12 38 16 36 24L68 56C76 54 86 62 82 70C90 74 86 88 74 86C70 92 58 88 60 78L28 46C28 40 28 38 24 34Z", WH))),
    Art("Aptek", 3, listOf(pp("M34 34V26C34 20 38 16 44 16H56C62 16 66 20 66 26V34H58V26H42V34Z", DK), pp(rr(10, 34, 80, 52, 10), GR), pp(rr(44, 46, 12, 28, 3) + rr(36, 54, 28, 12, 3), WH))),
    Art("Mikrob", 3, listOf(pp(oo(50, 12, 8) + oo(50, 88, 8) + oo(12, 50, 8) + oo(88, 50, 8) + oo(24, 24, 7) + oo(76, 76, 7) + oo(76, 24, 7) + oo(24, 76, 7), GR), pp(oo(50, 50, 28), GR), pp(oo(42, 44, 5) + oo(58, 44, 5), BK))),
    Art("Diş", 3, listOf(pp("M30 12C20 12 12 22 14 36C16 50 24 54 26 70C28 86 34 90 38 80C40 72 44 62 50 62C56 62 60 72 62 80C66 90 72 86 74 70C76 54 84 50 86 36C88 22 80 12 70 12C62 12 58 18 50 18C42 18 38 12 30 12Z", WH))),
    Art("Gan", 3, listOf(pp("M50 6C34 30 20 46 20 62C20 80 34 92 50 92C66 92 80 80 80 62C80 46 66 30 50 6Z", RD))),
    Art("Tiz kömek", 3, listOf(pp(rr(6, 36, 62, 38, 6), WH), pp("M68 46H84L94 60V74H68Z", WH), pp(rr(32, 42, 8, 26, 2) + rr(23, 51, 26, 8, 2), RD), pp(rr(30, 26, 12, 8, 3), RD), pp(oo(26, 76, 9) + oo(78, 76, 9), DK))),
    Art("Hassahana", 3, listOf(pp(rr(16, 28, 68, 62, 6), WH), pp(rr(36, 12, 28, 22, 5), RD), pp(rr(47, 16, 6, 14, 1) + rr(43, 20, 14, 6, 1), WH), pp(rr(26, 46, 12, 10, 2) + rr(44, 46, 12, 10, 2) + rr(62, 46, 12, 10, 2), BL), pp(rr(42, 68, 16, 22, 3), GY))),
    Art("Beýni", 3, listOf(pp(oo(36, 44, 22) + oo(64, 44, 22) + oo(50, 64, 20), PK), pp(rr(48, 26, 4, 54, 2), RD))),
    Art("Göz lukman", 3, listOf(pp(EYE, WH), pp(oo(50, 50, 18), BL), pp(oo(50, 50, 8), BK))),
    Art("Kart lukman", 3, listOf(pp(rr(18, 14, 64, 78, 8), BR), pp(rr(24, 24, 52, 62, 4), WH), pp(rr(36, 8, 28, 14, 5), GY), pp(rr(32, 38, 36, 5, 2) + rr(32, 50, 36, 5, 2) + rr(32, 62, 22, 5, 2), BL))),
    // ---- Mugallym
    Art("Tagta", 4, listOf(pp(rr(8, 14, 84, 60, 6), BR), pp(rr(14, 20, 72, 48, 3), GRD), pp(rr(20, 74, 60, 6, 3), GY), pp(rr(22, 32, 36, 4, 2) + rr(22, 44, 48, 4, 2), WH))),
    Art("Globus", 4, listOf(pp(rr(46, 78, 8, 12, 2) + rr(32, 88, 36, 6, 3), GY), pp(oo(50, 46, 34), BL), pp("M36 30C46 26 52 34 48 42C42 48 34 44 36 30Z", GR), pp("M58 50C70 46 74 58 66 66C60 68 56 60 58 50Z", GR))),
    Art("Çyzgyç", 4, listOf(pp("M14 70L70 14L86 30L30 86Z", YL), pp("M26 72L66 32L70 36L30 76Z", OR))),
    Art("Abakus", 4, listOf(pp(rr(10, 16, 80, 68, 6), BR), pp(rr(16, 34, 68, 4, 2) + rr(16, 50, 68, 4, 2) + rr(16, 66, 68, 4, 2), GY), pp(oo(30, 36, 7) + oo(46, 36, 7), RD), pp(oo(54, 52, 7) + oo(70, 52, 7), BL), pp(oo(34, 68, 7) + oo(50, 68, 7), GR))),
    Art("Jaň", 4, listOf(pp(BELL, GD), pp(oo(50, 84, 8), GD))),
    Art("Ruçka", 4, listOf(pp("M70 8L92 30L38 84L10 90L16 62Z", BL), pp("M16 62L10 90L38 84Z", BK))),
    Art("Kolba", 4, listOf(pp(rr(36, 4, 28, 8, 3), GY), pp("M40 8H60V30L84 74C90 86 82 92 72 92H28C18 92 10 86 16 74L40 30Z", CY), pp("M26 66H74L82 80C84 86 80 88 72 88H28C20 88 16 86 18 80Z", PU))),
    Art("Pi", 4, listOf(pp(oo(50, 50, 44), PU), pp(rr(26, 32, 48, 8, 3) + rr(34, 40, 8, 32, 3) + rr(58, 40, 8, 28, 3), WH))),
    Art("Sertifikat", 4, listOf(pp("M62 82L58 98L72 90L86 98L82 82Z", RD), pp(rr(10, 18, 80, 56, 6), WH), pp(rr(22, 30, 56, 5, 2) + rr(30, 42, 40, 5, 2), GY), pp(oo(72, 72, 14), RD))),
    Art("Sagat", 4, listOf(pp(oo(50, 50, 44), WH), pp(ring(50, 50, 44, 38), BL), pp(rr(48, 24, 4, 28, 2) + rr(48, 48, 22, 4, 2), DK))),
    Art("Baha", 4, listOf(pp(STAR, OR))),
    Art("Magnit", 4, listOf(pp("M18 14H40V56C40 62 60 62 60 56V14H82V56C82 80 66 92 50 92C34 92 18 80 18 56Z", RD), pp(rr(18, 14, 22, 16) + rr(60, 14, 22, 16), WH))),
    Art("Papka", 4, listOf(pp("M8 24C8 18 12 14 18 14H38L46 24H82C88 24 92 28 92 34V78C92 84 88 88 82 88H18C12 88 8 84 8 78Z", YL))),
    Art("Mekdep", 4, listOf(pp("M4 42L50 12L96 42Z", RD), pp(rr(10, 40, 80, 48, 4), OR), pp(rr(42, 60, 16, 28, 3), BR), pp(rr(18, 52, 14, 14, 2) + rr(68, 52, 14, 14, 2), CY))),
    Art("Kitaplar", 4, listOf(pp(rr(10, 64, 80, 20, 4), BL), pp(rr(16, 42, 70, 20, 4), GR), pp(rr(12, 20, 72, 20, 4), RD))),
    // ---- Şahyr
    Art("Gül", 5, listOf(pp(rr(47, 60, 6, 34, 3), GR), pp("M52 76C62 66 74 68 78 72C72 82 60 82 52 76Z", GR), pp(oo(50, 40, 26), RD), pp(oo(50, 40, 14), PK))),
    Art("Şem", 5, listOf(pp(rr(28, 88, 44, 6, 3), GY), pp(rr(36, 40, 28, 50, 4), WH), pp(rr(48, 34, 4, 8, 1), DK), pp("M50 8C60 20 62 30 50 40C38 30 40 20 50 8Z", OR))),
    Art("Söýgi", 5, listOf(pp(HEART, PK))),
    Art("Ýyldyzlar", 5, listOf(pp(STAR, GD), pp(oo(18, 22, 5) + oo(84, 74, 6) + oo(14, 76, 4), YL))),
    Art("Siýa", 5, listOf(pp(rr(40, 32, 20, 14, 3), GY), pp(rr(26, 44, 48, 44, 10), PU), pp(rr(36, 60, 28, 14, 3), WH))),
    Art("Şygyr kitaby", 5, listOf(pp(rr(22, 10, 58, 80, 6), PU), pp(rr(22, 10, 10, 80, 4), NV), pp(rr(40, 28, 30, 5, 2) + rr(40, 40, 22, 5, 2), GD))),
    Art("Guş", 5, listOf(pp("M10 56C26 50 38 40 46 24C54 36 62 40 74 38L90 28C90 52 78 72 54 76C40 78 24 70 10 56Z", BL))),
    Art("Kebelek", 5, listOf(pp("M50 52C32 60 20 80 34 86C44 88 50 70 50 52Z", PU), pp("M50 52C68 60 80 80 66 86C56 88 50 70 50 52Z", PU), pp("M50 50C30 14 6 20 12 46C14 58 34 62 50 50Z", PK), pp("M50 50C70 14 94 20 88 46C86 58 66 62 50 50Z", PK), pp(rr(47, 30, 6, 44, 3), DK))),
    Art("Lale", 5, listOf(pp(rr(47, 54, 6, 38, 3), GR), pp("M30 16C34 40 40 52 50 56C60 52 66 40 70 16C60 22 56 24 50 18C44 24 40 22 30 16Z", PK))),
    Art("Gün-dag", 5, listOf(pp(oo(50, 40, 22), OR), pp("M0 92L28 56L48 80L68 50L100 92Z", BL))),
    Art("Dutar", 5, listOf(pp(rr(46, 8, 8, 48, 2), BR), pp(rr(42, 4, 16, 10, 3), DK), pp("M50 52C36 52 28 62 28 74C28 86 38 94 50 94C62 94 72 86 72 74C72 62 64 52 50 52Z", BR), pp(oo(50, 74, 8), DK))),
    Art("Nota", 5, listOf(pp("M38 14L80 6V62C80 72 70 78 62 74C54 70 56 60 64 58C70 56 72 58 72 58V24L46 30V74C46 84 36 90 28 86C20 82 22 72 30 70C36 68 38 70 38 70Z", PU))),
    Art("Hat", 5, listOf(pp(rr(8, 24, 84, 56, 8), WH), pp("M10 26L50 56L90 26L84 20H16Z", GY))),
    Art("Günüň", 5, listOf(pp(rr(46, 6, 8, 16, 3) + rr(46, 78, 8, 16, 3) + rr(6, 46, 16, 8, 3) + rr(78, 46, 16, 8, 3), OR), pp(oo(50, 50, 22), YL))),
    Art("Çiçek", 5, listOf(pp(oo(50, 26, 16) + oo(74, 44, 16) + oo(64, 72, 16) + oo(36, 72, 16) + oo(26, 44, 16), PK), pp(oo(50, 50, 12), YL))),
    // ---- Talyp
    Art("Depder", 6, listOf(pp(rr(20, 8, 60, 84, 8), BL), pp(rr(14, 20, 14, 5, 2) + rr(14, 38, 14, 5, 2) + rr(14, 56, 14, 5, 2) + rr(14, 74, 14, 5, 2), GY), pp(rr(38, 24, 30, 14, 3), WH))),
    Art("Karandaş guty", 6, listOf(pp(rr(34, 10, 8, 32, 2), RD), pp(rr(46, 6, 8, 36, 2), YL), pp(rr(58, 12, 8, 30, 2), GR), pp(rr(26, 36, 48, 54, 8), PU))),
    Art("Diplom", 6, listOf(pp(rr(10, 32, 80, 36, 18), WH), pp(rr(44, 32, 12, 36), RD))),
    Art("Planşet", 6, listOf(pp(rr(16, 10, 68, 80, 10), DK), pp(rr(22, 18, 56, 60, 4), CY), pp(oo(50, 84, 3), GY))),
    Art("Budilnik", 6, listOf(pp(oo(22, 22, 12) + oo(78, 22, 12), GD), pp(oo(50, 54, 34), RD), pp(oo(50, 54, 26), WH), pp(rr(48, 38, 4, 18, 2) + rr(48, 52, 16, 4, 2), DK))),
    Art("Kofe", 6, listOf(pp(rr(30, 10, 6, 14, 3) + rr(46, 6, 6, 18, 3) + rr(60, 10, 6, 14, 3), GY), pp("M74 38H84C92 38 92 56 82 58H74V52H80C84 52 84 44 80 44H74Z", WH), pp("M16 30H74V62C74 78 62 90 46 90C30 90 16 78 16 62Z", WH))),
    Art("Baýdak", 6, listOf(pp(rr(24, 8, 6, 86, 2), GY), pp("M30 12H84L72 30L84 48H30Z", RD))),
    Art("Kitaphana", 6, listOf(pp(rr(10, 12, 80, 78, 4), BR), pp(rr(16, 20, 8, 26, 2), RD), pp(rr(26, 24, 8, 22, 2), BL), pp(rr(36, 18, 8, 28, 2), GR), pp(rr(48, 22, 8, 24, 2), YL), pp(rr(60, 20, 8, 26, 2), PU), pp(rr(18, 56, 8, 26, 2), OR), pp(rr(28, 60, 8, 22, 2), CY), pp(rr(38, 54, 8, 28, 2), PK))),
    Art("Äýnek", 6, listOf(pp(ring(30, 52, 22, 16) + ring(70, 52, 22, 16) + rr(48, 46, 4, 8, 2) + rr(4, 46, 8, 4, 2) + rr(88, 46, 8, 4, 2), DK))),
    Art("Nauşnik", 6, listOf(pp("M16 60V50C16 28 30 14 50 14C70 14 84 28 84 50V60H74V50C74 34 64 24 50 24C36 24 26 34 26 50V60Z", DK), pp(rr(10, 54, 18, 30, 8) + rr(72, 54, 18, 30, 8), PU))),
    Art("Medal", 6, listOf(pp("M30 8H46L54 38H40Z", RD), pp("M70 8H54L46 38H60Z", BL), pp(oo(50, 62, 28), GD), pp("M50 48L55 59H67L58 66L61 78L50 71L39 78L42 66L33 59H45Z", WH))),
    Art("Mikrofon", 6, listOf(pp("M22 44V50C22 68 34 78 50 78C66 78 78 68 78 50V44H70V50C70 62 62 70 50 70C38 70 30 62 30 50V44Z", DK), pp(rr(44, 78, 12, 12, 2) + rr(32, 88, 36, 6, 3), DK), pp(rr(36, 10, 28, 50, 14), GY))),
    Art("Test", 6, listOf(pp(rr(16, 10, 68, 82, 8), WH), pp(rr(26, 26, 12, 12, 3) + rr(26, 48, 12, 12, 3) + rr(26, 70, 12, 12, 3), GR), pp(rr(44, 29, 28, 6, 3) + rr(44, 51, 28, 6, 3) + rr(44, 73, 22, 6, 3), GY))),
    Art("Kompas", 6, listOf(pp(oo(50, 50, 44), GY), pp(oo(50, 50, 36), WH), pp("M50 18L60 50H40Z", RD), pp("M50 82L60 50H40Z", BL))),
    Art("Ýokary", 6, listOf(pp("M14 46H32V90H14Z", BL), pp("M36 46L52 12C60 10 66 18 64 28L62 40H84C92 40 96 48 92 56L84 82C82 88 78 90 72 90H36Z", YL))),
    // ---- Çopan
    Art("Geçi", 7, listOf(pp("M32 18L24 6L40 12C44 16 56 16 60 12L76 6L68 18C74 30 74 44 66 56L62 78H38L34 56C26 44 26 30 32 18Z", WH), pp(oo(40, 36, 4) + oo(60, 36, 4), BK), pp(rr(46, 78, 8, 12, 3), GY))),
    Art("Düýe", 7, listOf(pp("M10 64C10 54 16 52 20 52L24 30C26 22 34 22 36 30L40 44C46 36 56 34 62 40L70 26C72 22 80 22 80 28V52H88V86H80V62H72V86H64V62H34V86H26V62H18V86H10Z", BR))),
    Art("Bürgüt", 7, listOf(pp("M50 14C56 24 62 26 74 22C70 38 74 50 94 58C76 60 66 66 58 82L50 70L42 82C34 66 24 60 6 58C26 50 30 38 26 22C38 26 44 24 50 14Z", BR), pp("M46 22L50 34L54 22Z", YL))),
    Art("Ýurt", 7, listOf(pp("M10 82V54C10 44 30 26 50 26C70 26 90 44 90 54V82Z", WH), pp("M12 52C14 40 32 22 50 22C68 22 86 40 88 52C70 44 30 44 12 52Z", RD), pp("M42 82V62C42 56 58 56 58 62V82Z", BR))),
    Art("Süýt", 7, listOf(pp("M38 10H62V24C70 30 74 38 74 48V86C74 90 70 92 66 92H34C30 92 26 90 26 86V48C26 38 30 30 38 24Z", WH), pp(rr(32, 52, 36, 18, 3), BL), pp(rr(36, 6, 28, 8, 3), BL))),
    Art("Peýnir", 7, listOf(pp("M8 60L92 24V74H8Z", YL), pp(oo(34, 56, 5) + oo(60, 50, 6) + oo(70, 64, 4) + oo(24, 68, 4), OR))),
    Art("Aýak", 7, listOf(pp(oo(50, 66, 22), BR), pp(oo(24, 44, 9) + oo(40, 28, 9) + oo(60, 28, 9) + oo(76, 44, 9), BR))),
    Art("At", 7, listOf(pp("M30 90V62C22 56 20 40 28 28L24 8L38 20C54 12 74 20 78 40L70 54L64 52C60 58 62 70 66 90Z", BR), pp(oo(52, 32, 3), BK))),
    Art("Ýumurtga", 7, listOf(pp("M50 12C34 12 22 40 22 62C22 80 34 90 50 90C66 90 78 80 78 62C78 40 66 12 50 12Z", WH))),
    Art("Çelek", 7, listOf(pp("M22 30H78L72 88H28Z", GY), pp(rr(24, 44, 52, 6, 2), DK))),
    Art("Ýagyş", 7, listOf(pp(CLOUD, GY), pp(rr(30, 80, 6, 12, 3) + rr(48, 80, 6, 12, 3) + rr(66, 80, 6, 12, 3), BL))),
    Art("Agaç", 7, listOf(pp(rr(44, 56, 12, 36, 3), BR), pp(oo(50, 34, 26) + oo(32, 52, 18) + oo(68, 52, 18), GR))),
    Art("Bugdaý", 7, listOf(pp(rr(48, 28, 4, 66, 2), GD), pp("M50 8C58 16 58 24 50 32C42 24 42 16 50 8Z", GD), pp("M44 34C34 32 28 40 32 48C42 46 46 42 44 34Z", GD), pp("M56 34C66 32 72 40 68 48C58 46 54 42 56 34Z", GD), pp("M44 52C34 50 28 58 32 66C42 64 46 60 44 52Z", GD), pp("M56 52C66 50 72 58 68 66C58 64 54 60 56 52Z", GD))),
    Art("Çadyr", 7, listOf(pp("M50 12L92 88H8Z", OR), pp("M50 44L66 88H34Z", BR))),
    Art("Bal", 7, listOf(pp(rr(24, 18, 52, 12, 5), BR), pp("M26 28H74V82C74 88 70 92 64 92H36C30 92 26 88 26 82Z", YL), pp(rr(36, 48, 28, 22, 5), WH))),
    // ---- Taksi
    Art("Stop", 8, listOf(pp("M34 8H66L92 34V66L66 92H34L8 66V34Z", RD), pp(rr(22, 44, 56, 12, 3), WH))),
    Art("Çyra", 8, listOf(pp(rr(30, 6, 40, 88, 12), DK), pp(oo(50, 24, 10), RD), pp(oo(50, 50, 10), YL), pp(oo(50, 76, 10), GR))),
    Art("Benzin", 8, listOf(pp("M64 30H76C84 30 88 36 88 44V70C88 76 80 76 80 70V48H64Z", DK), pp(rr(20, 12, 44, 80, 6), RD), pp(rr(28, 22, 28, 18, 3), WH))),
    Art("Karta", 8, listOf(pp("M6 22L34 12L66 22L94 12V78L66 88L34 78L6 88Z", GR), pp("M66 30C58 30 52 36 52 44C52 52 66 66 66 66C66 66 80 52 80 44C80 36 74 30 66 30Z", RD))),
    Art("Spidometr", 8, listOf(pp(oo(50, 54, 42), DK), pp(ring(50, 54, 36, 32), CY), pp("M50 54L72 30L76 34Z", RD), pp(oo(50, 54, 6), GY))),
    Art("Awtobus", 8, listOf(pp(rr(10, 18, 80, 60, 10), BL), pp(rr(16, 26, 18, 18, 3) + rr(40, 26, 18, 18, 3) + rr(64, 26, 18, 18, 3), WH), pp(oo(24, 66, 5) + oo(76, 66, 5), YL), pp(oo(28, 82, 8) + oo(72, 82, 8), DK))),
    Art("Ýol", 8, listOf(pp("M36 4H64L92 96H8Z", DK), pp(rr(48, 10, 4, 12, 2) + rr(48, 34, 4, 14, 2) + rr(48, 60, 4, 18, 2), YL))),
    Art("Sirena", 8, listOf(pp(rr(24, 62, 52, 12, 4), GY), pp("M30 62C30 40 38 26 50 26C62 26 70 40 70 62Z", RD))),
    Art("Çemodan", 8, listOf(pp("M36 28V20C36 16 40 12 44 12H56C60 12 64 16 64 20V28H58V20H42V28Z", DK), pp(rr(12, 28, 76, 56, 10), BR), pp(rr(28, 28, 6, 56) + rr(66, 28, 6, 56), YL))),
    Art("Bilet", 8, listOf(pp("M8 26H92V42C86 42 86 58 92 58V74H8V58C14 58 14 42 8 42Z", YL), pp(rr(30, 38, 40, 6, 3) + rr(30, 52, 26, 6, 3), OR))),
    Art("Çagyryş", 8, listOf(pp("M24 12C36 8 40 12 42 20L44 30C44 36 38 38 34 40C40 52 48 60 60 66C62 62 64 56 70 56L80 58C88 60 92 64 88 76C82 92 56 82 36 62C16 42 8 18 24 12Z", GR))),
    Art("Pul", 8, listOf(pp(rr(8, 26, 84, 48, 6), GR), pp(oo(50, 50, 14), WH), pp(oo(20, 38, 4) + oo(80, 62, 4), WH))),
    Art("Taksometr", 8, listOf(pp(rr(14, 20, 72, 60, 8), DK), pp(rr(22, 28, 56, 24, 4), GRD), pp(rr(24, 60, 12, 10, 3), RD), pp(rr(44, 60, 12, 10, 3), YL), pp(rr(64, 60, 12, 10, 3), BL))),
    Art("Şina", 8, listOf(pp(ring(50, 50, 44, 22), BK), pp(ring(50, 50, 20, 11), GY), pp(oo(50, 50, 7), GY))),
    Art("Parkowka", 8, listOf(pp(rr(10, 10, 80, 80, 14), BL), pp("M34 26H56C68 26 72 34 72 42C72 50 68 58 56 58H44V76H34Z", WH), pp("M44 36V48H54C58 48 60 46 60 42C60 38 58 36 54 36Z", BL))),
    // ---- Uçujy
    Art("Wertolýot", 9, listOf(pp(rr(22, 64, 56, 5, 2), DK), pp(rr(14, 18, 72, 5, 2) + rr(46, 22, 6, 8, 1), GY), pp("M20 46C20 34 32 28 46 28H62C74 28 82 36 82 46V54H20Z", RD), pp(rr(78, 40, 16, 6, 2), GY), pp("M28 38H46V50H28Z", CY))),
    Art("Parašýut", 9, listOf(pp("M8 44C8 22 28 8 50 8C72 8 92 22 92 44C84 38 76 38 70 44C64 38 56 38 50 44C44 38 36 38 30 44C24 38 16 38 8 44Z", RD), pp("M28 46L48 78H52L72 46L68 46L50 72L32 46Z", DK), pp(oo(50, 86, 8), DK))),
    Art("Roza", 9, listOf(pp("M50 6L60 40L94 50L60 60L50 94L40 60L6 50L40 40Z", BL))),
    Art("Diň", 9, listOf(pp("M38 92L44 40H56L62 92Z", GY), pp(rr(30, 20, 40, 22, 5), CY), pp(rr(26, 12, 48, 10, 4), DK), pp(rr(48, 2, 4, 10, 1), GY))),
    Art("Pilot şlýapa", 9, listOf(pp("M12 56C12 36 28 24 50 24C72 24 88 36 88 56Z", NV), pp("M10 56H90L84 70H16Z", DK), pp(oo(50, 40, 8), GD))),
    Art("Pasport", 9, listOf(pp(rr(20, 10, 60, 80, 8), NV), pp(oo(50, 42, 16), GD), pp(rr(34, 70, 32, 5, 2), GD))),
    Art("Bilet uçar", 9, listOf(pp(rr(8, 24, 84, 52, 8), WH), pp(rr(8, 24, 84, 14, 6), BL), pp(rr(18, 48, 40, 5, 2) + rr(18, 60, 28, 5, 2), GY), pp(rr(68, 46, 3, 22) + rr(74, 46, 6, 22) + rr(84, 46, 3, 22), DK))),
    Art("Dünýä", 9, listOf(pp(oo(50, 50, 42), BL), pp("M30 30C42 24 50 34 44 44C36 50 26 44 30 30Z", GR), pp("M60 56C72 52 78 64 68 74C62 76 56 68 60 56Z", GR))),
    Art("Gün dogýar", 9, listOf(pp(rr(8, 70, 84, 6, 3), GY), pp("M16 70A34 34 0 0 1 84 70Z", OR), pp(rr(46, 10, 8, 14, 3) + rr(14, 28, 12, 6, 3) + rr(74, 28, 12, 6, 3), YL))),
    Art("Propeller", 9, listOf(pp("M50 50C40 30 44 8 50 8C56 8 60 30 50 50Z", DK), pp("M50 50C70 40 92 44 92 50C92 56 70 60 50 50Z", DK), pp("M50 50C60 70 56 92 50 92C44 92 40 70 50 50Z", DK), pp("M50 50C30 60 8 56 8 50C8 44 30 40 50 50Z", DK), pp(oo(50, 50, 10), GY))),
    Art("Gämi", 9, listOf(pp("M10 66H90L78 86H22Z", BR), pp("M50 12V60H20Z", WH), pp("M54 20V60H80Z", RD))),
    Art("Şar", 9, listOf(pp(rr(40, 72, 3, 10, 1) + rr(57, 72, 3, 10, 1), DK), pp("M50 6C78 6 90 30 80 52C76 60 66 68 62 74H38C34 68 24 60 20 52C10 30 22 6 50 6Z", RD), pp("M50 6C40 20 38 52 44 74H56C62 52 60 20 50 6Z", YL), pp(rr(40, 80, 20, 14, 3), BR))),
    Art("UFO", 9, listOf(pp("M26 50C26 30 38 18 50 18C62 18 74 30 74 50Z", CY), pp("M6 56C6 48 24 44 50 44C76 44 94 48 94 56C94 66 76 70 50 70C24 70 6 66 6 56Z", GY), pp(oo(26, 58, 4) + oo(50, 62, 4) + oo(74, 58, 4), YL))),
    Art("Gözlük gün", 9, listOf(pp("M8 40H92L88 52C86 64 74 70 64 66C58 64 54 58 50 52C46 58 42 64 36 66C26 70 14 64 12 52Z", DK))),
    Art("Baýdak", 9, listOf(pp(rr(18, 8, 6, 86, 2), GY), pp("M24 14H88V54H24Z", BL), pp(rr(24, 28, 64, 12), WH))),
    // ---- Tikinçi
    Art("Iňne", 10, listOf(pp("M80 6L94 20L36 84C30 90 20 90 16 86L12 82C8 78 8 70 14 64Z", GY), pp(oo(24, 76, 5), PK))),
    Art("Maşyn", 10, listOf(pp(rr(8, 68, 84, 14, 6), GY), pp("M14 68V30C14 24 18 20 24 20H80V44H66V68Z", PK), pp(rr(72, 44, 4, 22, 1), GY), pp(oo(86, 34, 8), GY))),
    Art("Metr", 10, listOf(pp(rr(8, 38, 84, 24, 6), YL), pp(rr(16, 38, 3, 10) + rr(26, 38, 3, 14) + rr(36, 38, 3, 10) + rr(46, 38, 3, 14) + rr(56, 38, 3, 10) + rr(66, 38, 3, 14) + rr(76, 38, 3, 10), DK))),
    Art("Köýnek", 10, listOf(pp("M38 8H62L58 30L76 90H24L42 30Z", PK), pp(rr(40, 28, 20, 6, 2), PU))),
    Art("Koýnek-2", 10, listOf(pp("M30 10L10 26L22 44L30 38V90H70V38L78 44L90 26L70 10C66 20 34 20 30 10Z", BL), pp("M30 10C34 20 66 20 70 10L60 8C56 14 44 14 40 8Z", WH))),
    Art("Şlýapa", 10, listOf(pp("M4 66C4 56 28 52 50 52C72 52 96 56 96 66C96 78 72 82 50 82C28 82 4 78 4 66Z", BR), pp("M26 56C26 30 36 20 50 20C64 20 74 30 74 56C66 52 34 52 26 56Z", OR), pp(rr(28, 50, 44, 6, 3), RD))),
    Art("Askyç", 10, listOf(pp(rr(46, 14, 8, 22, 3), GY), pp("M50 34L94 72H6Z", GY))),
    Art("Düwmeler", 10, listOf(pp(oo(30, 34, 16), RD), pp(oo(70, 34, 16), YL), pp(oo(50, 70, 16), BL))),
    Art("Mata", 10, listOf(pp(rr(10, 16, 80, 68, 6), PK), pp(rr(18, 28, 14, 4, 2) + rr(38, 28, 14, 4, 2) + rr(58, 28, 14, 4, 2) + rr(18, 48, 14, 4, 2) + rr(38, 48, 14, 4, 2) + rr(58, 48, 14, 4, 2) + rr(18, 68, 14, 4, 2) + rr(38, 68, 14, 4, 2) + rr(58, 68, 14, 4, 2), WH))),
    Art("Mannekin", 10, listOf(pp(rr(47, 58, 6, 28, 2) + rr(30, 86, 40, 6, 3), GY), pp("M36 12C36 4 44 2 50 2C56 2 64 4 64 12Z", WH), pp("M36 12H64L70 26L66 58H34L30 26Z", WH))),
    Art("Matalar", 10, listOf(pp(rr(14, 36, 72, 18, 9), RD), pp(rr(20, 56, 60, 18, 9), BL), pp(rr(26, 16, 48, 18, 9), GR))),
    Art("Ýüp topy", 10, listOf(pp(oo(50, 50, 38), PU), pp("M20 40C40 52 60 52 80 40L82 48C60 62 40 62 18 48Z", WH))),
    Art("Bant", 10, listOf(pp("M44 52L32 90L46 80L50 56Z", RD), pp("M56 52L68 90L54 80L50 56Z", RD), pp("M50 46C34 20 8 24 12 46C14 60 34 58 50 46C66 58 86 60 88 46C92 24 66 20 50 46Z", RD), pp(oo(50, 46, 8), PK))),
    Art("Ütük", 10, listOf(pp("M8 74V56C8 38 24 24 44 24H74C86 24 94 34 92 46L88 74Z", BL), pp("M30 34C30 14 66 14 66 34L58 34C58 24 38 24 38 34Z", DK))),
    Art("Ýüplük", 10, listOf(pp("M26 90V50C26 24 74 24 74 50V90Z", GY), pp(oo(40, 48, 3) + oo(60, 48, 3) + oo(50, 60, 3) + oo(40, 72, 3) + oo(60, 72, 3), DK))),
    // ---- Telefon
    Art("Play", 11, listOf(pp(oo(50, 50, 44), RD), pp("M40 30L72 50L40 70Z", WH))),
    Art("Galereýa", 11, listOf(pp(rr(10, 16, 80, 68, 10), WH), pp("M10 76L34 44L52 66L66 52L90 78V76Z", GR), pp(oo(70, 34, 8), YL))),
    Art("Aýdym", 11, listOf(pp(rr(10, 10, 80, 80, 20), PU), pp("M42 30L70 24V60C70 66 64 70 58 68C52 66 54 58 60 56C64 55 66 56 66 56V38L46 42V68C46 74 40 78 34 76C28 74 30 66 36 64C40 63 42 64 42 64Z", WH))),
    Art("Poçta", 11, listOf(pp(rr(8, 22, 84, 56, 10), BL), pp("M10 26L50 56L90 26L84 20H16Z", WH))),
    Art("Wagt", 11, listOf(pp(oo(50, 50, 42), DK), pp(ring(50, 50, 42, 38), CY), pp(rr(48, 24, 4, 28, 2) + rr(48, 48, 24, 4, 2), WH))),
    Art("Gözleg app", 11, listOf(pp(rr(10, 10, 80, 80, 22), GR), pp(ring(44, 44, 22, 14), WH), pp("M60 60L78 78L72 84L54 66Z", WH))),
    Art("Güýç", 11, listOf(pp(oo(50, 50, 42), RD), pp(ring(50, 54, 22, 15), WH), pp(rr(46, 22, 8, 28, 4), WH))),
    Art("Bluetooth", 11, listOf(pp(rr(10, 10, 80, 80, 22), BL), pp("M46 20L66 38L52 50L66 62L46 80V54L34 64L30 58L44 50L30 42L34 36L46 46Z", WH))),
    Art("Ýer app", 11, listOf(pp(rr(10, 10, 80, 80, 22), GR), pp("M50 76C36 58 32 52 32 42C32 32 40 24 50 24C60 24 68 32 68 42C68 52 64 58 50 76Z", WH), pp(oo(50, 42, 7), GR))),
    Art("Çagyryş app", 11, listOf(pp(rr(10, 10, 80, 80, 22), GR), pp("M32 28C40 24 42 28 44 34L46 40C46 44 42 46 40 47C44 55 50 60 58 64C60 62 62 58 66 58L72 60C78 62 80 66 78 72C74 80 56 74 42 60C28 46 24 32 32 28Z", WH))),
    Art("Habar", 11, listOf(pp(BELL, GD), pp(oo(50, 84, 8), GD), pp(oo(72, 20, 10), RD))),
    Art("Signal", 11, listOf(pp(rr(12, 64, 14, 26, 3), GR), pp(rr(32, 48, 14, 42, 3), GR), pp(rr(52, 32, 14, 58, 3), GR), pp(rr(72, 14, 14, 76, 3), GY))),
    Art("Ýükle", 11, listOf(pp(oo(50, 50, 44), BL), pp("M44 22H56V46H70L50 70L30 46H44Z", WH), pp(rr(30, 74, 40, 8, 4), WH))),
    Art("Paýlaş", 11, listOf(pp("M36 46L66 28L70 34L40 52Z", BL), pp("M36 54L66 72L70 66L40 48Z", BL), pp(oo(30, 50, 12) + oo(72, 26, 12) + oo(72, 74, 12), NV))),
    Art("Smaýlik", 11, listOf(pp(oo(50, 50, 44), YL), pp(oo(36, 42, 6) + oo(64, 42, 6), BK), pp("M28 58C36 76 64 76 72 58C62 66 38 66 28 58Z", BK)))
)

val Arts: List<Art> = Arts1 + Arts2

private val PathCache = HashMap<String, Path>()
private fun basePath(d: String): Path = PathCache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

fun DrawScope.drawArt(art: Art, c: Offset, s: Float, alpha: Float, flat: Color?) {
    val k = s / 100f
    for (p in art.parts) {
        val path = Path().apply { addPath(basePath(p.d)) }
        val m = Matrix()
        m.translate(c.x - s / 2, c.y - s / 2)
        m.scale(k, k)
        path.transform(m)
        if (flat != null) { drawPath(path, flat, alpha = alpha); continue }
        val b = path.getBounds()
        translate(s * .02f, s * .03f) { drawPath(path, Color.Black.copy(alpha = .14f * alpha)) }
        drawPath(path, Brush.linearGradient(listOf(Color(p.a), Color(p.b)), b.topLeft, b.bottomRight), alpha = alpha)
        if (p.a != p.b) clipPath(path) {
            drawRect(
                Brush.linearGradient(listOf(Color.White.copy(alpha = .5f), Color.Transparent), b.topLeft, Offset(b.left + b.width * .7f, b.top + b.height * .55f)),
                b.topLeft, b.size, alpha
            )
        }
        drawPath(path, Color.Black.copy(alpha = .22f * alpha), style = Stroke(maxOf(1f, k * 1.2f)))
    }
}

val Backs = listOf(
    Bg("Neon", listOf(0xFF1E1B4B, 0xFF7C3AED, 0xFFEC4899), 0), Bg("Gün batyş", listOf(0xFFFFB347, 0xFFFF3D81, 0xFF6A11CB), 6),
    Bg("Umman", listOf(0xFF00C6FF, 0xFF0072FF), 6), Bg("Çöl", listOf(0xFF7DD3FC, 0xFFE0F2FE), 13),
    Bg("Gije", listOf(0xFF0F172A, 0xFF312E81), 8), Bg("Kandy", listOf(0xFFFFD1FF, 0xFFFAD0C4, 0xFFA1C4FD), 4),
    Bg("Altyn", listOf(0xFF3A2C0F, 0xFFB8860B, 0xFFFFE08A), 9), Bg("Ot", listOf(0xFFFF512F, 0xFFDD2476), 5),
    Bg("Lukman", listOf(0xFFE0F7FA, 0xFFB2F7EF), 10), Bg("Matrisa", listOf(0xFF000000, 0xFF052E16), 1),
    Bg("Shema", listOf(0xFF0B132B, 0xFF1E3A8A), 2), Bg("Geýmer", listOf(0xFF1A0B4D, 0xFF4C1D95, 0xFFBE185D), 3),
    Bg("Aurora", listOf(0xFF0F2027, 0xFF2C5364), 7), Bg("Depder", listOf(0xFFFFFBEB, 0xFFFEF3C7), 11),
    Bg("Asman", listOf(0xFF38BDF8, 0xFFBAE6FD), 12), Bg("Köçe", listOf(0xFF111827, 0xFF4B5563), 14),
    Bg("Tikin", listOf(0xFFF9A8D4, 0xFFC084FC), 15), Bg("Tagta", listOf(0xFF14532D, 0xFF166534), 16),
    Bg("Mawy", listOf(0xFFA18CD1, 0xFFFBC2EB), 0), Bg("Pyşdyl", listOf(0xFFFFECD2, 0xFFFCB69F), 4),
    Bg("Kosmos", listOf(0xFF000000, 0xFF1B1464, 0xFF6A11CB), 8), Bg("Metal", listOf(0xFF232526, 0xFF414345), 5),
    Bg("Gülgüne", listOf(0xFFFF9A9E, 0xFFFECFEF), 6), Bg("Zümrüt", listOf(0xFF0B3D2E, 0xFF34D399), 9),
    Bg("Gök dag", listOf(0xFF1E3C72, 0xFF2A5298), 13), Bg("Gyzgyljym", listOf(0xFFF12711, 0xFFF5AF19), 0),
    Bg("Bulutly", listOf(0xFF4B6CB7, 0xFF182848), 12), Bg("Kod", listOf(0xFF0D1117, 0xFF161B22), 2),
    Bg("Altyn gije", listOf(0xFF141E30, 0xFF243B55), 8), Bg("Pistaçi", listOf(0xFFD4FC79, 0xFF96E6A1), 4)
)

private fun rnd(i: Int): Float { var h = i * 1103515245 + 12345; h = (h shr 8) and 0x7fffff; return (h % 1000) / 1000f }

fun DrawScope.drawBack(b: Bg) {
    val w = size.width; val h = size.height; val u = w / 100f
    val wh = Color.White
    drawRect(Brush.linearGradient(b.cols.map { Color(it) }, Offset.Zero, Offset(w, h)))
    when (b.deco) {
        1 -> for (i in 0 until 16) for (j in 0 until 26) if (rnd(i * 31 + j * 7) > .55f)
            drawRect(Color(0xFF22C55E).copy(alpha = .12f + .55f * rnd(i * 13 + j)), Offset(i * w / 16 + u * .8f, j * h / 26), Size(u * 2.4f, u * 2.8f))
        2 -> for (k in 0 until 22) {
            val x = rnd(k * 3) * w; val y = rnd(k * 5 + 1) * h; val l = (rnd(k * 7 + 2) - .5f) * w * .5f
            val col = Color(0xFF38BDF8).copy(alpha = .35f)
            drawLine(col, Offset(x, y), Offset(x + l, y), u * .5f)
            drawLine(col, Offset(x + l, y), Offset(x + l, y + l * .6f), u * .5f)
            drawCircle(col, u * 1.4f, Offset(x + l, y + l * .6f))
        }
        3 -> {
            val hz = h * .55f; val c = Color(0xFFF472B6).copy(alpha = .55f)
            for (i in -10..10) drawLine(c, Offset(w / 2 + i * u * 2, hz), Offset(w / 2 + i * u * 14, h), u * .35f)
            for (k in 1..9) { val y = hz + (h - hz) * (k * k / 81f); drawLine(c, Offset(0f, y), Offset(w, y), u * .35f) }
        }
        4 -> for (i in 0 until 10) for (j in 0 until 10) drawCircle(wh.copy(alpha = .2f), u * 1.6f, Offset((i + .5f) * w / 10, (j + .5f) * h / 10))
        5 -> for (i in -5 until 20) drawLine(wh.copy(alpha = .1f), Offset(i * u * 8, 0f), Offset(i * u * 8 + h, h), u * 2.5f)
        6 -> for (l in 0 until 3) {
            val y0 = h * (.68f + l * .09f)
            drawPath(Path().apply {
                moveTo(0f, y0); cubicTo(w * .25f, y0 - h * .1f, w * .5f, y0 + h * .08f, w, y0 - h * .04f)
                lineTo(w, h); lineTo(0f, h); close()
            }, wh.copy(alpha = .12f + l * .06f))
        }
        7 -> listOf(Color(0xFF22D3EE) to Offset(.2f, .2f), Color(0xFFA855F7) to Offset(.8f, .4f), Color(0xFFF472B6) to Offset(.4f, .9f)).forEach { (c, p) ->
            val ce = Offset(p.x * w, p.y * h)
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = .5f), Color.Transparent), ce, w * .6f), w * .6f, ce)
        }
        8 -> for (k in 0 until 70) drawCircle(wh.copy(alpha = .3f + .6f * rnd(k * 11)), u * (.2f + .5f * rnd(k * 5 + 3)), Offset(rnd(k * 3) * w, rnd(k * 7 + 1) * h))
        9 -> { val r = u * 7f
            for (i in 0 until 9) for (j in 0 until 12) {
                val cx = i * r * 1.75f + if (j % 2 == 0) 0f else r * .87f; val cy = j * r * 1.5f
                drawPath(Path().apply {
                    for (a in 0 until 6) {
                        val an = (60 * a + 30) * 0.0174533f
                        val px = cx + r * kotlin.math.cos(an); val py = cy + r * kotlin.math.sin(an)
                        if (a == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }, wh.copy(alpha = .2f), style = Stroke(u * .4f))
            }
        }
        10 -> for (i in 0 until 8) for (j in 0 until 10) {
            val c = Offset((i + .5f) * w / 8, (j + .5f) * h / 10); val l = u * 2f
            drawLine(Color(0xFF0D9488).copy(alpha = .3f), Offset(c.x - l, c.y), Offset(c.x + l, c.y), u * .8f)
            drawLine(Color(0xFF0D9488).copy(alpha = .3f), Offset(c.x, c.y - l), Offset(c.x, c.y + l), u * .8f)
        }
        11 -> {
            for (k in 1..13) drawLine(Color(0xFF60A5FA).copy(alpha = .35f), Offset(0f, k * h / 14), Offset(w, k * h / 14), u * .35f)
            drawLine(Color(0xFFF87171).copy(alpha = .5f), Offset(w * .14f, 0f), Offset(w * .14f, h), u * .4f)
        }
        12 -> for (k in 0 until 5) {
            val cx = rnd(k * 5) * w; val cy = rnd(k * 3 + 1) * h * .7f
            drawCircle(wh.copy(alpha = .8f), u * 7, Offset(cx, cy))
            drawCircle(wh.copy(alpha = .8f), u * 6, Offset(cx + u * 7, cy + u * 2))
            drawCircle(wh.copy(alpha = .8f), u * 5, Offset(cx - u * 7, cy + u * 2))
        }
        13 -> listOf(0xFF86EFAC, 0xFF4ADE80, 0xFF16A34A).forEachIndexed { l, col ->
            val y0 = h * (.66f + l * .1f)
            drawPath(Path().apply {
                moveTo(0f, y0); cubicTo(w * .3f, y0 - h * .12f, w * .6f, y0 + h * .1f, w, y0 - h * .05f)
                lineTo(w, h); lineTo(0f, h); close()
            }, Color(col))
        }
        14 -> {
            for (k in 0 until 10) { val bh = h * (.15f + .25f * rnd(k)); drawRect(Color.Black.copy(alpha = .28f), Offset(k * w / 10, h * .7f - bh), Size(w / 10 * .9f, bh)) }
            drawRect(Color(0xFF0B0B0F), Offset(0f, h * .7f), Size(w, h * .3f))
            for (i in 0 until 8) drawRect(Color(0xFFFACC15), Offset(i * w / 8 + u, h * .85f), Size(w / 16, u * 1.2f))
        }
        15 -> for (k in 1..9) drawLine(wh.copy(alpha = .6f), Offset(u * 3, k * h / 10), Offset(w - u * 3, k * h / 10), u * .6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(u * 3, u * 2)))
        16 -> {
            drawRect(Color(0xFFB45309), style = Stroke(u * 3))
            for (k in 0 until 4) drawLine(wh.copy(alpha = .35f), Offset(w * .1f, h * (.2f + .2f * k)), Offset(w * (.5f + .35f * rnd(k)), h * (.2f + .2f * k) + u), u * .6f)
        }
    }
}

private fun artOf(theme: Int, j: Int) = Arts.indexOfFirst { it.theme == theme } + j
private fun themed(name: String, theme: Int, j: Int, label: String, bgs: Int, tc: Long = 0xFFFFFFFF) = Template(
    name, Color.Black, listOf(
        Layer(0, Kind.ART, Color.White, cx = .5f, cy = .4f, size = .58f, icon = artOf(theme, j)),
        Layer(0, Kind.TEXT, Color(tc), text = label, cx = .5f, cy = .85f, size = minOf(.62f, .8f / (label.length * .245f)))
    ), bgs
)

val Templates: List<Template> by lazy {
    listOf(
        themed("Haker", 0, 0, "HAKER", 9), themed("Programmist", 1, 0, "KOD", 27), themed("Geýmer", 2, 0, "GEÝMER", 11),
        themed("Dogtar", 3, 0, "DOGTAR", 8, 0xFF0F172A), themed("Mugallym", 4, 0, "MUGALLYM", 17), themed("Şahyr", 5, 0, "ŞAHYR", 28),
        themed("Talyp", 6, 0, "TALYP", 13, 0xFF1F2937), themed("Çopan", 7, 0, "ÇOPAN", 3, 0xFF14532D), themed("Taksi", 8, 0, "TAKSI", 15),
        themed("Uçujy", 9, 0, "UÇUJY", 14, 0xFF0C4A6E), themed("Tikinçi", 10, 1, "TIKINÇI", 16), themed("Mobil", 11, 0, "MOBIL", 12)
    ) + BaseTemplates
}

// ---------- Model we çyzgy ----------
enum class Kind { TEXT, CIRCLE, SQUARE, ROUND, TRI, ICON, ART, IMAGE }

data class Layer(
    val id: Int, val kind: Kind, val color: Color, val text: String = "",
    val cx: Float = .5f, val cy: Float = .5f, val size: Float = .4f, val rot: Float = 0f,
    val icon: Int = 0, val font: Int = 0,
    val color2: Color? = null, val shadow: Boolean = false, val opacity: Float = 1f,
    val hidden: Boolean = false, val locked: Boolean = false,
    val strokeColor: Color? = null, val strokeWidth: Float = 0f, val assetPath: String = "", val assetAspect: Float = 1f,
    val textSpacing: Float = 0f, val textWeight: Int = 900, val italic: Boolean = false, val allCaps: Boolean = false, val multiline: Boolean = false, val underline: Boolean = false, val vertical: Boolean = false,
    val textBg: Color? = null, val textBgX: Float = 1.16f, val textBgY: Float = 1.16f,
    val textAlign: Int = 1, val depth: Float = 0f,
    val scaleX: Float = 1f, val scaleY: Float = 1f, val curve: Float = 0f,
    val gradientAngle: Float = 45f, val depthColor: Color = Color(0xFF34205F),
    val depthAngle: Float = 45f, val outlineStyle: Int = 0
)

/** Removes a near-uniform background connected to the image corners. */
private fun makeBackgroundTransparent(sourcePath: String, context: Context): String? {
    return try {
        val src = BitmapFactory.decodeFile(sourcePath) ?: return null
        val w = src.width; val h = src.height
        if (w < 2 || h < 2) { src.recycle(); return null }
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val seen = BooleanArray(pixels.size)
        val queue = IntArray(pixels.size)
        val corners = intArrayOf(0, w - 1, (h - 1) * w, h * w - 1)
        val tolerance = 58
        for (seedIndex in corners.distinct()) {
            val seed = pixels[seedIndex]
            val sr = android.graphics.Color.red(seed)
            val sg = android.graphics.Color.green(seed)
            val sb = android.graphics.Color.blue(seed)
            fun matches(color: Int): Boolean {
                val dr = android.graphics.Color.red(color) - sr
                val dg = android.graphics.Color.green(color) - sg
                val db = android.graphics.Color.blue(color) - sb
                return dr * dr + dg * dg + db * db <= tolerance * tolerance * 3
            }
            var head = 0; var tail = 0
            if (!seen[seedIndex] && matches(pixels[seedIndex])) {
                seen[seedIndex] = true; queue[tail++] = seedIndex
            }
            while (head < tail) {
                val at = queue[head++]
                pixels[at] = pixels[at] and 0x00FFFFFF
                val x = at % w; val y = at / w
                val neighbors = intArrayOf(if (x > 0) at - 1 else -1, if (x + 1 < w) at + 1 else -1,
                    if (y > 0) at - w else -1, if (y + 1 < h) at + w else -1)
                for (n in neighbors) if (n >= 0 && !seen[n] && matches(pixels[n])) {
                    seen[n] = true; queue[tail++] = n
                }
            }
        }
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(pixels, 0, w, 0, 0, w, h)
        val outDir = File(context.filesDir, "imported").apply { mkdirs() }
        val outFile = File(outDir, "cutout_${System.currentTimeMillis()}.png")
        val ok = outFile.outputStream().use { result.compress(Bitmap.CompressFormat.PNG, 100, it) }
        src.recycle(); result.recycle()
        if (ok) outFile.absolutePath else null
    } catch (_: Exception) { null }
}

private val importedImageCache = ConcurrentHashMap<String, ImageBitmap>()
private fun importedImage(path: String): ImageBitmap? {
    if (path.isBlank()) return null
    return importedImageCache[path] ?: try {
        BitmapFactory.decodeFile(path)?.asImageBitmap()?.also { importedImageCache[path] = it }
    } catch (_: Exception) { null }
}

fun DrawScope.render(layers: List<Layer>, bg: Color, tm: TextMeasurer, bgs: Int = -1, includeBackground: Boolean = true) {
    if (includeBackground) {
        drawRect(bg)
        if (bgs in Backs.indices) drawBack(Backs[bgs])
    }
    for (l in layers) {
        if (l.hidden) continue
        val c = Offset(l.cx * size.width, l.cy * size.height)
        val s = l.size * size.width
        val h = Offset(s / 2, s / 2)
        fun fill(o: Offset, shadow: Boolean) {
            val c2 = l.color2
            val b: Brush = if (shadow) SolidColor(Color.Black)
            else if (c2 != null) { val rad = Math.toRadians(l.gradientAngle.toDouble()); val dx = kotlin.math.cos(rad).toFloat() * s / 2f; val dy = kotlin.math.sin(rad).toFloat() * s / 2f; Brush.linearGradient(listOf(l.color, c2), c + Offset(-dx, -dy) + o, c + Offset(dx, dy) + o) }
            else SolidColor(l.color)
            val a = if (shadow) .35f * l.opacity else l.opacity
            val ct = c + o
            when (l.kind) {
                Kind.CIRCLE -> drawCircle(b, s / 2, ct, alpha = a)
                Kind.SQUARE -> drawRect(b, ct - h, Size(s, s), alpha = a)
                Kind.ROUND -> drawRoundRect(b, ct - h, Size(s, s), CornerRadius(s / 4), alpha = a)
                Kind.TRI -> drawPath(Path().apply {
                    moveTo(ct.x, ct.y - h.y); lineTo(ct.x + h.x, ct.y + h.y)
                    lineTo(ct.x - h.x, ct.y + h.y); close()
                }, b, alpha = a)
                Kind.ICON -> {
                    val p = Path().apply { addPath(IconPaths[l.icon % IconPaths.size]) }
                    val m = Matrix()
                    m.translate(ct.x - h.x, ct.y - h.y)
                    m.scale(s / 100f, s / 100f)
                    p.transform(m)
                    drawPath(p, b, alpha = a)
                }
                Kind.ART -> drawArt(Arts[l.icon % Arts.size], ct, s, a, if (shadow) Color.Black else null)
                Kind.IMAGE -> importedImage(l.assetPath)?.let { image ->
                    val aspect = l.assetAspect.coerceIn(.1f, 10f)
                    val iw = if (aspect >= 1f) s else s * aspect
                    val ih = if (aspect >= 1f) s / aspect else s
                    drawImage(image, dstOffset = IntOffset((ct.x - iw / 2).toInt(), (ct.y - ih / 2).toInt()),
                        dstSize = IntSize(iw.toInt().coerceAtLeast(1), ih.toInt().coerceAtLeast(1)), alpha = a)
                }
                Kind.TEXT -> {
                    val upperText = if (l.allCaps) l.text.uppercase() else l.text
                    val displayText = if (l.vertical) upperText.toList().joinToString("\n") else upperText
                    val textStyle = TextStyle(
                        brush = b, alpha = a, fontSize = (s * 0.35f).toSp(),
                        fontWeight = FontWeight(l.textWeight.coerceIn(100, 900)),
                        fontStyle = if (l.italic) FontStyle.Italic else FontStyle.Normal,
                        letterSpacing = l.textSpacing.sp,
                        textDecoration = if (l.underline) TextDecoration.Underline else TextDecoration.None,
                        textAlign = listOf(TextAlign.Start, TextAlign.Center, TextAlign.End)[l.textAlign.coerceIn(0, 2)],
                        lineHeight = (s * .42f).toSp(),
                        fontFamily = Fonts[l.font % Fonts.size]
                    )
                    val r = tm.measure(
                        AnnotatedString(displayText), textStyle,
                        softWrap = l.multiline, maxLines = if (l.multiline) 5 else 1
                    )
                    val top = ct - Offset(r.size.width / 2f, r.size.height / 2f)
                    l.textBg?.let { bgColor ->
                        val padX = (s * (l.textBgX - 1f) / 2f).coerceAtLeast(0f)
                        val padY = (s * (l.textBgY - 1f) / 2f).coerceAtLeast(0f)
                        drawRoundRect(bgColor, topLeft = top - Offset(padX, padY),
                            size = Size(r.size.width + padX * 2f, r.size.height + padY * 2f),
                            cornerRadius = CornerRadius((s * .06f).coerceAtLeast(4f)), alpha = l.opacity)
                    }
                    // Tekst üçin aýratyn kölege we 3D çuňluk effekti.
                    if (l.shadow || l.depth > 0f) {
                        val steps = if (l.depth > 0f) l.depth.toInt().coerceIn(1, 12) else 1
                        for (step in steps downTo 1) {
                            val rad = Math.toRadians(l.depthAngle.toDouble())
                            val off = if (l.depth > 0f) step * (s * .006f) else s * .035f
                            val depthOffset = Offset(kotlin.math.cos(rad).toFloat() * off, kotlin.math.sin(rad).toFloat() * off)
                            val shade = tm.measure(AnnotatedString(displayText), textStyle.copy(brush = null).copy(
                                color = (if (l.depth > 0f) l.depthColor else Color.Black).copy(alpha = if (l.depth > 0f) .92f else .42f),
                                drawStyle = androidx.compose.ui.graphics.drawscope.Fill
                            ), softWrap = l.multiline, maxLines = if (l.multiline) 5 else 1)
                            drawText(shade, topLeft = top + depthOffset)
                        }
                    }
                    if (l.strokeColor != null && l.strokeWidth > 0f) {
                        if (l.outlineStyle == 1) {
                            val glow = tm.measure(AnnotatedString(displayText), textStyle.copy(brush = null).copy(color = l.strokeColor.copy(alpha = .30f), drawStyle = Stroke(width = l.strokeWidth * size.width / 1024f * 2.8f)), softWrap = l.multiline, maxLines = if (l.multiline) 5 else 1)
                            drawText(glow, topLeft = top)
                        }
                        val outline = tm.measure(
                            AnnotatedString(displayText),
                            textStyle.copy(brush = null).copy(color = l.strokeColor,
                                drawStyle = Stroke(width = l.strokeWidth * size.width / 1024f)),
                            softWrap = l.multiline || l.vertical, maxLines = if (l.multiline || l.vertical) 20 else 1
                        )
                        drawText(outline, topLeft = top)
                    }
                    if (l.curve == 0f || displayText.length < 2) {
                        drawText(r, topLeft = top)
                    } else {
                        val glyphs = displayText.map { ch -> tm.measure(AnnotatedString(ch.toString()), textStyle) }
                        val totalWidth = glyphs.sumOf { it.size.width }.toFloat()
                        var cursorX = ct.x - totalWidth / 2f
                        val mid = (glyphs.size - 1) / 2f
                        val curvePx = l.curve * size.width / 1024f
                        glyphs.forEachIndexed { index, glyph ->
                            val gw = glyph.size.width.toFloat()
                            val norm = if (mid == 0f) 0f else (index - mid) / mid
                            val yOff = -curvePx * (1f - norm * norm)
                            val tangent = Math.toDegrees(kotlin.math.atan2((-2f * curvePx * norm / (totalWidth.coerceAtLeast(1f))).toDouble(), 1.0)).toFloat()
                            val pivot = Offset(cursorX + gw / 2f, ct.y + yOff)
                            rotate(tangent, pivot) { drawText(glyph, topLeft = Offset(cursorX, ct.y - glyph.size.height / 2f + yOff)) }
                            cursorX += gw
                        }
                    }
                }
            }
        }
        rotate(l.rot, c) {
            scale(l.scaleX.coerceIn(.2f, 4f), l.scaleY.coerceIn(.2f, 4f), pivot = c) {
            if (l.shadow) fill(Offset(s * .04f, s * .04f), true)
            fill(Offset.Zero, false)
            if (l.kind != Kind.TEXT && l.strokeColor != null && l.strokeWidth > 0f) {
                val sw = l.strokeWidth * size.width / 1024f
                when (l.kind) {
                    Kind.CIRCLE -> drawCircle(l.strokeColor, s / 2, c, style = Stroke(sw), alpha = l.opacity)
                    Kind.SQUARE -> drawRect(l.strokeColor, c - h, Size(s, s), style = Stroke(sw), alpha = l.opacity)
                    Kind.ROUND -> drawRoundRect(l.strokeColor, c - h, Size(s, s), CornerRadius(s / 4), style = Stroke(sw), alpha = l.opacity)
                    Kind.TRI -> drawPath(Path().apply { moveTo(c.x, c.y - h.y); lineTo(c.x + h.x, c.y + h.y); lineTo(c.x - h.x, c.y + h.y); close() }, l.strokeColor, style = Stroke(sw), alpha = l.opacity)
                    else -> Unit
                }
            }
            }
        }
    }
}

private fun hex(c: Color) = "#%06X".format(c.toArgb() and 0xFFFFFF)
private fun parseHexColor(raw: String): Color? = try {
    val value = raw.trim().removePrefix("#")
    if (value.length != 6 && value.length != 8) null
    else Color(android.graphics.Color.parseColor("#${value}"))
} catch (_: Exception) { null }
private val SvgFonts = listOf("sans-serif", "sans-serif", "serif", "monospace", "cursive")
private fun esc(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

fun toSvg(layers: List<Layer>, bg: Color, bgs: Int = -1, canvasW: Int = 1024, canvasH: Int = 1024): String {
    val w = canvasW.toFloat()
    val h = canvasH.toFloat()
    val sb = StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"$canvasW\" height=\"$canvasH\" viewBox=\"0 0 $canvasW $canvasH\">")
    if (bgs in Backs.indices) {
        val bc = Backs[bgs].cols
        sb.append("<defs><linearGradient id=\"bgg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">")
        bc.forEachIndexed { i, c -> sb.append("<stop offset=\"${i / (bc.size - 1f)}\" stop-color=\"${hex(Color(c))}\"/>") }
        sb.append("</linearGradient></defs><rect width=\"$canvasW\" height=\"$canvasH\" fill=\"url(#bgg)\"/>")
    } else if (bg.alpha > 0f) sb.append("<rect width=\"$canvasW\" height=\"$canvasH\" fill=\"${hex(bg)}\"/>")
    for (l in layers) {
        if (l.hidden) continue
        val cx = l.cx * w; val cy = l.cy * h; val s = l.size * w
        val x0 = cx - s / 2; val y0 = cy - s / 2
        if (l.kind == Kind.ART) Arts[l.icon % Arts.size].parts.forEachIndexed { k, q ->
            sb.append("<defs><linearGradient id=\"a${l.id}_$k\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\"><stop offset=\"0\" stop-color=\"${hex(Color(q.a))}\"/><stop offset=\"1\" stop-color=\"${hex(Color(q.b))}\"/></linearGradient></defs>")
        }
        val c2 = l.color2
        val fill = if (c2 != null) {
            val gr = Math.toRadians(l.gradientAngle.toDouble())
            val gx = kotlin.math.cos(gr) * s / 2.0; val gy = kotlin.math.sin(gr) * s / 2.0
            sb.append("<defs><linearGradient id=\"g${l.id}\" gradientUnits=\"userSpaceOnUse\" x1=\"${cx-gx}\" y1=\"${cy-gy}\" x2=\"${cx+gx}\" y2=\"${cy+gy}\">")
            sb.append("<stop offset=\"0\" stop-color=\"${hex(l.color)}\"/><stop offset=\"1\" stop-color=\"${hex(c2)}\"/></linearGradient></defs>")
            "url(#g${l.id})"
        } else hex(l.color)
        fun shape(f: String, o: Float, op: Float): String {
            val stroke = if (l.strokeColor != null && l.strokeWidth > 0f) " stroke=\"${hex(l.strokeColor)}\" stroke-width=\"${l.strokeWidth}\" stroke-linejoin=\"round\"" else ""
            val a = "fill=\"$f\" fill-opacity=\"$op\"$stroke"
            val x = x0 + o; val y = y0 + o
            return when (l.kind) {
                Kind.CIRCLE -> "<circle cx=\"${cx + o}\" cy=\"${cy + o}\" r=\"${s / 2}\" $a/>"
                Kind.SQUARE -> "<rect x=\"$x\" y=\"$y\" width=\"$s\" height=\"$s\" $a/>"
                Kind.ROUND -> "<rect x=\"$x\" y=\"$y\" width=\"$s\" height=\"$s\" rx=\"${s / 4}\" $a/>"
                Kind.TRI -> "<path d=\"M${cx + o} $y L${x + s} ${y + s} L$x ${y + s} Z\" $a/>"
                Kind.ICON -> "<path d=\"${IconData[l.icon % IconData.size]}\" transform=\"translate($x $y) scale(${s / 100f})\" $a/>"
                Kind.ART -> Arts[l.icon % Arts.size].parts.mapIndexed { k, q ->
                    val ff = if (f.startsWith("#")) f else "url(#a${l.id}_$k)"
                    "<path d=\"${q.d}\" transform=\"translate($x $y) scale(${s / 100f})\" fill=\"$ff\" fill-opacity=\"$op\"/>"
                }.joinToString("")
                Kind.IMAGE -> try {
                    val bytes = File(l.assetPath).takeIf { it.isFile }?.readBytes()
                    val aspect = l.assetAspect.coerceIn(.1f, 10f)
                    val iw = if (aspect >= 1f) s else s * aspect
                    val ih = if (aspect >= 1f) s / aspect else s
                    if (bytes == null) "" else "<image x=\"${cx - iw / 2}\" y=\"${cy - ih / 2}\" width=\"$iw\" height=\"$ih\" opacity=\"$op\" href=\"data:image/png;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}\"/>"
                } catch (_: Exception) { "" }
                Kind.TEXT -> {
                    val txt = if (l.allCaps) l.text.uppercase() else l.text
                    val rendered = if (l.vertical) txt.toList().joinToString("\n") else txt
                    val style = if (l.italic) "font-style=\"italic\"" else ""
                    val deco = if (l.underline) "text-decoration=\"underline\"" else ""
                    val anchor = listOf("start", "middle", "end")[l.textAlign.coerceIn(0, 2)]
                    val shadow = if (l.shadow || l.depth > 0f) "filter=\"drop-shadow(2px 3px 2px #00000088)\"" else ""
                    val textAttrs = "font-size=\"${s * .35f}\" font-weight=\"${l.textWeight.coerceIn(100, 900)}\" letter-spacing=\"${l.textSpacing}\" font-family=\"${SvgFonts[l.font % 5]}\" $style $deco $shadow paint-order=\"stroke fill\" $a"
                    if (l.curve != 0f) {
                        val bend = l.curve * 2f
                        "<defs><path id=\"curve${l.id}\" d=\"M$x0 $cy Q$cx ${cy-bend} ${x0+s} $cy\"/></defs><text $textAttrs text-anchor=\"middle\"><textPath href=\"#curve${l.id}\" startOffset=\"50%\">${esc(rendered)}</textPath></text>"
                    } else "<text x=\"${cx + o}\" y=\"${cy + o}\" text-anchor=\"$anchor\" dominant-baseline=\"central\" $textAttrs>${esc(rendered)}</text>"
                }
            }
        }
        sb.append("<g transform=\"translate($cx $cy) rotate(${l.rot}) scale(${l.scaleX} ${l.scaleY}) translate(${-cx} ${-cy})\">")
        if (l.shadow && l.kind != Kind.IMAGE) sb.append(shape("#000000", s * .04f, .35f * l.opacity))
        sb.append(shape(fill, 0f, l.opacity)).append("</g>")
    }
    return sb.append("</svg>").toString()
}

fun exportSvg(ctx: Context, svg: String): Boolean {
    val v = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, "logo_${System.currentTimeMillis()}.svg")
        put(MediaStore.Downloads.MIME_TYPE, "image/svg+xml")
        put(MediaStore.Downloads.RELATIVE_PATH, "Download/LogoMaker")
    }
    return try {
        val u = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: return false
        val out = ctx.contentResolver.openOutputStream(u) ?: run { ctx.contentResolver.delete(u, null, null); return false }
        out.use { it.write(svg.toByteArray()) }
        true
    } catch (_: Exception) { false }
}

fun export(ctx: Context, layers: List<Layer>, bg: Color, tm: TextMeasurer, d: Density, bgs: Int = -1, pxW: Int = 2048, pxH: Int = 2048, transparent: Boolean = false): Boolean {
    return try {
        val bmp = ImageBitmap(pxW, pxH)
        CanvasDrawScope().draw(d, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(bmp), Size(pxW.toFloat(), pxH.toFloat())) {
            render(layers, bg, tm, bgs, includeBackground = !transparent)
        }
        val v = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "logo_${pxW}x${pxH}_${System.currentTimeMillis()}${if (transparent) "_transparent" else ""}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LogoMaker")
        }
        val u = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return false
        val out = ctx.contentResolver.openOutputStream(u) ?: run { ctx.contentResolver.delete(u, null, null); return false }
        val ok = out.use { bmp.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (!ok) ctx.contentResolver.delete(u, null, null)
        ok
    } catch (_: Exception) { false }
}

private val Palette = listOf(
    0xFF111111, 0xFFFFFFFF, 0xFFFF4D6D, 0xFFFF9F1C, 0xFFFFD60A,
    0xFF2EC4B6, 0xFF3A86FF, 0xFF8338EC, 0xFFFB5607, 0xFF06D6A0
).map { Color(it) }

private val FontNames = listOf(
    "Standart", "Sans", "Sans ýeňil", "Sans inçe", "Sans giň", "Sans dar",
    "Sans orta", "Sans goýy", "Sans gara", "Tegelek", "Serif", "Serif goýy",
    "Mono", "Cursive", "Casual", "Fantasy", "Small Caps", "Sans condensed"
)
private val FontFamilies = listOf(
    "sans-serif", "sans-serif", "sans-serif-light", "sans-serif-thin",
    "sans-serif-condensed", "sans-serif-condensed-light", "sans-serif-medium",
    "sans-serif-black", "sans-serif-black", "sans-serif-rounded", "serif",
    "serif", "monospace", "cursive", "casual", "fantasy",
    "sans-serif-smallcaps", "sans-serif-condensed-medium"
)
val Fonts = FontFamilies.map { FontFamily(android.graphics.Typeface.create(it, android.graphics.Typeface.NORMAL)) }

val IconNames = listOf("Ýyldyz", "Ýürek", "Ýyldyrym", "Göwher", "Galkan", "Aý", "Täç", "Ýaprak", "Öý", "Ot")
private val IconData = listOf(
    "M50 5 L61 38 L96 38 L68 59 L79 93 L50 72 L21 93 L32 59 L4 38 L39 38 Z",
    "M50 90 C10 60 5 35 25 20 C38 10 50 22 50 30 C50 22 62 10 75 20 C95 35 90 60 50 90 Z",
    "M58 4 L20 55 L45 55 L38 96 L80 40 L54 40 Z",
    "M50 5 L92 38 L50 95 L8 38 Z",
    "M50 5 L88 18 L88 50 C88 72 70 88 50 96 C30 88 12 72 12 50 L12 18 Z",
    "M65 8 C30 12 15 40 25 68 C35 92 65 98 90 80 C60 80 45 55 55 30 C58 22 62 14 65 8 Z",
    "M8 75 L12 28 L35 52 L50 20 L65 52 L88 28 L92 75 Z",
    "M15 85 C10 40 40 10 90 10 C90 60 60 90 15 85 Z",
    "M50 8 L94 48 L82 48 L82 90 L58 90 L58 62 L42 62 L42 90 L18 90 L18 48 L6 48 Z",
    "M50 4 C58 28 80 38 80 62 C80 82 66 96 50 96 C34 96 20 82 20 62 C20 48 30 40 36 30 C38 42 44 44 46 40 C50 30 46 18 50 4 Z"
)
val IconPaths: List<Path> by lazy { IconData.map { PathParser().parsePathString(it).toPath() } }

class Template(val name: String, val bg: Color, val layers: List<Layer>, val bgs: Int = -1)

private fun L(k: Kind, c: Long, x: Float, y: Float, sz: Float, t: String = "", i: Int = 0) =
    Layer(0, k, Color(c), t, x, y, sz, 0f, i)

private val BaseTemplates = listOf(
    Template("Kafe", Color(0xFFFFF3E0), listOf(
        L(Kind.CIRCLE, 0xFF6D4C41, .5f, .42f, .62f), L(Kind.ICON, 0xFFFFFFFF, .5f, .4f, .3f, i = 7),
        L(Kind.TEXT, 0xFF3E2723, .5f, .85f, .5f, "KAFE"))),
    Template("Sport", Color(0xFF111111), listOf(
        L(Kind.ICON, 0xFFFFD60A, .5f, .38f, .5f, i = 2), L(Kind.TEXT, 0xFFFFFFFF, .5f, .78f, .6f, "SPORT"))),
    Template("Tehnologiýa", Color.White, listOf(
        L(Kind.ROUND, 0xFF3A86FF, .5f, .4f, .55f), L(Kind.ICON, 0xFFFFFFFF, .5f, .4f, .3f, i = 3),
        L(Kind.TEXT, 0xFF111111, .5f, .82f, .5f, "TECH"))),
    Template("Gaming", Color(0xFF1A0B4D), listOf(
        L(Kind.ICON, 0xFF8338EC, .5f, .42f, .6f, i = 4), L(Kind.ICON, 0xFFFFD60A, .5f, .42f, .26f, i = 0),
        L(Kind.TEXT, 0xFFFF4D6D, .5f, .84f, .5f, "GAME"))),
    Template("Emläk", Color(0xFFE8FBF8), listOf(
        L(Kind.ICON, 0xFF2EC4B6, .5f, .4f, .5f, i = 8), L(Kind.TEXT, 0xFF111111, .5f, .8f, .5f, "EMLÄK")))
)

// Undo/Redo ähli redaktirleme ýagdaýyny, şol sanda fony hem saklaýar.
private data class EditorSnapshot(val layers: List<Layer>, val bg: Color, val bgs: Int, val canvasW: Int, val canvasH: Int)

@Composable
private fun SoftIconButton(onClick: () -> Unit, enabled: Boolean, icon: String, contentDescription: String) {
    Surface(
        modifier = Modifier.padding(horizontal = 3.dp).size(36.dp).soft(50.dp, 8.dp).clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = if (enabled) Color(0xFF211A34) else Color(0xFF171321),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (enabled) Color(0xFF594477) else Color(0xFF30283C))
    ) {
        Box(contentAlignment = Alignment.Center) {
            EditorGlyph(icon, if (enabled) Color(0xFFD8C8FF) else Color(0xFF6D657C), Modifier.size(18.dp))
        }
    }
}

@Composable
private fun EditorGlyph(name: String, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val st = Stroke(width = (w * .105f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(tint, Offset(w*x1,h*y1), Offset(w*x2,h*y2), strokeWidth = st.width, cap = st.cap)
        when (name) {
            "undo" -> { line(.34f,.25f,.12f,.48f); line(.12f,.48f,.34f,.70f); drawArc(tint, 205f, 245f, false, Offset(w*.12f,h*.18f), Size(w*.76f,h*.68f), style=st) }
            "redo" -> { line(.66f,.25f,.88f,.48f); line(.88f,.48f,.66f,.70f); drawArc(tint, -65f, 245f, false, Offset(w*.12f,h*.18f), Size(w*.76f,h*.68f), style=st) }
            "download" -> { line(.5f,.08f,.5f,.62f); line(.28f,.42f,.5f,.64f); line(.5f,.64f,.72f,.42f); line(.18f,.78f,.82f,.78f) }
            "crop" -> { line(.2f,.08f,.2f,.8f); line(.2f,.8f,.9f,.8f); line(.08f,.2f,.8f,.2f); line(.8f,.2f,.8f,.92f) }
            "chevron-down" -> { line(.2f,.35f,.5f,.65f); line(.5f,.65f,.8f,.35f) }
        }
    }
}

// ---------- Logo Maker sahypasy ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Maker(initTpl: Int, projId: String?, onBack: () -> Unit) {
    val pl = LocalPal.current
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val tm = rememberTextMeasurer()
    val d = LocalDensity.current
    val pid = remember { projId ?: System.currentTimeMillis().toString() }
    val loaded = remember { projId?.let { Store.load(ctx, it) } }
    val layers = remember {
        mutableStateListOf<Layer>().apply {
            if (loaded != null) addAll(loaded.layers) else if (initTpl >= 0) addAll(Templates[initTpl].layers.mapIndexed { i, l -> l.copy(id = i + 1) })
        }
    }
    val hist = remember { mutableStateListOf<EditorSnapshot>() }
    val future = remember { mutableStateListOf<EditorSnapshot>() }
    var bg by remember { mutableStateOf(loaded?.bg ?: if (initTpl >= 0) Templates[initTpl].bg else Color.White) }
    var bgs by remember { mutableIntStateOf(loaded?.bgs ?: if (initTpl >= 0) Templates[initTpl].bgs else -1) }
    var canvasW by rememberSaveable { mutableIntStateOf(loaded?.canvasW ?: 1080) }
    var canvasH by rememberSaveable { mutableIntStateOf(loaded?.canvasH ?: 1080) }
    var sizeDialog by remember { mutableStateOf(false) }
    var customW by rememberSaveable { mutableStateOf((loaded?.canvasW ?: 1080).toString()) }
    var customH by rememberSaveable { mutableStateOf((loaded?.canvasH ?: 1080).toString()) }
    var cat by remember { mutableIntStateOf(0) }
    var sel by remember { mutableStateOf<Int?>(null) }
    var next by remember { mutableIntStateOf((layers.maxOfOrNull { it.id } ?: 0) + 1) }
    var tab by remember { mutableIntStateOf(if (initTpl >= 0 || loaded != null) 1 else 0) }
    var toolsOpen by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }
    var exp by remember { mutableStateOf(false) }
    var tgt by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("LOGO") }
    var opacityChanging by remember { mutableStateOf(false) }
    var editingTextId by remember { mutableIntStateOf(-1) }
    var hexInput by remember { mutableStateOf("#8338EC") }
    var strokeHex by remember { mutableStateOf("#FFFFFF") }
    var textHex by remember { mutableStateOf("#111111") }
    var textBgHex by remember { mutableStateOf("#211A35") }
    var textGradientHex by remember { mutableStateOf("#FF4D8D") }
    var textStrokeHex by remember { mutableStateOf("#FFFFFF") }
    var textToolPage by rememberSaveable { mutableIntStateOf(0) }
    var textSizeInput by rememberSaveable { mutableStateOf("48") }
    var textWidthInput by rememberSaveable { mutableStateOf("100") }
    var textHeightInput by rememberSaveable { mutableStateOf("100") }
    var textXInput by rememberSaveable { mutableStateOf("50") }
    var textYInput by rememberSaveable { mutableStateOf("50") }
    var lockTextAspect by rememberSaveable { mutableStateOf(true) }
    fun snapshot() = EditorSnapshot(layers.toList(), bg, bgs, canvasW, canvasH)
    fun restore(state: EditorSnapshot) {
        layers.clear(); layers.addAll(state.layers)
        bg = state.bg; bgs = state.bgs; canvasW = state.canvasW; canvasH = state.canvasH
    }
    fun snap() {
        hist.add(snapshot())
        if (hist.size > 50) hist.removeAt(0)
        future.clear()
    }
    fun undo() {
        if (hist.isNotEmpty()) { future.add(snapshot()); restore(hist.removeAt(hist.lastIndex)); sel = null }
    }
    fun redo() {
        if (future.isNotEmpty()) { hist.add(snapshot()); restore(future.removeAt(future.lastIndex)); sel = null }
    }
    fun add(make: (Int) -> Layer) { snap(); val l = make(next++); layers.add(l); sel = l.id }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val bitmap = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                if (bitmap == null) throw IllegalArgumentException("Surat açylmady")
                val maxSide = 2048
                val scale = minOf(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height))
                val finalBitmap = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true) else bitmap
                val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
                val folder = File(ctx.filesDir, "imported").apply { mkdirs() }
                val imageFile = File(folder, "image_${System.currentTimeMillis()}.png")
                val saved = imageFile.outputStream().use { out -> finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
                if (finalBitmap !== bitmap) finalBitmap.recycle()
                bitmap.recycle()
                if (!saved) throw IllegalStateException("Surat ýazylmady")
                add { id -> Layer(id, Kind.IMAGE, Color.White, size = .55f, assetPath = imageFile.absolutePath, assetAspect = aspect) }
                Toast.makeText(ctx, "Surat dizaýna goşuldy", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(ctx, "Suraty goşup bolmady", Toast.LENGTH_SHORT).show()
            }
        }
    }
    fun upd(f: (Layer) -> Layer) {
        val i = layers.indexOfFirst { it.id == sel }
        if (i >= 0) layers[i] = f(layers[i])
    }
    fun move(dir: Int) {
        val i = layers.indexOfFirst { it.id == sel }
        val j = i + dir
        if (i >= 0 && j in layers.indices) { snap(); val l = layers.removeAt(i); layers.add(j, l) }
    }
    val cur = layers.firstOrNull { it.id == sel }
    LaunchedEffect(cur?.id) {
        cur?.takeIf { it.kind == Kind.TEXT }?.let {
            textSizeInput = (it.size * 358f).toInt().toString()
            textWidthInput = (it.scaleX * 100f).toInt().toString()
            textHeightInput = (it.scaleY * 100f).toInt().toString()
            textXInput = (it.cx * 100f).toInt().toString()
            textYInput = (it.cy * 100f).toInt().toString()
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { listOf(layers.toList(), bg, bgs, canvasW, canvasH) }.drop(1).collectLatest { state ->
            delay(500)
            @Suppress("UNCHECKED_CAST")
            Store.save(ctx, pid, state[0] as List<Layer>, state[1] as Color, state[2] as Int, state[3] as Int, state[4] as Int)
        }
    }
    DisposableEffect(Unit) { onDispose { Store.save(ctx, pid, layers.toList(), bg, bgs, canvasW, canvasH) } }

    fun exportCurrent(multiplier: Float = 1f, transparent: Boolean = false): Boolean {
        val factor = minOf(multiplier, 4096f / maxOf(canvasW, canvasH).toFloat())
        val outW = (canvasW * factor).toInt().coerceAtLeast(64)
        val outH = (canvasH * factor).toInt().coerceAtLeast(64)
        return export(ctx, layers.toList(), bg, tm, d, bgs, outW, outH, transparent)
    }

    Scaffold(
        containerColor = Color(0xFF090711),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("LOGO STUDIO", fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 2.sp, color = Color.White)
                        Text("PRO EDITOR  •  AUTO SAVE", fontWeight = FontWeight.Bold, fontSize = 8.sp, letterSpacing = 1.4.sp, color = Color(0xFFB69DFF))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Canvas(Modifier.size(16.dp)) {
                            val u = size.width
                            drawLine(cs.onSurface, Offset(u * .7f, u * .08f), Offset(u * .25f, u * .5f), strokeWidth = 5f, cap = StrokeCap.Round)
                            drawLine(cs.onSurface, Offset(u * .25f, u * .5f), Offset(u * .7f, u * .92f), strokeWidth = 5f, cap = StrokeCap.Round)
                        }
                    }
                },
                actions = {
                    Box(Modifier.padding(end = 8.dp)) {
                        Surface(
                            modifier = Modifier.soft(14.dp, 9.dp).clickable { exp = true },
                            shape = RoundedCornerShape(14.dp), color = Color(0xFF8F68E8),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBDA7FF))
                        ) {
                            Row(Modifier.padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EditorGlyph("download", Color.White, Modifier.size(17.dp))
                                Text("EKSPORT", fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = Color.White)
                            }
                        }
                        DropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                            DropdownMenuItem(text = { Text("PNG — adaty ölçeg (${canvasW}×${canvasH})") }, onClick = {
                                exp = false
                                val ok = exportCurrent(1f)
                                Toast.makeText(ctx, if (ok) "PNG ${canvasW}×${canvasH} saklandy" else "Eksport şowsuz boldy", Toast.LENGTH_SHORT).show()
                            })
                            DropdownMenuItem(text = { Text("PNG — 2× HD") }, onClick = {
                                exp = false
                                val ok = exportCurrent(2f)
                                Toast.makeText(ctx, if (ok) "PNG HD ölçegde saklandy" else "Eksport şowsuz boldy", Toast.LENGTH_SHORT).show()
                            })
                            DropdownMenuItem(text = { Text("PNG — 4× (iň köp 4096 px)") }, onClick = {
                                exp = false
                                val ok = exportCurrent(4f)
                                Toast.makeText(ctx, if (ok) "PNG ýokary ölçegde saklandy" else "Eksport şowsuz boldy", Toast.LENGTH_SHORT).show()
                            })
                            DropdownMenuItem(text = { Text("PNG — dury fon (transparent)") }, onClick = {
                                exp = false
                                val ok = exportCurrent(1f, transparent = true)
                                Toast.makeText(ctx, if (ok) "Dury PNG 2048px saklandy" else "Eksport şowsuz boldy", Toast.LENGTH_SHORT).show()
                            })
                            DropdownMenuItem(text = { Text("SVG (wektor)") }, onClick = {
                                exp = false
                                val ok = exportSvg(ctx, toSvg(layers.toList(), bg, bgs, canvasW, canvasH))
                                Toast.makeText(ctx, if (ok) "Saklandy: Download/LogoMaker" else "Ýalňyşlyk", Toast.LENGTH_SHORT).show()
                            })
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF100D1B))
            )
        },
        bottomBar = {
            Column {
                if (toolsOpen) {
                if (cur != null) Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(onClick = { snap(); layers.removeAll { it.id == cur.id }; sel = null }, label = { Text("Poz") })
                    AssistChip(onClick = {
                        add { id -> cur.copy(id = id, cx = (cur.cx + .05f).coerceAtMost(1f), cy = (cur.cy + .05f).coerceAtMost(1f)) }
                    }, label = { Text("Köpelt") })
                    AssistChip(onClick = { move(1) }, label = { Text("Ýokary") })
                    AssistChip(onClick = { move(-1) }, label = { Text("Aşak") })
                    AssistChip(onClick = { snap(); upd { it.copy(locked = !it.locked) } }, label = { Text(if (cur.locked) "Gulpy aç" else "Gulpla") })
                    AssistChip(onClick = { snap(); upd { it.copy(hidden = !it.hidden) } }, label = { Text(if (cur.hidden) "Görkez" else "Gizle") })
                    if (cur.kind == Kind.TEXT) {
                        AssistChip(onClick = { input = cur.text; editingTextId = cur.id; ask = true }, label = { Text("Teksti üýtget") })
                        AssistChip(onClick = { snap(); upd { it.copy(font = (it.font + 1) % Fonts.size) } }, label = { Text("Şrift") })
                    }
                }
                Surface(
                    Modifier.fillMaxWidth(), color = Color(0xFF171326), tonalElevation = 8.dp,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                ) {
                    Column(Modifier.padding(top = 14.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(TabNames[tab], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 18.dp))
                        Box(Modifier.heightIn(min = 104.dp, max = 330.dp).fillMaxWidth()) {
                            val pad = PaddingValues(horizontal = 16.dp)
                            val gap = Arrangement.spacedBy(12.dp)
                            when (tab) {
                                0 -> LazyRow(contentPadding = pad, horizontalArrangement = gap) {
                                    items(Templates.size) { i ->
                                        TplCard(Templates[i], tm, 92.dp) {
                                            snap(); layers.clear()
                                            var n = next
                                            Templates[i].layers.forEach { layers.add(it.copy(id = n++)) }
                                            next = n; bg = Templates[i].bg; bgs = Templates[i].bgs; sel = null
                                        }
                                    }
                                }
                                1 -> Column(Modifier.padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    val textLayer = cur?.takeIf { it.kind == Kind.TEXT }
                                    Button(onClick = { ask = true; editingTextId = -1 }, modifier = Modifier.fillMaxWidth().height(44.dp)) { Text("+ Tekst goş", fontWeight = FontWeight.Bold) }
                                    Text("PRO TEXT STUDIO", color = pl.pri, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("Şrift", "Reňk", "Ölçeg", "Effekt", "Transform", "Fon").forEachIndexed { i, label ->
                                            FilterChip(selected = textToolPage == i, onClick = { textToolPage = i }, label = { Text(label) })
                                        }
                                    }
                                    if (textLayer == null) {
                                        Text("Sazlamalary açmak üçin tekst elementini saýla ýa-da täze tekst goş.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                    } else when (textToolPage) {
                                        0 -> {
                                            Text("Taýýar tekst stilleri", style = MaterialTheme.typography.labelMedium)
                                            val textPresets = listOf(
                                                Triple("Neon", Color(0xFFFF4D8D), Color(0xFF8338EC)),
                                                Triple("Altyn", Color(0xFFFFD166), Color(0xFFB7791F)),
                                                Triple("Arassa", Color.White, Color(0xFFB8C5D6)),
                                                Triple("Otly", Color(0xFFFF6B35), Color(0xFFFFD166)),
                                                Triple("Gök", Color(0xFF48CAE4), Color(0xFF4361EE))
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                items(textPresets.size) { i -> val pr = textPresets[i]; AssistChip(onClick = { snap(); upd { it.copy(color = pr.second, color2 = pr.third, textWeight = 900, shadow = true, strokeColor = Color(0xFF171326), strokeWidth = 2f, depth = 2f) } }, label = { Text(pr.first) }) }
                                            }
                                            Text("Şrift maşgalasy", style = MaterialTheme.typography.labelMedium)
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                items(Fonts.size) { i -> Tile(FontNames[i], { snap(); upd { it.copy(font = i) } }) { Text("Aa Ää Ňň", fontFamily = Fonts[i], fontSize = 17.sp, color = pl.pri) } }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                FilterChip(selected = textLayer.textWeight >= 700, onClick = { snap(); upd { it.copy(textWeight = if (it.textWeight >= 700) 400 else 900) } }, label = { Text("Bold") })
                                                FilterChip(selected = textLayer.italic, onClick = { snap(); upd { it.copy(italic = !it.italic) } }, label = { Text("Italic") })
                                                FilterChip(selected = textLayer.underline, onClick = { snap(); upd { it.copy(underline = !it.underline) } }, label = { Text("Underline") })
                                                FilterChip(selected = textLayer.allCaps, onClick = { snap(); upd { it.copy(allCaps = !it.allCaps) } }, label = { Text("ABC") })
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Çep", "Orta", "Sag").forEachIndexed { i, label -> FilterChip(selected = textLayer.textAlign == i, onClick = { snap(); upd { it.copy(textAlign = i) } }, label = { Text(label) }) } }
                                            Text("Harp aralygy: ${"%.1f".format(textLayer.textSpacing)}")
                                            Slider(value = textLayer.textSpacing, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(textSpacing = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = -2f..12f)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                FilterChip(selected = textLayer.multiline, onClick = { snap(); upd { it.copy(multiline = !it.multiline) } }, label = { Text("Köp setir") })
                                                FilterChip(selected = textLayer.vertical, onClick = { snap(); upd { it.copy(vertical = !it.vertical) } }, label = { Text("Dikligine") })
                                            }
                                        }
                                        1 -> {
                                            Text("Reňk tekeri", style = MaterialTheme.typography.labelMedium)
                                            Canvas(Modifier.fillMaxWidth().height(190.dp).pointerInput(textLayer.id) {
                                                detectTapGestures { pt ->
                                                    val cx = size.width / 2f; val cy = size.height / 2f
                                                    val dx = pt.x - cx; val dy = pt.y - cy
                                                    val radius = (hypot(dx, dy) / (minOf(cx, cy) * .88f)).coerceIn(0f, 1f)
                                                    val hue = ((Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())) + 360.0) % 360.0).toFloat()
                                                    val chosen = Color.hsv(hue, radius.coerceAtLeast(.12f), 1f)
                                                    snap(); upd { it.copy(color = chosen, color2 = null) }; textHex = hex(chosen)
                                                }
                                            }) {
                                                val radius = minOf(size.width, size.height) * .43f
                                                drawCircle(Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)), radius, center)
                                                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .95f), Color.Transparent), center, radius), radius)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(Modifier.size(30.dp).clip(CircleShape).background(textLayer.color))
                                                OutlinedTextField(value = textHex, onValueChange = { textHex = it.take(9) }, label = { Text("HEX reňk") }, singleLine = true, modifier = Modifier.weight(1f))
                                                Button(onClick = { parseHexColor(textHex)?.let { c -> snap(); upd { it.copy(color = c, color2 = null) } } ?: Toast.makeText(ctx, "HEX nädogry", Toast.LENGTH_SHORT).show() }) { Text("Goý") }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.White, Color.Black).forEach { c -> Box(Modifier.size(27.dp).clip(CircleShape).background(c).border(1.dp, Color.Gray, CircleShape).clickable { snap(); upd { it.copy(color = c, color2 = null) }; textHex = hex(c) }) } }
                                            Text("Gradient", style = MaterialTheme.typography.labelMedium)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedTextField(value = textGradientHex, onValueChange = { textGradientHex = it.take(9) }, label = { Text("Ikinji reňk") }, modifier = Modifier.weight(1f), singleLine = true)
                                                Button(onClick = { parseHexColor(textGradientHex)?.let { c -> snap(); upd { it.copy(color2 = c) } } ?: Toast.makeText(ctx, "HEX nädogry", Toast.LENGTH_SHORT).show() }) { Text("Goý") }
                                            }
                                            Text("Gradient ugry: ${textLayer.gradientAngle.toInt()}°")
                                            Slider(value = textLayer.gradientAngle, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(gradientAngle = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = 0f..360f)
                                        }
                                        2 -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Tekst ölçegi", modifier = Modifier.weight(1f))
                                                OutlinedTextField(value = textSizeInput, onValueChange = { textSizeInput = it.filter(Char::isDigit).take(4) }, modifier = Modifier.width(88.dp), singleLine = true, label = { Text("Size") })
                                                TextButton(onClick = { val n = textSizeInput.toFloatOrNull(); if (n != null) { snap(); upd { it.copy(size = (n / 358f).coerceIn(.08f, 1.5f)) } } }) { Text("Goý") }
                                            }
                                            Text("Giňlik: ${(textLayer.scaleX * 100).toInt()}%")
                                            Slider(value = textLayer.scaleX, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { if (lockTextAspect) it.copy(scaleX = v, scaleY = v) else it.copy(scaleX = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = .2f..3f)
                                            Text("Beýiklik: ${(textLayer.scaleY * 100).toInt()}%")
                                            Slider(value = textLayer.scaleY, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { if (lockTextAspect) it.copy(scaleX = v, scaleY = v) else it.copy(scaleY = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = .2f..3f)
                                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedTextField(value = textWidthInput, onValueChange = { textWidthInput = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), label = { Text("Ini %") }, singleLine = true)
                                                OutlinedTextField(value = textHeightInput, onValueChange = { textHeightInput = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), label = { Text("Beýiklik %") }, singleLine = true)
                                                Button(onClick = { val w = textWidthInput.toFloatOrNull(); val h = textHeightInput.toFloatOrNull(); if (w != null && h != null) { snap(); upd { if (lockTextAspect) it.copy(scaleX = (w/100f).coerceIn(.2f,3f), scaleY = (w/100f).coerceIn(.2f,3f)) else it.copy(scaleX = (w/100f).coerceIn(.2f,3f), scaleY = (h/100f).coerceIn(.2f,3f)) } } }) { Text("Goý") }
                                            }
                                            Text("Harp aralygy: ${textLayer.textSpacing}")
                                            Text("Ölçeg proporsiýasy: giňlik we beýiklik aýratyn dolandyrylýar")
                                        }
                                        3 -> {
                                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                FilterChip(selected = textLayer.shadow, onClick = { snap(); upd { it.copy(shadow = !it.shadow) } }, label = { Text("Kölege") })
                                                FilterChip(selected = textLayer.depth > 0f, onClick = { snap(); upd { it.copy(depth = if (it.depth > 0f) 0f else 4f) } }, label = { Text("3D") })
                                            }
                                            Text("3D çuňlugy: ${textLayer.depth.toInt()}")
                                            Slider(value = textLayer.depth, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(depth = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = 0f..16f)
                                            Text("3D material reňki")
                                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf(Color(0xFF34205F), Color(0xFFB7791F), Color(0xFF607D8B), Color.Black, Color(0xFF8A2BE2)).forEach { c -> Box(Modifier.size(28.dp).clip(CircleShape).background(c).clickable { snap(); upd { it.copy(depthColor = c) } }) } }
                                            Text("3D ugruny sazla: ${textLayer.depthAngle.toInt()}°")
                                            Slider(value = textLayer.depthAngle, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(depthAngle = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = 0f..360f)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedTextField(value = textStrokeHex, onValueChange = { textStrokeHex = it.take(9) }, label = { Text("Outline HEX") }, modifier = Modifier.weight(1f), singleLine = true)
                                                Button(onClick = { parseHexColor(textStrokeHex)?.let { c -> snap(); upd { it.copy(strokeColor = c, strokeWidth = it.strokeWidth.coerceAtLeast(2f)) } } ?: Toast.makeText(ctx, "HEX nädogry", Toast.LENGTH_SHORT).show() }) { Text("Goý") }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Adaty", "Glow", "Galyň").forEachIndexed { i, label -> FilterChip(selected = textLayer.outlineStyle == i, onClick = { snap(); upd { it.copy(outlineStyle = i, strokeWidth = if (i == 2) 5f else it.strokeWidth.coerceAtLeast(2f)) } }, label = { Text(label) }) } }
                                            Text("Outline galyňlygy: ${textLayer.strokeWidth.toInt()}")
                                            Slider(value = textLayer.strokeWidth, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(strokeWidth = v, strokeColor = it.strokeColor ?: Color.White) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = 0f..14f)
                                            Text("Durulyk: ${(textLayer.opacity * 100).toInt()}%")
                                            Slider(value = textLayer.opacity, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(opacity = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = .1f..1f)
                                        }
                                        4 -> {
                                            Text("Aýlanma: ${textLayer.rot.toInt()}°")
                                            Slider(value = textLayer.rot, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(rot = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = -180f..180f)
                                            Text("Egri tekst: ${textLayer.curve.toInt()}")
                                            Slider(value = textLayer.curve, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(curve = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = -100f..100f)
                                            FilterChip(selected = lockTextAspect, onClick = { lockTextAspect = !lockTextAspect; if (lockTextAspect) { snap(); upd { it.copy(scaleY = it.scaleX) } } }, label = { Text(if (lockTextAspect) "Proporsiýa gulply" else "Proporsiýa erkin") })
                                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                OutlinedTextField(value = textXInput, onValueChange = { textXInput = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), label = { Text("X %") }, singleLine = true)
                                                OutlinedTextField(value = textYInput, onValueChange = { textYInput = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), label = { Text("Y %") }, singleLine = true)
                                                Button(onClick = { val x = textXInput.toFloatOrNull(); val y = textYInput.toFloatOrNull(); if (x != null && y != null) { snap(); upd { it.copy(cx = (x / 100f).coerceIn(-.5f, 1.5f), cy = (y / 100f).coerceIn(-.5f, 1.5f)) } } }) { Text("Goý") }
                                            }
                                            Text("Dört burçdan ulaltmak we aýlamak: kanwada saýlanan elementiň tutawajyny süýşür.")
                                        }
                                        5 -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Tekst fony", modifier = Modifier.weight(1f))
                                                FilterChip(selected = textLayer.textBg != null, onClick = { snap(); upd { it.copy(textBg = if (it.textBg == null) Color(0xFF211A35) else null) } }, label = { Text(if (textLayer.textBg == null) "Goş" else "Aýyr") })
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Palette.take(8).forEach { c -> Box(Modifier.size(27.dp).clip(CircleShape).background(c).clickable { snap(); upd { it.copy(textBg = c) } }) } }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedTextField(value = textBgHex, onValueChange = { textBgHex = it.take(9) }, label = { Text("Fon HEX") }, modifier = Modifier.weight(1f), singleLine = true)
                                                Button(onClick = { parseHexColor(textBgHex)?.let { c -> snap(); upd { it.copy(textBg = c) } } ?: Toast.makeText(ctx, "HEX nädogry", Toast.LENGTH_SHORT).show() }) { Text("Goý") }
                                            }
                                            Text("Fon ini: ${(textLayer.textBgX * 100).toInt()}%")
                                            Slider(value = textLayer.textBgX, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(textBgX = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = 1f..2.5f)
                                            Text("Fon beýikligi: ${(textLayer.textBgY * 100).toInt()}%")
                                            Slider(value = textLayer.textBgY, onValueChange = { v -> if (!opacityChanging) { snap(); opacityChanging = true }; upd { it.copy(textBgY = v) } }, onValueChangeFinished = { opacityChanging = false }, valueRange = 1f..2.5f)
                                        }
                                    }
                                }
                                2 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = { imagePicker.launch(arrayOf("image/png", "image/jpeg", "image/webp")) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                        Text("Galereýadan surat goş", fontWeight = FontWeight.Bold)
                                    }
                                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ThemeNames.forEachIndexed { i, n -> FilterChip(selected = cat == i, onClick = { cat = i }, label = { Text(n) }) }
                                        FilterChip(selected = cat == -1, onClick = { cat = -1 }, label = { Text("Esasy") })
                                    }
                                    LazyRow(contentPadding = pad, horizontalArrangement = gap) {
                                        if (cat == -1) {
                                            val names = listOf("Tegelek", "Inedördül", "Ýumşak", "Üçburç")
                                            val kinds = listOf(Kind.CIRCLE, Kind.SQUARE, Kind.ROUND, Kind.TRI)
                                            items(4) { i ->
                                                Tile(names[i], { add { id -> Layer(id, kinds[i], Violet) } }) {
                                                    Canvas(Modifier.size(30.dp)) {
                                                        val u = size.width
                                                        when (kinds[i]) {
                                                            Kind.CIRCLE -> drawCircle(pl.pri, u / 2)
                                                            Kind.SQUARE -> drawRect(pl.pri, Offset(u * .1f, u * .1f), Size(u * .8f, u * .8f))
                                                            Kind.ROUND -> drawRoundRect(pl.pri, Offset(u * .1f, u * .1f), Size(u * .8f, u * .8f), CornerRadius(u * .25f))
                                                            else -> drawPath(Path().apply { moveTo(u / 2, 0f); lineTo(u, u); lineTo(0f, u); close() }, pl.pri)
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            val list = Arts.withIndex().filter { it.value.theme == cat }
                                            items(list.size) { n ->
                                                val (ai, a) = list[n]
                                                Tile(a.name, { add { id -> Layer(id, Kind.ART, Color.White, icon = ai, size = .5f) } }) {
                                                    Canvas(Modifier.size(44.dp)) { drawArt(a, center, size.width, 1f, null) }
                                                }
                                            }
                                        }
                                    }
                                }
                                3 -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = tgt == 0, onClick = { tgt = 0 }, label = { Text("Element") })
                                        FilterChip(selected = tgt == 1, onClick = { tgt = 1 }, label = { Text("Fon") })
                                        FilterChip(selected = tgt == 2, onClick = { tgt = 2 }, label = { Text("Gradient") })
                                        FilterChip(
                                            selected = bg.alpha == 0f,
                                            onClick = { snap(); bg = if (bg.alpha == 0f) Color.White else Color.Transparent },
                                            label = { Text("Fon ýok") }
                                        )
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                                        items(Palette) { col ->
                                            Box(
                                                Modifier.size(38.dp).shadow(3.dp, CircleShape).clip(CircleShape).background(col)
                                                    .border(2.dp, cs.surface, CircleShape)
                                                    .clickable {
                                                        when (tgt) {
                                                            1 -> { snap(); bg = col; hexInput = hex(col) }
                                                            2 -> { snap(); upd { it.copy(color2 = col) }; hexInput = hex(col) }
                                                            else -> { snap(); upd { it.copy(color = col) }; hexInput = hex(col) }
                                                        }
                                                    }
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = hexInput, onValueChange = { hexInput = it.take(9) },
                                            label = { Text("HEX reňk") }, singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            placeholder = { Text("#RRGGBB") }
                                        )
                                        Button(onClick = {
                                            val parsed = parseHexColor(hexInput)
                                            if (parsed == null) Toast.makeText(ctx, "HEX kody nädogry", Toast.LENGTH_SHORT).show()
                                            else when (tgt) {
                                                1 -> { snap(); bg = parsed }
                                                2 -> { snap(); upd { it.copy(color2 = parsed) } }
                                                else -> { snap(); upd { it.copy(color = parsed) } }
                                            }
                                        }) { Text("Goý") }
                                    }
                                    if (tgt == 1) LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        item { Tile("Ýok", { snap(); bgs = -1 }) { Text("—", color = pl.pri, fontSize = 20.sp) } }
                                        items(Backs.size) { i ->
                                            Tile(Backs[i].name, { snap(); bgs = i }) {
                                                Canvas(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))) { drawBack(Backs[i]) }
                                            }
                                        }
                                    }
                                }
                                5 -> Column(Modifier.padding(horizontal = 16.dp)) {
                                    if (layers.isEmpty()) Text("Entek element ýok. Şekil, tekst ýa-da ikon goş.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    else LazyRow(horizontalArrangement = gap) {
                                        items(layers.size) { n ->
                                            val l = layers[layers.size - 1 - n]
                                            Box(
                                                Modifier.border(2.dp, if (l.id == sel) cs.primary else Color.Transparent, RoundedCornerShape(20.dp))
                                                    .alpha(if (l.hidden) .4f else 1f)
                                            ) {
                                                Tile(lname(l), { sel = l.id }) {
                                                    Canvas(Modifier.size(36.dp)) {
                                                        render(listOf(l.copy(cx = .5f, cy = .5f, rot = 0f, size = .7f, hidden = false)), Color.Transparent, tm)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                else -> Column(Modifier.padding(horizontal = 16.dp)) {
                                    if (cur?.kind == Kind.IMAGE) {
                                        Button(onClick = {
                                            val path = cur.assetPath
                                            val output = makeBackgroundTransparent(path, ctx)
                                            if (output != null) {
                                                snap()
                                                importedImageCache.remove(path)
                                                upd { it.copy(assetPath = output) }
                                                Toast.makeText(ctx, "Suratyň gyralaryndaky meňzeş fon aýryldy", Toast.LENGTH_LONG).show()
                                            } else Toast.makeText(ctx, "Fony aýyrmak başartmady", Toast.LENGTH_SHORT).show()
                                        }, modifier = Modifier.fillMaxWidth()) {
                                            Text("Suratyň fonuny aýyr", fontWeight = FontWeight.Bold)
                                        }
                                        Text("Bellik: bu usul esasan burçlaryndaky birmeňzeş reňkli fonlarda gowy işleýär.",
                                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = cur?.shadow == true,
                                            onClick = { snap(); upd { it.copy(shadow = !it.shadow) } }, label = { Text("Kölege") }
                                        )
                                        FilterChip(
                                            selected = cur?.color2 != null,
                                            onClick = {
                                                val on = cur?.color2 == null
                                                snap(); upd { it.copy(color2 = if (on) Pink else null) }
                                                if (on) { tgt = 2; tab = 3 }
                                            }, label = { Text("Gradient") }
                                        )
                                    }
                                    Text("Kontur (Stroke)", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = strokeHex, onValueChange = { strokeHex = it.take(9) },
                                            label = { Text("Kontur HEX") }, singleLine = true,
                                            modifier = Modifier.weight(1f), placeholder = { Text("#FFFFFF") }
                                        )
                                        Button(enabled = cur != null, onClick = {
                                            val parsed = parseHexColor(strokeHex)
                                            if (parsed == null) Toast.makeText(ctx, "HEX kody nädogry", Toast.LENGTH_SHORT).show()
                                            else { snap(); upd { it.copy(strokeColor = parsed, strokeWidth = if (it.strokeWidth <= 0f) 3f else it.strokeWidth) } }
                                        }) { Text("Goý") }
                                        TextButton(enabled = cur?.strokeColor != null, onClick = { snap(); upd { it.copy(strokeColor = null, strokeWidth = 0f) } }) { Text("Aýyr") }
                                    }
                                    Slider(
                                        value = cur?.strokeWidth ?: 0f,
                                        onValueChange = { v ->
                                            if (!opacityChanging) { snap(); opacityChanging = true }
                                            upd { it.copy(strokeWidth = v) }
                                        },
                                        onValueChangeFinished = { opacityChanging = false },
                                        valueRange = 0f..16f, enabled = cur != null
                                    )
                                    Text("Aýdyňlyk", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                    Slider(
                                        value = cur?.opacity ?: 1f,
                                        onValueChange = { v ->
                                            if (!opacityChanging) { snap(); opacityChanging = true }
                                            upd { it.copy(opacity = v) }
                                        },
                                        onValueChangeFinished = { opacityChanging = false },
                                        valueRange = .1f..1f, enabled = cur != null
                                    )
                                }
                            }
                        }
                    }
                }
                }
                NavigationBar {
                    TabNames.forEachIndexed { i, n ->
                        NavigationBarItem(
                            selected = toolsOpen && tab == i, onClick = {
                                if (toolsOpen && tab == i) toolsOpen = false else { tab = i; toolsOpen = true }
                            },
                            icon = { TabIcon(TabIcons[i], if (toolsOpen && tab == i) cs.onSecondaryContainer else cs.onSurfaceVariant) },
                            label = { Text(n, fontSize = 10.sp, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0D0A17), Color(0xFF171027), Color(0xFF0B0913))))
                .pointerInput(toolsOpen) {
                    if (toolsOpen) awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed && !it.previousPressed }) toolsOpen = false
                        }
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Dizaýnyňy sazla", color = Color(0xFFEDE8FA), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Surface(
                    modifier = Modifier.soft(14.dp, 7.dp).clickable { customW = canvasW.toString(); customH = canvasH.toString(); sizeDialog = true },
                    color = Color(0xFF211A34), shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF7055A6))
                ) {
                    Row(Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EditorGlyph("crop", Color(0xFFC8B7FF), Modifier.size(15.dp))
                        Text("${canvasW} × ${canvasH}", color = Color(0xFFE0D5FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        EditorGlyph("chevron-down", Color(0xFFC8B7FF), Modifier.size(13.dp))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier.padding(18.dp).aspectRatio(canvasW.toFloat() / canvasH.toFloat()).soft(24.dp, 20.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { pt ->
                            toolsOpen = false
                            val hit = layers.lastOrNull {
                                !it.hidden && hypot(it.cx * size.width - pt.x, it.cy * size.height - pt.y) < it.size * size.width * 0.6f
                            }
                            sel = hit?.id
                            if (hit?.kind == Kind.TEXT && !hit.locked) {
                                input = hit.text
                                editingTextId = hit.id
                                ask = true
                            }
                        }
                    }
                    .pointerInput(sel, lockTextAspect) {
                        var corner = 0
                        var rotateGrip = false
                        detectDragGestures(
                            onDragStart = { pt ->
                                val chosen = layers.firstOrNull { it.id == sel }
                                if (chosen != null) {
                                    val cx = chosen.cx * size.width; val cy = chosen.cy * size.height
                                    val half = chosen.size * size.width * .5f
                                    val corners = listOf(Offset(cx-half,cy-half), Offset(cx+half,cy-half), Offset(cx-half,cy+half), Offset(cx+half,cy+half))
                                    corner = corners.indexOfFirst { hypot(it.x-pt.x, it.y-pt.y) < 38f } + 1
                                    rotateGrip = hypot(cx-pt.x, cy-half-48f-pt.y) < 30f
                                }
                            },
                            onDrag = { change, delta ->
                                val chosen = layers.firstOrNull { it.id == sel }
                                if (chosen != null && !chosen.locked) {
                                    when {
                                        rotateGrip -> upd { it.copy(rot = (it.rot + delta.x * .7f).coerceIn(-180f, 180f)) }
                                        corner > 0 -> {
                                            val sx = if (corner == 1 || corner == 3) -1f else 1f
                                            val sy = if (corner == 1 || corner == 2) -1f else 1f
                                            upd { l ->
                                                val dx = (delta.x * sx / size.width * 2f)
                                                val dy = (delta.y * sy / size.height * 2f)
                                                val nx = (l.scaleX + dx).coerceIn(.2f, 3f)
                                                val ny = (l.scaleY + dy).coerceIn(.2f, 3f)
                                                if (l.kind == Kind.TEXT && lockTextAspect) l.copy(scaleX = nx, scaleY = nx) else l.copy(scaleX = nx, scaleY = ny)
                                            }
                                        }
                                        else -> upd { it.copy(cx = (it.cx + delta.x / size.width).coerceIn(-.5f, 1.5f), cy = (it.cy + delta.y / size.height).coerceIn(-.5f, 1.5f)) }
                                    }
                                    change.consume()
                                }
                            }
                        )
                    }
            ) {
                if (bg.alpha == 0f && bgs < 0) {
                    drawRect(Color.White)
                    val t = size.width / 16
                    for (x in 0 until 16) for (y in 0 until 16)
                        if ((x + y) % 2 == 0) drawRect(Color(0xFFDDD6EE), Offset(x * t, y * t), Size(t, t))
                }
                render(layers, bg, tm, bgs)
                layers.firstOrNull { it.id == sel }?.let { l ->
                    drawCircle(
                        Violet, l.size * size.width * .6f, Offset(l.cx * size.width, l.cy * size.height),
                        style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f)))
                    )
                    val half = l.size * size.width * .5f
                    val cx = l.cx * size.width; val cy = l.cy * size.height
                    listOf(Offset(cx-half,cy-half), Offset(cx+half,cy-half), Offset(cx-half,cy+half), Offset(cx+half,cy+half)).forEach { grip ->
                        drawCircle(Color.White, 11f, grip); drawCircle(Violet, 7f, grip)
                    }
                    val rotateHandle = Offset(cx, cy-half-48f)
                    drawLine(Violet, Offset(cx, cy-half), rotateHandle, 3f)
                    drawCircle(Color.White, 12f, rotateHandle); drawCircle(Pink, 7f, rotateHandle)
                }
            }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoftIconButton(onClick = { undo() }, enabled = hist.isNotEmpty(), icon = "undo", contentDescription = "Yza")
                SoftIconButton(onClick = { redo() }, enabled = future.isNotEmpty(), icon = "redo", contentDescription = "Gaýt")
            }
        }
    }

    if (sizeDialog) {
        val presets = listOf(
            Triple("Inedördül post / Profil", 1080, 1080),
            Triple("Instagram Story / Reels", 1080, 1920),
            Triple("Instagram post dik", 1080, 1350),
            Triple("Facebook paýlaşma", 1200, 630),
            Triple("YouTube thumbnail", 1280, 720),
            Triple("YouTube kanal banner", 2560, 1440),
            Triple("YouTube Shorts", 1080, 1920),
            Triple("Telefon wallpaper", 1440, 3200),
            Triple("HD ekran", 1920, 1080),
            Triple("Full HD dik", 1080, 1920),
            Triple("A4 dik", 2480, 3508),
            Triple("A4 kese", 3508, 2480),
            Triple("Pinterest pin", 1000, 1500),
            Triple("WhatsApp status", 1080, 1920),
            Triple("Cover / Landscape", 1600, 900)
        )
        AlertDialog(
            onDismissRequest = { sizeDialog = false },
            title = { Text("Suratyň ölçegini saýla") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    presets.forEach { preset ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (canvasW != preset.second || canvasH != preset.third) snap()
                                canvasW = preset.second; canvasH = preset.third
                                customW = canvasW.toString(); customH = canvasH.toString()
                                sizeDialog = false
                            },
                            color = if (canvasW == preset.second && canvasH == preset.third) Color(0xFF3B2A5D) else Color(0xFF211A34),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF493768))
                        ) {
                            Row(Modifier.padding(11.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(preset.first, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("${preset.second} × ${preset.third}", fontSize = 10.sp, color = Color(0xFFC8B7FF))
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFF493768), modifier = Modifier.padding(vertical = 5.dp))
                    Text("Öz ölçegiňi giriz (px)", fontWeight = FontWeight.Bold, color = Color(0xFFE7DFFF))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(customW, { customW = it.filter(Char::isDigit).take(4) }, modifier = Modifier.weight(1f), label = { Text("Ini") }, singleLine = true)
                        OutlinedTextField(customH, { customH = it.filter(Char::isDigit).take(4) }, modifier = Modifier.weight(1f), label = { Text("Boýy") }, singleLine = true)
                    }
                    Text("64–4096 px aralygynda ölçeg giriz.", color = Color(0xFFAAA2C5), fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val w = customW.toIntOrNull(); val h = customH.toIntOrNull()
                    if (w != null && h != null && w in 64..4096 && h in 64..4096) {
                        if (canvasW != w || canvasH != h) snap()
                        canvasW = w; canvasH = h; sizeDialog = false
                    } else Toast.makeText(ctx, "64–4096 aralygynda dogry ölçeg giriz", Toast.LENGTH_SHORT).show()
                }) { Text("Ölçegi ulan") }
            },
            dismissButton = { TextButton(onClick = { sizeDialog = false }) { Text("Ýap") } }
        )
    }

    if (ask) AlertDialog(
        onDismissRequest = { ask = false; editingTextId = -1 },
        title = { Text(if (editingTextId >= 0) "Teksti redaktirle" else "Tekst goş") },
        text = { OutlinedTextField(input, { input = it }, singleLine = false, minLines = 1, maxLines = 5) },
        confirmButton = {
            TextButton(onClick = {
                ask = false
                if (input.isNotBlank()) {
                    if (editingTextId >= 0) {
                        snap()
                        val idx = layers.indexOfFirst { it.id == editingTextId }
                        if (idx >= 0) layers[idx] = layers[idx].copy(text = input)
                        sel = editingTextId
                    } else add { id -> Layer(id, Kind.TEXT, Color(0xFF111111), input, size = .5f) }
                }
                editingTextId = -1
            }) { Text("Goş") }
        },
        dismissButton = { TextButton(onClick = { ask = false; editingTextId = -1 }) { Text("Ýatyr") } }
    )
}

// ---------- Taslamalar kitaphanasy ----------
@Composable
fun Library(onOpen: (String) -> Unit, onNew: () -> Unit, onBack: () -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val tm = rememberTextMeasurer()
    var projs by remember { mutableStateOf(Store.list(ctx)) }
    var del by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(p.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(42.dp).soft(21.dp, 4.dp).background(p.surf).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(16.dp)) {
                    val u = size.width
                    drawLine(p.text, Offset(u * .7f, u * .08f), Offset(u * .25f, u * .5f), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(p.text, Offset(u * .25f, u * .5f), Offset(u * .7f, u * .92f), strokeWidth = 5f, cap = StrokeCap.Round)
                }
            }
            Column(Modifier.weight(1f)) {
                Text("Taslamalarym", fontSize = 20.sp, fontWeight = FontWeight.Black, color = p.text)
                Text("${projs.size} sany logo, telefonda saklanýar", fontSize = 11.sp, color = p.sub)
            }
            Box(Modifier.clip(CircleShape).background(Grad).clickable(onClick = onNew).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Text("Täze", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
            }
        }
        if (projs.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Canvas(Modifier.size(96.dp)) {
                        val u = size.width
                        drawCircle(Violet.copy(alpha = .85f), u * .28f, Offset(u * .62f, u * .3f))
                        drawRoundRect(Pink.copy(alpha = .9f), Offset(u * .12f, u * .5f), Size(u * .42f, u * .42f), CornerRadius(u * .12f))
                    }
                    Text("Entek taslama ýok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.text)
                    Text("Logo döretseň, ol şu ýerde awtomatiki saklanýar.", fontSize = 13.sp, color = p.sub, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.clip(CircleShape).background(p.pri).clickable(onClick = onNew).padding(horizontal = 32.dp, vertical = 14.dp)) {
                        Text("DÖRET", color = p.onPri, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    }
                }
            }
        } else LazyVerticalGrid(
            GridCells.Fixed(2), Modifier.weight(1f), contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            gridItems(projs, key = { it.id }) { pr ->
                Column {
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1f).soft(22.dp, 8.dp).clickable { onOpen(pr.id) }) {
                        if (pr.bg.alpha == 0f && pr.bgs < 0) drawRect(Color(0xFFEDE8FA))
                        render(pr.layers, pr.bg, tm, pr.bgs)
                    }
                    Row(Modifier.padding(top = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            java.text.SimpleDateFormat("dd.MM HH:mm", java.util.Locale.getDefault()).format(java.util.Date(pr.time)),
                            fontSize = 12.sp, color = p.sub, modifier = Modifier.weight(1f)
                        )
                        MiniChip("Poz") { del = pr.id }
                    }
                }
            }
        }
    }
    del?.let { id ->
        AlertDialog(
            onDismissRequest = { del = null },
            title = { Text("Taslamany poz?") },
            text = { Text("Bu logo hemişelik pozular.") },
            confirmButton = { TextButton(onClick = { Store.delete(ctx, id); projs = Store.list(ctx); del = null }) { Text("Poz") } },
            dismissButton = { TextButton(onClick = { del = null }) { Text("Ýatyr") } }
        )
    }
}
