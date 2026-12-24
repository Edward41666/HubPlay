package com.anon.hubplay.library

/**
 * Comparação natural: "pagina2" vem antes de "pagina10".
 * Sequências de dígitos são comparadas numericamente; texto é ignorado em caixa.
 * Empates numéricos seguem para o próximo trecho (ordem estável).
 */
object NaturalOrder : Comparator<String> {

    override fun compare(a: String?, b: String?): Int {
        if (a === b) return 0
        if (a == null) return -1
        if (b == null) return 1

        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                var aNumStart = i
                while (aNumStart < a.length && a[aNumStart] == '0') aNumStart++
                var bNumStart = j
                while (bNumStart < b.length && b[bNumStart] == '0') bNumStart++
                var aNumEnd = aNumStart
                while (aNumEnd < a.length && a[aNumEnd].isDigit()) aNumEnd++
                var bNumEnd = bNumStart
                while (bNumEnd < b.length && b[bNumEnd].isDigit()) bNumEnd++

                val lenA = aNumEnd - aNumStart
                val lenB = bNumEnd - bNumStart
                if (lenA != lenB) return lenA.compareTo(lenB)
                for (k in 0 until lenA) {
                    val diff = a[aNumStart + k].compareTo(b[bNumStart + k])
                    if (diff != 0) return diff
                }

                var aRunEnd = i
                while (aRunEnd < a.length && a[aRunEnd].isDigit()) aRunEnd++
                var bRunEnd = j
                while (bRunEnd < b.length && b[bRunEnd].isDigit()) bRunEnd++
                i = aRunEnd
                j = bRunEnd
            } else {
                val la = ca.lowercaseChar()
                val lb = cb.lowercaseChar()
                if (la != lb) return la.compareTo(lb)
                i++
                j++
            }
        }
        return (a.length - i).compareTo(b.length - j)
    }

    fun sort(values: List<String>): List<String> = values.sortedWith(this)
}
