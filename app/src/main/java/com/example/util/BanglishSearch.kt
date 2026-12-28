package com.example.util

/**
 * Fast, zero-allocation-friendly Banglish + English + Bangla phonetic search helper.
 * Supports:
 * - Exact Bangla script ("মিরপুর", "ইলেকট্রিশিয়ান", "রফিকুল")
 * - Exact English ("Mirpur", "Electrician", "Dhaka")
 * - Phonetic Banglish ("daka", "mirpur", "sabar", "uttora", "chittagong", "comilla",
 *   "biddyut", "panir mistri", "kath mistri", "rong mistri", "chula", "tala chabi", "rofik")
 */
object BanglishSearch {

    private val REGEX_DUP = Regex("(.)\\1+")
    private val REGEX_WS = Regex("\\s+")

    private val bnToLatin: Map<Char, String> = mapOf(
        // Vowels & vowel signs
        'অ' to "o", 'আ' to "a", 'ই' to "i", 'ঈ' to "i", 'উ' to "u", 'ঊ' to "u",
        'ঋ' to "ri", 'এ' to "e", 'ঐ' to "oi", 'ও' to "o", 'ঔ' to "ou",
        'া' to "a", 'ি' to "i", 'ী' to "i", 'ু' to "u", 'ূ' to "u",
        'ৃ' to "ri", 'ে' to "e", 'ৈ' to "oi", 'ো' to "o", 'ৌ' to "ou",
        // Consonants
        'ক' to "k", 'খ' to "kh", 'গ' to "g", 'ঘ' to "gh", 'ঙ' to "ng",
        'চ' to "ch", 'ছ' to "ch", 'জ' to "j", 'ঝ' to "jh", 'ঞ' to "n",
        'ট' to "t", 'ঠ' to "th", 'ড' to "d", 'ঢ' to "dh", 'ণ' to "n",
        'ত' to "t", 'থ' to "th", 'দ' to "d", 'ধ' to "dh", 'ন' to "n",
        'প' to "p", 'ফ' to "f", 'ব' to "b", 'ভ' to "v", 'ম' to "m",
        'য' to "j", 'র' to "r", 'ল' to "l", 'শ' to "sh", 'ষ' to "sh",
        'স' to "s", 'হ' to "h", 'ড়' to "r", 'ঢ়' to "r", 'য়' to "y",
        'ৎ' to "t", 'ং' to "ng", 'ঃ' to "h", 'ঁ' to "", '্' to ""
    )

    private val categoryAliases: Map<String, String> = mapOf(
        "electrician" to "electrician elektrik electrik electric biddyut bidyut current karent fan wiring line switch light ips",
        "plumber" to "plumber plambar plumbing pani panir pipe tap motor bathroom basin commode sanitary mistri",
        "carpenter" to "carpenter katmistri kathmistri kath kat furniture dorja janala khat almari wood",
        "ac_fridge" to "ac fridge friz freezer refrigerator cooling service gas charge compressor mechanic",
        "painter" to "painter rong rongmistri paint color colour wall putty damp",
        "cleaner" to "cleaner clean saf porishkar wash tank sofa carpet house maid",
        "gas_stove" to "gas stove chula burner leak pipe cylinder kitchen",
        "locksmith" to "locksmith tala chabi key lock door duplicate"
    )

