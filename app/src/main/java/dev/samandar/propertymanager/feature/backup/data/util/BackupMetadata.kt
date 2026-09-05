package dev.samandar.propertymanager.feature.backup.data.util


/**
 * Backup ZIP ichiga qo'shiladigan meta-ma'lumot.
 * Restore vaqtida sxema versiyasi mosligini tekshirish uchun kerak —
 * kelajakda yangi jadval/ustun qo'shilib, DB versiyasi oshganda,
 * eski/yangi backup'lar noto'g'ri qurilmaga tushib qolmasligi uchun.
 */
data class BackupMetadata(
    val dbSchemaVersion: Int,
    val appVersionCode: Long,
    val createdAtMillis: Long,
)