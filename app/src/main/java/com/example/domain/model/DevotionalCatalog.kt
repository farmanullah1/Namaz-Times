package com.example.domain.model

enum class AdhkarCategory(val key: String, val title: String, val arabicTitle: String, val hint: String) {
    SABAH("sabah", "Morning", "أذكار الصباح", "Recited between Fajr and sunrise"),
    MASA("masa", "Evening", "أذكار المساء", "Recited between Asr and sunset"),
    AFTER_SALAH("after_salah", "After Salah", "أذكار بعد الصلاة", "Sunnah remembrances right after obligatory prayers")
}

data class AdhkarItem(
    val id: String,
    val category: AdhkarCategory,
    val titleEnglish: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val hint: String,
    val targetCount: Int
)

data class JumuahChecklistItem(
    val id: String,
    val title: String,
    val arabicTerm: String,
    val hint: String
)

enum class TasbihHapticMode(val key: String, val label: String, val subtitle: String) {
    EVERY_TAP("every_tap", "Every tap", "Gentle pulse on each bead and stronger pulse when finishing a round"),
    MILESTONES_ONLY("milestones", "Milestones only", "Vibrate only on every 10th count and on round completion"),
    SILENT("silent", "Silent", "No vibration feedback while counting")
    ;

    companion object {
        fun fromPref(value: String?): TasbihHapticMode =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) || it.name == value } ?: EVERY_TAP
    }
}

data class CustomTasbihPreset(
    val id: String,
    val arabic: String,
    val transliteration: String,
    val meaning: String,
    val target: Int
)

object DevotionalCatalog {

    val jumuahChecklist: List<JumuahChecklistItem> = listOf(
        JumuahChecklistItem(
            id = "ghusl",
            title = "Friday bath (Ghusl)",
            arabicTerm = "غُسل الجمعة",
            hint = "Recommended cleansing before heading to the masjid"
        ),
        JumuahChecklistItem(
            id = "clean_attire",
            title = "Miswak, clean clothes & scent",
            arabicTerm = "السواك والطيب",
            hint = "Put on your cleanest garments for the congregation"
        ),
        JumuahChecklistItem(
            id = "kahf",
            title = "Read Surah Al-Kahf",
            arabicTerm = "سورة الكهف",
            hint = "Illuminates the week between two Fridays"
        ),
        JumuahChecklistItem(
            id = "early_arrival",
            title = "Arrive early & listen to Khutbah",
            arabicTerm = "التبكير والإنصات",
            hint = "Walk calmly and give full attention during the sermon"
        ),
        JumuahChecklistItem(
            id = "salawat",
            title = "Send abundant Salawat",
            arabicTerm = "الصلاة على النبي ﷺ",
            hint = "Allāhumma ṣalli ‘alā Muḥammad wa ‘alā āli Muḥammad"
        ),
        JumuahChecklistItem(
            id = "last_hour_dua",
            title = "Last hour Du‘a before Maghrib",
            arabicTerm = "ساعة الاستجابة",
            hint = "Make sincere supplication in the final moments before sunset"
        )
    )

