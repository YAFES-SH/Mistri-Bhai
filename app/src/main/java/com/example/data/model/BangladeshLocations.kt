package com.example.data.model

import com.example.localization.AppLanguage
import com.example.util.BanglishSearch

data class DivisionInfo(
    val id: String,
    val bn: String,
    val en: String
) {
    fun label(language: AppLanguage): String = if (language == AppLanguage.BN) bn else en
}

data class DistrictInfo(
    val id: String,
    val bn: String,
    val en: String,
    val divisionId: String
) {
    fun label(language: AppLanguage): String = if (language == AppLanguage.BN) bn else en
}

data class AreaInfo(
    val id: String,
    val bn: String,
    val en: String,
    val divisionId: String,
    val districtId: String
) {
    fun label(language: AppLanguage): String = if (language == AppLanguage.BN) bn else en
}

/**
 * Full Bangladesh 3-level location directory:
 * 8 Divisions -> 64 Districts -> all Upazilas & key metropolitan thanas.
 * Zero GPS tracking; strictly manual selection & instant BN/EN search.
 * All IDs strictly match ^[a-z0-9_]{2,40}$ for Firestore rule compliance.
 */
object BangladeshLocations {
    val divisions: List<DivisionInfo> = listOf(
        DivisionInfo("dhaka", "ঢাকা", "Dhaka"),
        DivisionInfo("chattogram", "চট্টগ্রাম", "Chattogram"),
        DivisionInfo("rajshahi", "রাজশাহী", "Rajshahi"),
        DivisionInfo("khulna", "খুলনা", "Khulna"),
        DivisionInfo("sylhet", "সিলেট", "Sylhet"),
        DivisionInfo("barishal", "বরিশাল", "Barishal"),
        DivisionInfo("rangpur", "রংপুর", "Rangpur"),
        DivisionInfo("mymensingh", "ময়মনসিংহ", "Mymensingh")
    )

    val districts: List<DistrictInfo> = listOf(
        // Dhaka Division (13)
        DistrictInfo("dhaka", "ঢাকা", "Dhaka", "dhaka"),
        DistrictInfo("gazipur", "গাজীপুর", "Gazipur", "dhaka"),
        DistrictInfo("narayanganj", "নারায়ণগঞ্জ", "Narayanganj", "dhaka"),
        DistrictInfo("narsingdi", "নরসিংদী", "Narsingdi", "dhaka"),
        DistrictInfo("tangail", "টাঙ্গাইল", "Tangail", "dhaka"),
        DistrictInfo("manikganj", "মানিকগঞ্জ", "Manikganj", "dhaka"),
        DistrictInfo("munshiganj", "মুন্সীগঞ্জ", "Munshiganj", "dhaka"),
        DistrictInfo("faridpur", "ফরিদপুর", "Faridpur", "dhaka"),
        DistrictInfo("gopalganj", "গোপালগঞ্জ", "Gopalganj", "dhaka"),
        DistrictInfo("madaripur", "মাদারীপুর", "Madaripur", "dhaka"),
        DistrictInfo("rajbari", "রাজবাড়ী", "Rajbari", "dhaka"),
        DistrictInfo("shariatpur", "শরীয়তপুর", "Shariatpur", "dhaka"),
        DistrictInfo("kishoreganj", "কিশোরগঞ্জ", "Kishoreganj", "dhaka"),
        // Chattogram Division (11)
        DistrictInfo("chattogram", "চট্টগ্রাম", "Chattogram", "chattogram"),
        DistrictInfo("coxs_bazar", "কক্সবাজার", "Cox's Bazar", "chattogram"),
        DistrictInfo("cumilla", "কুমিল্লা", "Cumilla", "chattogram"),
        DistrictInfo("brahmanbaria", "ব্রাহ্মণবাড়িয়া", "Brahmanbaria", "chattogram"),
        DistrictInfo("chandpur", "চাঁদপুর", "Chandpur", "chattogram"),
        DistrictInfo("feni", "ফেনী", "Feni", "chattogram"),
        DistrictInfo("noakhali", "নোয়াখালী", "Noakhali", "chattogram"),
        DistrictInfo("lakshmipur", "লক্ষ্মীপুর", "Lakshmipur", "chattogram"),
        DistrictInfo("rangamati", "রাঙামাটি", "Rangamati", "chattogram"),
        DistrictInfo("bandarban", "বান্দরবান", "Bandarban", "chattogram"),
        DistrictInfo("khagrachhari", "খাগড়াছড়ি", "Khagrachhari", "chattogram"),
        // Rajshahi Division (8)
        DistrictInfo("rajshahi", "রাজশাহী", "Rajshahi", "rajshahi"),
        DistrictInfo("bogura", "বগুড়া", "Bogura", "rajshahi"),
        DistrictInfo("pabna", "পাবনা", "Pabna", "rajshahi"),
        DistrictInfo("sirajganj", "সিরাজগঞ্জ", "Sirajganj", "rajshahi"),
        DistrictInfo("naogaon", "নওগাঁ", "Naogaon", "rajshahi"),
        DistrictInfo("natore", "নাটোর", "Natore", "rajshahi"),
        DistrictInfo("chapainawabganj", "চাঁপাইনবাবগঞ্জ", "Chapainawabganj", "rajshahi"),
        DistrictInfo("joypurhat", "জয়পুরহাট", "Joypurhat", "rajshahi"),
        // Khulna Division (10)
        DistrictInfo("khulna", "খুলনা", "Khulna", "khulna"),
        DistrictInfo("jashore", "যশোর", "Jashore", "khulna"),
        DistrictInfo("satkhira", "সাতক্ষীরা", "Satkhira", "khulna"),
        DistrictInfo("kushtia", "কুষ্টিয়া", "Kushtia", "khulna"),
        DistrictInfo("bagerhat", "বাগেরহাট", "Bagerhat", "khulna"),
        DistrictInfo("jhenaidah", "ঝিনাইদহ", "Jhenaidah", "khulna"),
        DistrictInfo("magura", "মাগুরা", "Magura", "khulna"),
        DistrictInfo("chuadanga", "চুয়াডাঙ্গা", "Chuadanga", "khulna"),
        DistrictInfo("meherpur", "মেহেরপুর", "Meherpur", "khulna"),
        DistrictInfo("narail", "নড়াইল", "Narail", "khulna"),
        // Sylhet Division (4)
        DistrictInfo("sylhet", "সিলেট", "Sylhet", "sylhet"),
        DistrictInfo("moulvibazar", "মৌলভীবাজার", "Moulvibazar", "sylhet"),
        DistrictInfo("habiganj", "হবিগঞ্জ", "Habiganj", "sylhet"),
        DistrictInfo("sunamganj", "সুনামগঞ্জ", "Sunamganj", "sylhet"),
        // Barishal Division (6)
        DistrictInfo("barishal", "বরিশাল", "Barishal", "barishal"),
        DistrictInfo("patuakhali", "পটুয়াখালী", "Patuakhali", "barishal"),
        DistrictInfo("bhola", "ভোলা", "Bhola", "barishal"),
        DistrictInfo("pirojpur", "পিরোজপুর", "Pirojpur", "barishal"),
        DistrictInfo("jhalokati", "ঝালকাঠি", "Jhalokati", "barishal"),
        DistrictInfo("barguna", "বরগুনা", "Barguna", "barishal"),
        // Rangpur Division (8)
        DistrictInfo("rangpur", "রংপুর", "Rangpur", "rangpur"),
        DistrictInfo("dinajpur", "দিনাজপুর", "Dinajpur", "rangpur"),
        DistrictInfo("kurigram", "কুড়িগ্রাম", "Kurigram", "rangpur"),
        DistrictInfo("gaibandha", "গাইবান্ধা", "Gaibandha", "rangpur"),
        DistrictInfo("lalmonirhat", "লালমনিরহাট", "Lalmonirhat", "rangpur"),
        DistrictInfo("nilphamari", "নীলফামারী", "Nilphamari", "rangpur"),
        DistrictInfo("panchagarh", "পঞ্চগড়", "Panchagarh", "rangpur"),
        DistrictInfo("thakurgaon", "ঠাকুরগাঁও", "Thakurgaon", "rangpur"),
        // Mymensingh Division (4)
        DistrictInfo("mymensingh", "ময়মনসিংহ", "Mymensingh", "mymensingh"),
        DistrictInfo("jamalpur", "জামালপুর", "Jamalpur", "mymensingh"),
        DistrictInfo("netrokona", "নেত্রকোণা", "Netrokona", "mymensingh"),
        DistrictInfo("sherpur", "শেরপুর", "Sherpur", "mymensingh")
    )

