package org.santaops.wishintake

/** Evaluates `[[gift:G-xxx priority:n]]` markers written inside letter text. Kept for 2025 letters. */
object LegacyDirectives {
    private val marker = Regex("\\[\\[gift:(G-\\d{3}) priority:(\\d)]]")
    fun from(letters: List<Letter>): List<WishItem> =
        letters.flatMap { l -> marker.findAll(l.body).map { WishItem(l.letterId, it.groupValues[1], it.groupValues[2].toInt(), 1) } }
}
