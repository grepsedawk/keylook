package io.github.grepsedawk.keylook.demo

import com.google.gson.Gson
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

private const val OUT_WIDTH = 640
private const val FPS = 20
private const val FADE_FRAMES = 5
private const val KEY = 30
private const val GAP = 5
private const val UNIT = KEY + GAP
private const val PAD = 9
private const val MARGIN = 12

private val accent = Color(0xFF, 0xC8, 0x57)
private val idleFill = Color(255, 255, 255, 46)
private val idleBorder = Color(255, 255, 255, 120)
private val panel = Color(12, 14, 20, 150)

private data class Cap(val label: String, val x: Double, val y: Int, val width: Double = 1.0)

private val layout = listOf(
    Cap("U", 0.75, 0), Cap("I", 1.75, 0),
    Cap("H", 0.0, 1), Cap("J", 1.0, 1), Cap("K", 2.0, 1), Cap("L", 3.0, 1),
    Cap("Shift", 0.0, 2, 1.9), Cap("C", 2.0, 2),
)

private val hints = mapOf(
    "Keylook" to "aim without a mouse",
    "Turn" to "hold H / L",
    "Precision" to "hold C + H / L",
    "Snap to compass" to "Shift + H / L",
    "Snap up/down" to "Shift + J / K",
    "Attack" to "hold U",
    "Use" to "Shift + H, then I",
)

fun main(args: Array<String>) {
    val (framesDir, compositedDir, gif) = args.map(::File)
    val frames = Gson().fromJson(File(framesDir, "manifest.json").readText(), Array<Frame>::class.java)
    compositedDir.deleteRecursively()
    compositedDir.mkdirs()

    val lastHeld = mutableMapOf<String, Int>()
    frames.forEachIndexed { index, frame ->
        frame.keys.forEach { lastHeld[it] = index }
        val source = ImageIO.read(File(framesDir, frame.file))
        val height = source.height * OUT_WIDTH / source.width
        val image = BufferedImage(OUT_WIDTH, height, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.drawImage(source, 0, 0, OUT_WIDTH, height, null)
        drawKeyboard(g, height) { key -> lastHeld[key]?.let { glow(index - it) } ?: 0.0 }
        drawCaption(g, height, frame.caption)
        g.dispose()
        ImageIO.write(image, "png", File(compositedDir, "%04d.png".format(index)))
    }

    gif.parentFile.mkdirs()
    val ffmpeg = System.getenv("FFMPEG") ?: "ffmpeg"
    val process = ProcessBuilder(
        ffmpeg, "-y", "-loglevel", "error",
        "-framerate", "$FPS", "-i", File(compositedDir, "%04d.png").path,
        "-vf", "split[a][b];[a]palettegen=max_colors=128:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=5:diff_mode=rectangle",
        "-loop", "0", gif.path,
    ).inheritIO().start()
    check(process.waitFor() == 0) { "ffmpeg failed" }
    println("Wrote ${gif.path}: ${frames.size} frames, ${gif.length() / 1024} KiB")
}

private fun glow(framesSinceHeld: Int): Double = when {
    framesSinceHeld <= 0 -> 1.0
    framesSinceHeld > FADE_FRAMES -> 0.0
    else -> 1.0 - framesSinceHeld.toDouble() / (FADE_FRAMES + 1)
}

private fun drawKeyboard(g: Graphics2D, height: Int, glowOf: (String) -> Double) {
    val width = 4 * UNIT - GAP + 2 * PAD
    val panelHeight = 3 * UNIT - GAP + 2 * PAD
    val left = OUT_WIDTH - MARGIN - width
    val top = height - MARGIN - panelHeight
    g.color = panel
    g.fill(RoundRectangle2D.Double(left.toDouble(), top.toDouble(), width.toDouble(), panelHeight.toDouble(), 14.0, 14.0))

    g.stroke = BasicStroke(1.4f)
    for (cap in layout) {
        val x = left + PAD + cap.x * UNIT
        val y = top + PAD + cap.y * UNIT
        val w = cap.width * UNIT - GAP
        val shape = RoundRectangle2D.Double(x, y.toDouble(), w, KEY.toDouble(), 8.0, 8.0)
        val glow = glowOf(cap.label)
        g.color = blend(idleFill, accent, glow)
        g.fill(shape)
        g.color = blend(idleBorder, accent, glow)
        g.draw(shape)
        g.font = Font(Font.SANS_SERIF, Font.BOLD, if (cap.label.length > 1) 12 else 15)
        g.color = blend(Color.WHITE, Color(24, 24, 24), glow)
        val metrics = g.fontMetrics
        val textX = x + (w - metrics.stringWidth(cap.label)) / 2
        val textY = y + (KEY - metrics.height) / 2 + metrics.ascent
        g.drawString(cap.label, textX.toFloat(), textY.toFloat())
    }
}

private fun drawCaption(g: Graphics2D, height: Int, caption: String) {
    val title = Font(Font.SANS_SERIF, Font.BOLD, 20)
    val hint = Font(Font.SANS_SERIF, Font.PLAIN, 13)
    val hintText = hints[caption].orEmpty()
    val titleWidth = g.getFontMetrics(title).stringWidth(caption)
    val hintWidth = g.getFontMetrics(hint).stringWidth(hintText)
    val boxWidth = maxOf(titleWidth, hintWidth) + 24
    val boxHeight = 52
    val left = MARGIN
    val top = height - MARGIN - boxHeight
    g.color = panel
    g.fill(RoundRectangle2D.Double(left.toDouble(), top.toDouble(), boxWidth.toDouble(), boxHeight.toDouble(), 14.0, 14.0))
    g.color = Color.WHITE
    g.font = title
    g.drawString(caption, left + 12, top + 24)
    g.color = Color(255, 255, 255, 200)
    g.font = hint
    g.drawString(hintText, left + 12, top + 42)
}

private fun blend(from: Color, to: Color, amount: Double): Color {
    fun mix(a: Int, b: Int) = (a + (b - a) * amount).toInt().coerceIn(0, 255)
    return Color(mix(from.red, to.red), mix(from.green, to.green), mix(from.blue, to.blue), mix(from.alpha, to.alpha))
}