    val allAreas: List<AreaInfo> by lazy {
        bangladeshUpazilasPartA + bangladeshUpazilasPartB
    }

    private val areasById: Map<String, AreaInfo> by lazy {
        allAreas.associateBy { it.id }
    }

    private val divisionsById: Map<String, DivisionInfo> by lazy {
        divisions.associateBy { it.id }
    }

    private val districtsById: Map<String, DistrictInfo> by lazy {
        districts.associateBy { it.id }
    }

    private val searchIndexById: Map<String, String> by lazy {
        allAreas.associate { area ->
            val div = divisionById(area.divisionId)
            val dist = districtById(area.districtId)
            area.id to BanglishSearch.buildIndex(
                area.bn,
                area.en,
                area.id.replace('_', ' '),
                dist.bn,
                dist.en,
                div.bn,
                div.en,
                BanglishSearch.locationAliasText(area.id, area.districtId, area.divisionId)
            )
        }
    }

    fun byId(id: String): AreaInfo =
        areasById[id] ?: AreaInfo(id, id.replace('_', ' '), id.replace('_', ' '), "dhaka", "dhaka")

    fun divisionById(id: String): DivisionInfo =
        divisionsById[id] ?: divisions.first()

    fun districtById(id: String): DistrictInfo =
        districtsById[id] ?: districts.first()

    fun districtsByDivision(divisionId: String?): List<DistrictInfo> =
        if (divisionId == null) emptyList() else districts.filter { it.divisionId == divisionId }

    fun search(
        query: String,
        divisionId: String?,
        districtId: String? = null
    ): List<AreaInfo> {
        val q = query.trim()
        return allAreas.filter { area ->
            if (divisionId != null && area.divisionId != divisionId) return@filter false
            if (districtId != null && area.districtId != districtId) return@filter false
            if (q.isEmpty()) return@filter true
            val index = searchIndexById[area.id] ?: return@filter false
            BanglishSearch.matches(index, q)
        }
    }
}