    private val locationAliases: Map<String, String> = mapOf(
        "chattogram" to "chittagong ctg chattagram chatgaya",
        "cumilla" to "comilla kumilla",
        "jashore" to "jessore jossore",
        "bogura" to "bogra",
        "barishal" to "barisal",
        "sylhet" to "silet silhet",
        "mymensingh" to "moymonshing moymonsingh",
        "coxs_bazar" to "cox coxsbazar koxbazar",
        "dhaka" to "daka",
        "dhaka_savar" to "sabar",
        "dhaka_uttara" to "uttora",
        "dhaka_dhanmondi" to "danmondi dhanmandi",
        "dhaka_mirpur" to "mirpur",
        "dhaka_mohammadpur" to "mohammadpur muhammadpur mohamadpur",
        "dhaka_old_dhaka" to "puran dhaka old daka lalbagh chawkbazar",
        "brahmanbaria" to "bbaria b baria",
        "narayanganj" to "narayangonj nganj",
        "munshiganj" to "munsigonj",
        "manikganj" to "manikgonj",
        "sirajganj" to "sirajgonj",
        "chapainawabganj" to "chapai nawabganj",
        "kishoreganj" to "kishoregonj",
        "shariatpur" to "shoriotpur",
        "netrokona" to "netrakona",
        "lakshmipur" to "laxmipur lokkhipur",
        "noakhali" to "nowakhali",
        "habiganj" to "hobigonj",
        "sunamganj" to "sunamgonj",
        "moulvibazar" to "moulovibazar maulvibazar",
        "sreemangal" to "srimongol srimangal",
        "gaibandha" to "gaibanda",
        "rangpur" to "rongpur",
        "kurigram" to "kurigram",
        "nilphamari" to "nilfamari",
        "panchagarh" to "ponchogor",
        "thakurgaon" to "thakurgao",
        "jhenaidah" to "jhenaidoh",
        "kushtia" to "kustia",
        "bagerhat" to "bagherhat",
        "satkhira" to "shatkhira",
        "chuadanga" to "chuadanga",
        "pirojpur" to "firozpur",
        "patuakhali" to "potuakhali",
        "barguna" to "borguna",
        "jhalokati" to "jhalakathi"
    )

    fun transliterateBangla(input: String): String {
        val sb = StringBuilder(input.length * 2)
        for (ch in input) {
            val mapped = bnToLatin[ch]
            if (mapped != null) sb.append(mapped) else sb.append(ch)
        }
        return sb.toString()
    }

    /**
     * Converts any Bangla, English, or Banglish string to a loose phonetic skeleton
     * so spellings like "sabar"/"savar", "biddyut"/"bidyut", "rofik"/"rafiq" all match.
     */
    fun phoneticKey(raw: String): String {
        if (raw.isEmpty()) return ""
        val latin = transliterateBangla(raw.lowercase())
        return latin
            .replace("'", "")
            .replace("-", " ")
            .replace("_", " ")
            .replace("ph", "f")
            .replace("bh", "v")
            .replace("kh", "k")
            .replace("gh", "g")
            .replace("th", "t")
            .replace("dh", "d")
            .replace("sh", "s")
            .replace("ch", "c")
            .replace("jh", "j")
            .replace("oo", "u")
            .replace("ee", "i")
            .replace("ou", "u")
            .replace("ow", "o")
            .replace("q", "k")
            .replace("w", "v")
            .replace("z", "j")
            .replace("v", "b")
            .replace("x", "ks")
            .replace(REGEX_DUP, "$1")
            .replace(REGEX_WS, " ")
            .trim()
    }

    fun categoryAliasText(categoryId: String): String =
        categoryAliases[categoryId].orEmpty()

    fun locationAliasText(id: String, districtId: String = "", divisionId: String = ""): String = buildString {
        locationAliases[id]?.let { append(it).append(' ') }
        if (districtId.isNotEmpty() && districtId != id) {
            locationAliases[districtId]?.let { append(it).append(' ') }
        }
        if (divisionId.isNotEmpty() && divisionId != districtId && divisionId != id) {
            locationAliases[divisionId]?.let { append(it).append(' ') }
        }
    }

    fun buildIndex(vararg parts: String): String {
        val rawJoined = parts.filter { it.isNotBlank() }.joinToString(" ").lowercase()
        val translit = transliterateBangla(rawJoined)
        val skeleton = phoneticKey(rawJoined)
        return "$rawJoined $translit $skeleton"
    }

    fun matches(precomputedIndex: String, query: String): Boolean {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return true
        if (precomputedIndex.contains(trimmed)) return true
        val skeleton = phoneticKey(trimmed)
        if (skeleton.isNotEmpty() && precomputedIndex.contains(skeleton)) return true
        val tokens = skeleton.split(' ').filter { it.isNotEmpty() }
        return tokens.isNotEmpty() && tokens.all { precomputedIndex.contains(it) }
    }
}
