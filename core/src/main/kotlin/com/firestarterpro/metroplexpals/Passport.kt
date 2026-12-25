package com.firestarterpro.metroplexpals

/**
 * A short code that carries what you have done between this app and the website. This app cannot use the internet, so the code travels in a link you open or by copy and paste.
 * The website's passport.js writes the same text. It holds game progress only.
 */
data class Passport(val from: String, val hero: String, val known: List<String>, val best: Map<String, Int> = emptyMap()) {
    fun write(): String { val t = "f=$from;h=$hero;k=${known.joinToString(",")};b=${best.entries.joinToString(",") { "${it.key}:${it.value}" }}"; return "MP1-" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(t.toByteArray(Charsets.ISO_8859_1)) + "." + sum(t) }
    companion object {
        private fun sum(s: String): String { var h = 7; for (c in s) h = (h * 31 + c.code) and 0xFFFF; return h.toString(16).padStart(4, '0') }
        private val code = Regex("MP1-([\\w-]+)\\.([0-9a-f]{4})"); private val word = Regex("[A-Za-z0-9_-]{1,48}")
        /** Reads a code, or a link with one in it. Null when it is not one or was cut short. */
        fun read(s: String?): Passport? {
            val m = code.find(s.orEmpty().take(20_000)) ?: return null
            val t = try { String(java.util.Base64.getUrlDecoder().decode(m.groupValues[1]), Charsets.ISO_8859_1) } catch (e: IllegalArgumentException) { return null }
            if (sum(t) != m.groupValues[2]) return null
            val f = t.split(";").associate { it.substringBefore('=') to it.substringAfter('=', "") }; fun list(k: String) = f[k].orEmpty().split(",").filter { it.isNotEmpty() }
            return Passport(f["f"]?.takeIf { word.matches(it) } ?: "web", f["h"]?.takeIf { word.matches(it) } ?: "fox", list("k").filter { word.matches(it) },
                list("b").mapNotNull { e -> val n = e.substringAfter(':', "").takeIf { it.length <= 6 }?.toIntOrNull()?.takeIf { it >= 0 }; if (n == null || !word.matches(e.substringBefore(':'))) null else e.substringBefore(':') to n }.toMap())
        }
    }
}