    val adhkarItems: List<AdhkarItem> = listOf(
        // Morning (Sabah)
        AdhkarItem(
            id = "sabah_kursi",
            category = AdhkarCategory.SABAH,
            titleEnglish = "Ayat al-Kursi",
            arabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            transliteration = "Allāhu lā ilāha illā Huwa al-Ḥayyu al-Qayyūm...",
            translation = "Allah—there is no deity except Him, the Ever-Living, the Sustainer of all existence...",
            hint = "Protection throughout the day when recited with certainty",
            targetCount = 1
        ),
        AdhkarItem(
            id = "sabah_3quls",
            category = AdhkarCategory.SABAH,
            titleEnglish = "Al-Ikhlas, Al-Falaq & An-Nas",
            arabic = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ قُلْ أَعُوذُ بِرَبِّ النَّاسِ",
            transliteration = "Qul Huwa Allāhu Aḥad · Qul a‘ūdhu bi-Rabbi al-Falaq · Qul a‘ūdhu bi-Rabbi an-Nās",
            translation = "Recite the three protective Surahs three times each in the morning.",
            hint = "Sufficient protection from every harm",
            targetCount = 3
        ),
        AdhkarItem(
            id = "sabah_asbahna",
            category = AdhkarCategory.SABAH,
            titleEnglish = "Morning Affirmation of Tawhid",
            arabic = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Aṣbaḥnā wa aṣbaḥa al-mulku lillāh, wal-ḥamdu lillāh, lā ilāha illā Allāhu waḥdahu lā sharīka lah...",
            translation = "We have reached the morning and at this very time all sovereignty belongs to Allah, and all praise is for Allah.",
            hint = "Begins the morning anchored in gratitude and reliance",
            targetCount = 1
        ),
        AdhkarItem(
            id = "sabah_sayyid_istighfar",
            category = AdhkarCategory.SABAH,
            titleEnglish = "Sayyid al-Istighfar (Master Supplication)",
            arabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            transliteration = "Allāhumma Anta Rabbī lā ilāha illā Anta, khalaqtanī wa anā ‘abduk...",
            translation = "O Allah, You are my Lord, none has the right to be worshipped except You. You created me and I am Your servant...",
            hint = "Best morning plea for forgiveness",
            targetCount = 1
        ),
        AdhkarItem(
            id = "sabah_bismillah_safety",
            category = AdhkarCategory.SABAH,
            titleEnglish = "Shield of Bismillah",
            arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillāhi alladhī lā yaḍurru ma‘a ismihi shay’un fil-arḍi wa lā fis-samā’i wa Huwa as-Samī‘u al-‘Alīm",
            translation = "In the name of Allah, with whose name nothing on earth or in heaven can harm, and He is the All-Hearing, All-Knowing.",
            hint = "Recite 3 times cleanly before leaving home",
            targetCount = 3
        ),
        AdhkarItem(
            id = "sabah_subhanallah_100",
            category = AdhkarCategory.SABAH,
            titleEnglish = "SubhanAllah wa bihamdihi",
            arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            transliteration = "Subḥānallāhi wa biḥamdih",
            translation = "Glory be to Allah and praise be to Him.",
            hint = "Light on the tongue, heavy on the scales (aim for 100 or 10 today)",
            targetCount = 10
        ),

        // Evening (Masa)
        AdhkarItem(
            id = "masa_kursi",
            category = AdhkarCategory.MASA,
            titleEnglish = "Ayat al-Kursi",
            arabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ...",
            transliteration = "Allāhu lā ilāha illā Huwa al-Ḥayyu al-Qayyūm...",
            translation = "Allah—there is no deity except Him, the Ever-Living, the Sustainer of all existence...",
            hint = "Guardian remembrance for the evening hours",
            targetCount = 1
        ),
        AdhkarItem(
            id = "masa_amsayna",
            category = AdhkarCategory.MASA,
            titleEnglish = "Evening Affirmation of Sovereignty",
            arabic = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Amsaynā wa amsā al-mulku lillāh, wal-ḥamdu lillāh, lā ilāha illā Allāhu waḥdahu lā sharīka lah...",
            translation = "We have reached the evening and at this very time all sovereignty belongs to Allah, and all praise is for Allah.",
            hint = "Closes the day with peaceful gratitude",
            targetCount = 1
        ),
        AdhkarItem(
            id = "masa_3quls",
            category = AdhkarCategory.MASA,
            titleEnglish = "Al-Ikhlas, Al-Falaq & An-Nas",
            arabic = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ قُلْ أَعُوذُ بِرَبِّ النَّاسِ",
            transliteration = "Qul Huwa Allāhu Aḥad · Qul a‘ūdhu bi-Rabbi al-Falaq · Qul a‘ūdhu bi-Rabbi an-Nās",
            translation = "Recite the three protective Surahs three times each in the evening.",
            hint = "Shield against night anxieties",
            targetCount = 3
        ),
        AdhkarItem(
            id = "masa_kalimat_tammat",
            category = AdhkarCategory.MASA,
            titleEnglish = "Refuge in Allah's Perfect Words",
            arabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            transliteration = "A‘ūdhu bi-kalimāti Allāhi at-tāmmāti min sharri mā khalaq",
            translation = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            hint = "Recite 3 times after Asr or Maghrib",
            targetCount = 3
        ),
        AdhkarItem(
            id = "masa_hasbiyallah",
            category = AdhkarCategory.MASA,
            titleEnglish = "Sufficiency in Allah",
            arabic = "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            transliteration = "Ḥasbiyallāhu lā ilāha illā Huwa ‘alayhi tawakkaltu wa Huwa Rabbu al-‘Arshi al-‘Aẓīm",
            translation = "Allah is sufficient for me; there is no deity except Him. Upon Him I rely, and He is the Lord of the Mighty Throne.",
            hint = "Brings calm over worldly worries when repeated 7 times",
            targetCount = 7
        ),

        // After Salah
        AdhkarItem(
            id = "salah_istighfar",
            category = AdhkarCategory.AFTER_SALAH,
            titleEnglish = "Threefold Istighfar & Peace",
            arabic = "أَسْتَغْفِرُ اللَّهَ (٣×) اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            transliteration = "Astaghfirullāh (3×). Allāhumma Anta as-Salām wa minka as-salām, tabārakta yā Dhal-Jalāli wal-Ikrām",
            translation = "I seek forgiveness from Allah (3×). O Allah, You are Peace and from You comes peace; blessed are You, O Possessor of Majesty and Honor.",
            hint = "First words right after ending prayer with Salam",
            targetCount = 3
        ),
        AdhkarItem(
            id = "salah_subhanallah",
            category = AdhkarCategory.AFTER_SALAH,
            titleEnglish = "SubhanAllah · 33×",
            arabic = "سُبْحَانَ اللَّهِ",
            transliteration = "Subḥānallāh",
            translation = "Glory be to Allah (33 times).",
            hint = "Part 1 of Tasbih Fatimah after every obligatory prayer",
            targetCount = 33
        ),
        AdhkarItem(
            id = "salah_alhamdulillah",
            category = AdhkarCategory.AFTER_SALAH,
            titleEnglish = "Alhamdulillah · 33×",
            arabic = "الْحَمْدُ لِلَّهِ",
            transliteration = "Alḥamdulillāh",
            translation = "All praise is for Allah (33 times).",
            hint = "Part 2 of Tasbih Fatimah after every obligatory prayer",
            targetCount = 33
        ),
        AdhkarItem(
            id = "salah_allahu_akbar",
            category = AdhkarCategory.AFTER_SALAH,
            titleEnglish = "Allahu Akbar · 33×",
            arabic = "اللَّهُ أَكْبَرُ",
            transliteration = "Allāhu Akbar",
            translation = "Allah is the Greatest (33 times).",
            hint = "Part 3 of Tasbih Fatimah after every obligatory prayer",
            targetCount = 33
        ),
        AdhkarItem(
            id = "salah_tahlil_100",
            category = AdhkarCategory.AFTER_SALAH,
            titleEnglish = "Completing the Hundredth",
            arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Lā ilāha illā Allāhu waḥdahu lā sharīka lah, lahu al-mulku wa lahu al-ḥamdu wa Huwa ‘alā kulli shay’in Qadīr",
            translation = "None has the right to be worshipped except Allah alone without partner; to Him belongs dominion and praise, and He has power over everything.",
            hint = "Completes the set of 100 after Salah",
            targetCount = 1
        ),
        AdhkarItem(
            id = "salah_kursi",
            category = AdhkarCategory.AFTER_SALAH,
            titleEnglish = "Ayat al-Kursi after Prayer",
            arabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ...",
            transliteration = "Allāhu lā ilāha illā Huwa al-Ḥayyu al-Qayyūm...",
            translation = "Recite Ayat al-Kursi once after each obligatory prayer.",
            hint = "Anchored Sunnah habit after every Fard prayer",
            targetCount = 1
        )
    )
}
