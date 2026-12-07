package com.example.leech.model

data class Shipment(
    val number: String,
    val route: String,
    val arrivalDate: String,
    val status: String,
    val cost: String?,
    val cargo: String,
    val stages: List<String>,
    val documents: List<String>,
    val manager: String
) {
    companion object {
        const val NEW = "Создана"
        const val UNDER_REVIEW = "На проверке"
        const val COMPLETED = "Завершена"
    }
}

val Shipment.canEdit: Boolean
    get() = status == Shipment.NEW || status == Shipment.UNDER_REVIEW

val Shipment.canDelete: Boolean
    get() = canEdit || status == Shipment.COMPLETED

val demoShipments = listOf(
    Shipment(
        number = "1042",
        route = "Шанхай → Москва",
        arrivalDate = "18 декабря 2026",
        status = "В пути",
        cost = "185 000 ₽",
        cargo = "Комплектующие, 12 коробок",
        stages = listOf("Заявка принята", "Документы проверены", "Груз отправлен"),
        documents = listOf("Упаковочный лист", "Транспортная накладная"),
        manager = "Анна Смирнова · anna@example.com"
    ),
    Shipment(
        number = "1043",
        route = "Стамбул → Казань",
        arrivalDate = "22 декабря 2026",
        status = Shipment.UNDER_REVIEW,
        cost = null,
        cargo = "Текстиль, 8 коробок",
        stages = listOf("Заявка принята", "Документы на проверке"),
        documents = listOf("Инвойс"),
        manager = "Иван Орлов · ivan@example.com"
    ),
    Shipment(
        number = "1038",
        route = "Минск → Смоленск",
        arrivalDate = "4 декабря 2026",
        status = Shipment.COMPLETED,
        cost = "42 000 ₽",
        cargo = "Упаковочные материалы, 2 палеты",
        stages = listOf("Груз отправлен", "Груз доставлен"),
        documents = emptyList(),
        manager = "Анна Смирнова · anna@example.com"
    )
)
