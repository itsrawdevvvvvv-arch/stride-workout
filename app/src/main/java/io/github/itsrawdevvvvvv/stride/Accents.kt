package io.github.itsrawdevvvvvv.stride

object Accents {
    val names = arrayOf("Mauve", "Sage", "Sky", "Amber", "Rose")
    val colors = intArrayOf(
        0xFFD8B9C4.toInt(),
        0xFFAFC6AF.toInt(),
        0xFFA9C3DA.toInt(),
        0xFFE0BC8C.toInt(),
        0xFFE3A8B2.toInt()
    )

    fun color(i: Int): Int = colors[i.coerceIn(0, colors.size - 1)]
    fun soft(i: Int): Int {
        val c = color(i)
        return (c and 0x00FFFFFF) or 0x33000000
    }
}
