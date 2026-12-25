package com.calendarweather.app.audio

/**
 * Built-in catalog structure containing clearly labeled sample metadata ONLY.
 *
 * No copyrighted recordings, no fake production endpoints, and no hardcoded Google Drive
 * links are bundled. Once a user or maintainer configures a replaceable remote HTTPS JSON
 * manifest containing legally distributable recordings, real tracks replace or extend this
 * structure transparently.
 */
object AudioSampleCatalog {

    const val DEFAULT_ADHAN_ID = "sample_adhan_standard"

    private const val SAMPLE_LICENSE_NOTE =
        "متادیتای نمونه — فایل صوتی متصل نشده است (نیازمند افزودن فایل با مجوز قانونی)"

    fun create(): AudioCatalog = AudioCatalog(
        version = 1,
        updatedAt = "نمونه ساختار اولیه",
        sourceLabel = "کاتالوگ نمونه محلی (بدون فایل صوتی)",
        tracks = adhanTracks() + quranTracks() + ramadanDuas() + munajatTracks()
    )

    private fun adhanTracks(): List<AudioTrack> = listOf(
        AudioTrack(
            id = "sample_adhan_standard",
            titleFa = "اذان نمونه ۱ — سبک آرام",
            category = AudioCategory.ADHAN,
            reciter = "نمونه (فایل صوتی تنظیم نشده)",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "جایگاه انتخابی برای فایل اذان با مجوز قانونی جهت پخش هنگام اوقات شرعی.",
            isSampleMetadata = true
        ),
        AudioTrack(
            id = "sample_adhan_classic",
            titleFa = "اذان نمونه ۲ — سبک کلاسیک",
            category = AudioCategory.ADHAN,
            reciter = "نمونه (فایل صوتی تنظیم نشده)",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "پس از اتصال کاتالوگ صوتی، فایل انتخاب‌شده در این جایگاه برای اذان قابل استفاده است.",
            isSampleMetadata = true
        ),
        AudioTrack(
            id = "sample_adhan_fajr",
            titleFa = "اذان نمونه ۳ — ویژه صبح",
            category = AudioCategory.ADHAN,
            reciter = "نمونه (فایل صوتی تنظیم نشده)",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "گزینه مستقل برای اذان صبح با تنظیم حجم صدای مجزا.",
            isSampleMetadata = true
        )
    )

    private fun quranTracks(): List<AudioTrack> = listOf(
        AudioTrack(
            id = "sample_quran_before_1",
            titleFa = "تلاوت کوتاه پیش از اذان (نمونه ۱)",
            category = AudioCategory.QURAN,
            reciter = "نمونه (فایل صوتی تنظیم نشده)",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "قابل تنظیم برای پخش ۵ تا ۳۰ دقیقه پیش از اذان هر نماز پس از دریافت فایل مجاز.",
            isSampleMetadata = true
        ),
        AudioTrack(
            id = "sample_quran_before_2",
            titleFa = "آیات منتخب پیش از اذان (نمونه ۲)",
            category = AudioCategory.QURAN,
            reciter = "نمونه (فایل صوتی تنظیم نشده)",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "ساختار آماده برای انتخاب تلاوت جداگانه برای هر وعده نماز.",
            isSampleMetadata = true
        )
    )

    /**
     * Ramadan Duas accessible year-round with Persian descriptions and authentic Arabic opening text.
     * Audio playback stays honestly unavailable until a licensed recording URL is configured.
     */
    private fun ramadanDuas(): List<AudioTrack> = listOf(
        AudioTrack(
            id = "dua_sahar",
            titleFa = "دعای سحر",
            category = AudioCategory.RAMADAN_DUA,
            reciter = "متن در دسترس — فایل صوتی متصل نشده",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "دعای مشهور سحرهای ماه مبارک رمضان (قابل دسترسی در تمام طول سال).",
            arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ بَهَائِكَ بِأَبْهَاهُ وَ كُلُّ بَهَائِكَ بَهِيٌّ، اللَّهُمَّ إِنِّي أَسْأَلُكَ بِبَهَائِكَ كُلِّهِ. اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ جَمَالِكَ بِأَجْمَلِهِ وَ كُلُّ جَمَالِكَ جَمِيلٌ...",
            isSampleMetadata = true
        ),
        AudioTrack(
            id = "dua_iftitah",
            titleFa = "دعای افتتاح",
            category = AudioCategory.RAMADAN_DUA,
            reciter = "متن در دسترس — فایل صوتی متصل نشده",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "دعای شریف افتتاح ویژه شب‌های ماه مبارک رمضان.",
            arabicText = "اللَّهُمَّ إِنِّي أَفْتَتِحُ الثَّنَاءَ بِحَمْدِكَ وَ أَنْتَ مُسَدِّدٌ لِلصَّوَابِ بِمَنِّكَ، وَ أَيْقَنْتُ أَنَّكَ أَنْتَ أَرْحَمُ الرَّاحِمِينَ فِي مَوْضِعِ الْعَفْوِ وَ الرَّحْمَةِ...",
            isSampleMetadata = true
        ),
        AudioTrack(
            id = "dua_abu_hamza",
            titleFa = "دعای ابوحمزه ثمالی",
            category = AudioCategory.RAMADAN_DUA,
            reciter = "متن در دسترس — فایل صوتی متصل نشده",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "مناجات بلند امام سجاد (ع) در سحرهای ماه مبارک رمضان.",
            arabicText = "إِلَهِي لَا تُؤَدِّبْنِي بِعُقُوبَتِكَ، وَ لَا تَمْكُرْ بِي فِي حِيلَتِكَ، مِنْ أَيْنَ لِيَ الْخَيْرُ يَا رَبِّ وَ لَا يُوجَدُ إِلَّا مِنْ عِنْدِكَ...",
            isSampleMetadata = true
        ),
        AudioTrack(
            id = "dua_ramadan_daily",
            titleFa = "دعای روزهای ماه رمضان",
            category = AudioCategory.RAMADAN_DUA,
            reciter = "متن در دسترس — فایل صوتی متصل نشده",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "ادعیه کوتاه روزانه ماه مبارک رمضان (بخش نمونه: روز اول).",
            arabicText = "اللَّهُمَّ اجْعَلْ صِيَامِي فِيهِ صِيَامَ الصَّائِمِينَ، وَ قِيَامِي فِيهِ قِيَامَ الْقَائِمِينَ، وَ نَبِّهْنِي فِيهِ عَنْ نَوْمَةِ الْغَافِلِينَ...",
            isSampleMetadata = true
        )
    )

    private fun munajatTracks(): List<AudioTrack> = listOf(
        AudioTrack(
            id = "munajat_selected",
            titleFa = "مناجات‌های منتخب",
            category = AudioCategory.MUNAJAT,
            reciter = "متن در دسترس — فایل صوتی متصل نشده",
            durationSeconds = 0,
            remoteUrl = null,
            fileSizeBytes = 0L,
            licenseInfo = SAMPLE_LICENSE_NOTE,
            descriptionFa = "مجموعه جایگاه برای مناجات‌های منتخب شبانه و ماه رمضان (قابل دسترسی در تمام سال).",
            arabicText = "إِلَهِي أَسْأَلُكَ الْأَمَانَ يَوْمَ لَا يَنْفَعُ مَالٌ وَ لَا بَنُونَ إِلَّا مَنْ أَتَى اللَّهَ بِقَلْبٍ سَلِيمٍ...",
            isSampleMetadata = true
        )
    )
}
