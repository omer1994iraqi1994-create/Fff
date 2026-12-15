package com.example.domain

enum class CalculationMethod(
  val id: String,
  val arabicName: String,
  val subtitle: String,
  val fajrAngle: Double,
) {
  IRAQI_SUNNI(
    id = "iraqi_sunni",
    arabicName = "ديوان الوقف السني العراقي",
    subtitle = "معتمد في العراق (زاوية الفجر 18.0°)",
    fajrAngle = 18.0,
  ),
  MWL(
    id = "mwl",
    arabicName = "رابطة العالم الإسلامي",
    subtitle = "المعيار العالمي (زاوية الفجر 18.0°)",
    fajrAngle = 18.0,
  ),
  UMM_AL_QURA(
    id = "umm_al_qura",
    arabicName = "أم القرى - مكة المكرمة",
    subtitle = "معتمد في السعودية والخليج (18.5°)",
    fajrAngle = 18.5,
  ),
  EGYPTIAN(
    id = "egyptian",
    arabicName = "الهيئة المصرية العامة للمساحة",
    subtitle = "مصر وبلاد الشام (زاوية الفجر 19.5°)",
    fajrAngle = 19.5,
  ),
  KARACHI(
    id = "karachi",
    arabicName = "جامعة العلوم الإسلامية - كراتشي",
    subtitle = "شبه القارة الهندية (زاوية الفجر 18.0°)",
    fajrAngle = 18.0,
  ),
  ISNA(
    id = "isna",
    arabicName = "الجمعية الإسلامية لأمريكا الشمالية",
    subtitle = "أمريكا الشمالية وأوروبا (15.0°)",
    fajrAngle = 15.0,
  ),
  CUSTOM(
    id = "custom",
    arabicName = "تخصيص يدوي لزاوية الفجر",
    subtitle = "ضبط الزاوية يدوياً حسب الرغبة",
    fajrAngle = 18.0,
  );

  companion object {
    fun fromId(id: String?): CalculationMethod =
      entries.firstOrNull { it.id == id } ?: IRAQI_SUNNI
  }
}
