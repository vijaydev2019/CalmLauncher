package com.calm.launcher.domain.usecase

import java.text.Normalizer

private class Scored<T>(val item: T, val score: Int, val label: String)

/**
 * In-memory, offline fuzzy index. Built once per catalog change; searching never touches the system.
 *
 * Ranking tiers (highest first): exact, prefix, word-prefix, multi-word prefix, initials,
 * substring, keywords, subsequence ("ytb" -> YouTube), typo-tolerant (edit distance), extra text.
 */
class SearchIndex<T>(
    items: List<T>,
    label: (T) -> String,
    extra: (T) -> String = { "" },
    private val extraIsKeywords: Boolean = false,
) {
    private class Row<T>(
        val item: T,
        val label: String,
        val compact: String,
        val tokens: List<String>,
        val initials: String,
        val extra: String,
        val extraTokens: List<String>,
    )

    private val rows: List<Row<T>> = items.map { item ->
        val l = normalize(label(item))
        val tokens = l.split(' ').filter { it.isNotEmpty() }
        val e = normalize(extra(item))
        Row(
            item = item,
            label = l,
            compact = l.replace(" ", ""),
            tokens = tokens,
            initials = tokens.map { it.first() }.joinToString(""),
            extra = e,
            extraTokens = if (extraIsKeywords) e.split(' ').filter { it.isNotEmpty() } else emptyList(),
        )
    }

    fun search(query: String, limit: Int = 30, boost: (T) -> Int = { 0 }): List<T> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        val qTokens = q.split(' ')
        val qc = q.replace(" ", "")
        return rows.mapNotNull { row ->
            val s = score(row, q, qTokens, qc)
            if (s <= 0) null else Scored(row.item, s + boost(row.item).coerceIn(0, 40), row.label)
        }
            .sortedWith(compareByDescending<Scored<T>> { it.score }.thenBy { it.label })
            .take(limit)
            .map { it.item }
    }

    private fun score(row: Row<T>, q: String, qTokens: List<String>, qc: String): Int {
        val l = row.label
        if (l == q) return 1000
        if (l.startsWith(q)) return 900 - (l.length - q.length).coerceAtMost(50)
        if (row.tokens.any { it.startsWith(q) }) return 800
        if (qc.length >= 2 && row.initials.startsWith(qc)) return 750
        if (qTokens.size > 1 && qTokens.all { qt -> row.tokens.any { it.startsWith(qt) } }) return 700
        if (q.length >= 2 && l.contains(q)) return 600
        if (row.extraTokens.any { it.startsWith(q) }) return 350
        if (qc.length >= 2 && row.tokens.any { it.startsWith(qc[0]) }) {
            subsequenceSpread(row.compact, qc)?.let { spread -> return 300 - spread.coerceAtMost(100) / 2 }
        }
        if (qc.length >= 4) {
            val allowed = if (qc.length >= 7) 2 else 1
            val d = typoDistance(row, qc)
            if (d <= allowed) return 260 - d * 50
        }
        if (q.length >= 3 && row.extra.contains(q)) return 100
        return 0
    }

    private fun subsequenceSpread(text: String, q: String): Int? {
        var from = 0
        var first = -1
        var last = -1
        for (c in q) {
            val idx = text.indexOf(c, from)
            if (idx < 0) return null
            if (first < 0) first = idx
            last = idx
            from = idx + 1
        }
        return last - first + 1 - q.length
    }

    private fun typoDistance(row: Row<T>, q: String): Int {
        var best = Int.MAX_VALUE
        fun consider(t: String) {
            if (t.isEmpty()) return
            for (len in (q.length - 1)..(q.length + 1)) {
                if (len <= 0) continue
                best = minOf(best, osaDistance(q, t.take(len)))
            }
        }
        consider(row.compact)
        row.tokens.forEach { consider(it) }
        return best
    }

    companion object {
        private val diacritics = Regex("\\p{Mn}+")
        private val nonWord = Regex("[^\\p{L}\\p{N} ]")
        private val spaces = Regex("\\s+")

        fun normalize(s: String): String =
            Normalizer.normalize(s, Normalizer.Form.NFD)
                .replace(diacritics, "")
                .lowercase()
                .replace(nonWord, " ")
                .replace(spaces, " ")
                .trim()

        /** Optimal string alignment distance (Levenshtein + adjacent transposition). */
        internal fun osaDistance(a: String, b: String): Int {
            val d = Array(a.length + 1) { IntArray(b.length + 1) }
            for (i in 0..a.length) d[i][0] = i
            for (j in 0..b.length) d[0][j] = j
            for (i in 1..a.length) {
                for (j in 1..b.length) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    var v = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                        v = minOf(v, d[i - 2][j - 2] + 1)
                    }
                    d[i][j] = v
                }
            }
            return d[a.length][b.length]
        }
    }
}
