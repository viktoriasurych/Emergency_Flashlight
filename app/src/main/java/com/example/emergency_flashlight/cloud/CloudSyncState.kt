package com.example.emergency_flashlight.cloud

// перелік можливих станів синхронізації з хмарою.
enum class CloudSyncState(
    val label: String
) {

    // Ще нічого не відправляємо.
    IDLE("Waiting"),

    // Дані зараз відправляються.
    SYNCING("Syncing"),

    // Останній запит успішний.
    SUCCESS("Synced"),

    // Немає інтернету, дані очікують.
    PENDING("Pending"),

    // Під час запиту сталася помилка.
    ERROR("Error")
}