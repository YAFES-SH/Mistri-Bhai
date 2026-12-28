package com.example.data.model

/**
 * Sample demo workers used EXCLUSIVELY when a signed-out visitor taps "Explore Demo"
 * during onboarding. Never loaded for signed-in users and never written to Firestore.
 * Uses clearly non-real placeholder numbers (0100000000x).
 */
object DemoCatalog {
    val workers: List<WorkerProfile> = listOf(
        WorkerProfile(
            id = "demo_1",
            ownerUid = "demo_owner_1",
            name = "রফিকুল ইসলাম (ডেমো)",
            categoryId = "electrician",
            areaId = "dhaka_mirpur",
            phone = "01000000001",
            whatsapp = "01000000001",
            experienceYears = 8L,
            rateText = "৳৩০০ ভিজিট",
            bio = "বাসাবাড়ি ও অফিসের ওয়্যারিং, ফ্যান, সুইচবোর্ড ও IPS মেরামতের কাজ করা হয়। (ডেমো উদাহরণ)",
            availableToday = true,
            hasPhoto = false,
            status = WorkerStatus.APPROVED.value,
            avgRating = 4.8,
            reviewCount = 14L
        ),
        WorkerProfile(
            id = "demo_2",
            ownerUid = "demo_owner_2",
            name = "কামরুল হাসান (ডেমো)",
            categoryId = "plumber",
            areaId = "dhaka_uttara",
            phone = "01000000002",
            whatsapp = "01000000002",
            experienceYears = 6L,
            rateText = "৳৩৫০ ভিজিট",
            bio = "পানির লাইন, ট্যাপ, মোটর ও বাথরুম ফিটিংসের দ্রুত সমাধান। (ডেমো উদাহরণ)",
            availableToday = true,
            hasPhoto = false,
            status = WorkerStatus.APPROVED.value,
            avgRating = 4.6,
            reviewCount = 9L
        ),
        WorkerProfile(
            id = "demo_3",
            ownerUid = "demo_owner_3",
            name = "জাহাঙ্গীর আলম (ডেমো)",
            categoryId = "ac_fridge",
            areaId = "dhaka_dhanmondi",
            phone = "01000000003",
            whatsapp = "01000000003",
            experienceYears = 10L,
            rateText = "৳৫০০ ভিজিট",
            bio = "স্প্লিট ও উইন্ডো এসি সার্ভিসিং, গ্যাস চার্জ ও ফ্রিজ মেরামত। (ডেমো উদাহরণ)",
            availableToday = false,
            hasPhoto = false,
            status = WorkerStatus.APPROVED.value,
            avgRating = 4.9,
            reviewCount = 22L
        ),
        WorkerProfile(
            id = "demo_4",
            ownerUid = "demo_owner_4",
            name = "নাজমুল হক (ডেমো)",
            categoryId = "carpenter",
            areaId = "ctg_agrabad",
            phone = "01000000004",
            whatsapp = "01000000004",
            experienceYears = 12L,
            rateText = "৳৪০০ ভিজিট",
            bio = "দরজা, জানালা, আলমারি ও ফার্নিচার তৈরি এবং রিপেয়ারিং। (ডেমো উদাহরণ)",
            availableToday = true,
            hasPhoto = false,
            status = WorkerStatus.APPROVED.value,
            avgRating = 4.7,
            reviewCount = 11L
        ),
        WorkerProfile(
            id = "demo_5",
            ownerUid = "demo_owner_5",
            name = "সোহেল রানা (ডেমো)",
            categoryId = "painter",
            areaId = "sylhet",
            phone = "01000000005",
            whatsapp = "01000000005",
            experienceYears = 5L,
            rateText = "৳৪৫০ / দিন",
            bio = "বাসা, ফ্ল্যাট ও অফিসের ইন্টেরিয়র ও ড্যাম্প প্রুফিং রঙের কাজ। (ডেমো উদাহরণ)",
            availableToday = true,
            hasPhoto = false,
            status = WorkerStatus.APPROVED.value,
            avgRating = 4.5,
            reviewCount = 7L
        ),
        WorkerProfile(
            id = "demo_6",
            ownerUid = "demo_owner_6",
            name = "মোবারক হোসেন (ডেমো)",
            categoryId = "gas_stove",
            areaId = "rajshahi",
            phone = "01000000006",
            whatsapp = "01000000006",
            experienceYears = 7L,
            rateText = "৳২৫০ ভিজিট",
            bio = "গ্যাস চুলা লিকেজ চেক, বার্নার ক্লিনিং ও পাইপ ফিটিং। (ডেমো উদাহরণ)",
            availableToday = false,
            hasPhoto = false,
            status = WorkerStatus.APPROVED.value,
            avgRating = 4.4,
            reviewCount = 5L
        )
    )

    fun isDemoWorker(workerId: String): Boolean = workerId.startsWith("demo_")
}
