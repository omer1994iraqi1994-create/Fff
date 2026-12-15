package com.example.domain

import com.example.R

enum class AdhanVoice(
  val id: String,
  val arabicName: String,
  val description: String,
  val rawResId: Int?,
) {
  IRAQI(
    id = "iraqi",
    arabicName = "المؤذن العراقي (مقام البيات)",
    description = "نغمة أذان هادئة بالمقام العراقي الأصيل",
    rawResId = R.raw.adhan_iraqi,
  ),
  MAKKAH(
    id = "makkah",
    arabicName = "أذان الحرم المكي (مقام الحجاز)",
    description = "نغمة روحانية على مقام الحجاز",
    rawResId = R.raw.adhan_makkah,
  ),
  MADINAH(
    id = "madinah",
    arabicName = "أذان المسجد النبوي (مقام الصبا)",
    description = "نغمة فجرية خاشعة على مقام الصبا",
    rawResId = R.raw.adhan_madinah,
  ),
  QUDS(
    id = "quds",
    arabicName = "أذان القدس (مقام الرست)",
    description = "نغمة عذبة على مقام الرست",
    rawResId = R.raw.adhan_quds,
  ),
  SYSTEM_CUSTOM(
    id = "system_custom",
    arabicName = "نغمة مخصصة من الجهاز",
    description = "اختيار صوت من نغمات الهاتف",
    rawResId = null,
  );

  companion object {
    fun fromId(id: String?): AdhanVoice = entries.firstOrNull { it.id == id } ?: IRAQI
  }
}

enum class WakeTone(
  val id: String,
  val arabicName: String,
  val description: String,
  val rawResId: Int?,
) {
  DAWN_CHIME(
    id = "dawn_chime",
    arabicName = "نغمة الفجر الهادئة",
    description = "رنين متصاعد لطيف للاستيقاظ بسكينة",
    rawResId = R.raw.alarm_dawn_chime,
  ),
  BRIGHT_BELL(
    id = "bright_bell",
    arabicName = "جرس الاستيقاظ النشط",
    description = "نغمة واضحة وقوية للاستيقاظ السريع",
    rawResId = R.raw.alarm_bright_bell,
  ),
  ADHAN_SELECTED(
    id = "adhan_selected",
    arabicName = "صوت الأذان المختار",
    description = "تشغيل نغمة المؤذن المحددة في الإعدادات",
    rawResId = null,
  ),
  SYSTEM_ALARM(
    id = "system_alarm",
    arabicName = "نغمة منبه الجهاز",
    description = "اختيار نغمة منبه من الهاتف",
    rawResId = null,
  );

  companion object {
    fun fromId(id: String?): WakeTone = entries.firstOrNull { it.id == id } ?: DAWN_CHIME
  }
}
