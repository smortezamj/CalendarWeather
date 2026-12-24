package com.calendarweather.app.lifestyle

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName

/**
 * Stable identifiers for customizable Advanced Dashboard widgets.
 * Persisted by [id] rather than localized display titles.
 */
enum class DashboardWidgetId(
    val id: String,
    val titleFa: String,
    val descFa: String
) {
    @SerializedName("date_summary")
    DATE_SUMMARY("date_summary", "خلاصه تاریخ و فاز ماه", "نمایش هم‌زمان شمسی، قمری، میلادی و فاز ماه"),
    @SerializedName("weather_overview")
    WEATHER_OVERVIEW("weather_overview", "وضعیت آب‌وهوا", "دما، شرایط فعلی و خلاصه هوای شهر منتخب"),
    @SerializedName("prayer_times")
    PRAYER_TIMES("prayer_times", "اوقات شرعی", "نمایش وقت بعدی و ساعت اذان‌های امروز"),
    @SerializedName("upcoming_events")
    UPCOMING_EVENTS("upcoming_events", "مناسبت‌ها و رویدادها", "مناسبت‌های رسمی، مذهبی و شخصی امروز"),
    @SerializedName("productivity_summary")
    PRODUCTIVITY_SUMMARY("productivity_summary", "خلاصه عادت‌ها و کارها", "مرور سریع پیشرفت عادت‌ها و وظایف روزانه");

    companion object {
        fun fromId(id: String): DashboardWidgetId? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Immutable persisted configuration for the Advanced Dashboard module.
 */
data class DashboardConfig(
    val layoutMode: DashboardLayoutMode = DashboardLayoutMode.BALANCED,
    val widgetOrder: List<DashboardWidgetId> = DashboardWidgetId.entries.toList(),
    val hiddenWidgets: Set<DashboardWidgetId> = emptySet()
) {
    fun visibleWidgets(): List<DashboardWidgetId> = widgetOrder.filterNot { it in hiddenWidgets }
}

/**
 * Pure JVM manager handling normalization, safe reordering, visibility toggling,
 * reset-to-default, and resilient JSON serialization for [DashboardConfig].
 */
object DashboardConfigManager {

    private val gson = Gson()
    private val defaultOrder: List<DashboardWidgetId> = DashboardWidgetId.entries.toList()

    fun defaultConfig(): DashboardConfig = DashboardConfig(
        layoutMode = DashboardLayoutMode.BALANCED,
        widgetOrder = defaultOrder,
        hiddenWidgets = emptySet()
    )

    fun reset(): DashboardConfig = defaultConfig()

    fun setLayoutMode(config: DashboardConfig, mode: DashboardLayoutMode): DashboardConfig =
        normalize(config.copy(layoutMode = mode))

    /**
     * Ensures widgetOrder contains every supported widget exactly once (no duplicates,
     * no missing widgets, no invalid IDs) and ensures at least one widget stays visible.
     */
    fun normalize(config: DashboardConfig): DashboardConfig {
        val deduped = config.widgetOrder.distinct()
        val missing = defaultOrder.filterNot { it in deduped }
        val normalizedOrder = deduped + missing
        val validHidden = config.hiddenWidgets.filter { it in defaultOrder }.toSet()
        val safeHidden = if (validHidden.size >= normalizedOrder.size) {
            validHidden - normalizedOrder.first()
        } else {
            validHidden
        }
        return DashboardConfig(
            layoutMode = config.layoutMode,
            widgetOrder = normalizedOrder,
            hiddenWidgets = safeHidden
        )
    }

    fun moveUp(config: DashboardConfig, widget: DashboardWidgetId): DashboardConfig {
        val normalized = normalize(config)
        val list = normalized.widgetOrder.toMutableList()
        val index = list.indexOf(widget)
        if (index <= 0) return normalized
        list[index] = list[index - 1]
        list[index - 1] = widget
        return normalized.copy(widgetOrder = list)
    }

    fun moveDown(config: DashboardConfig, widget: DashboardWidgetId): DashboardConfig {
        val normalized = normalize(config)
        val list = normalized.widgetOrder.toMutableList()
        val index = list.indexOf(widget)
        if (index < 0 || index >= list.lastIndex) return normalized
        list[index] = list[index + 1]
        list[index + 1] = widget
        return normalized.copy(widgetOrder = list)
    }

    fun toggleVisibility(config: DashboardConfig, widget: DashboardWidgetId): DashboardConfig {
        val normalized = normalize(config)
        val nextHidden = if (widget in normalized.hiddenWidgets) {
            normalized.hiddenWidgets - widget
        } else {
            // Keep at least one widget visible so the dashboard is never blank.
            if (normalized.visibleWidgets().size <= 1) return normalized
            normalized.hiddenWidgets + widget
        }
        return normalized.copy(hiddenWidgets = nextHidden)
    }

    fun encodeJson(config: DashboardConfig): String {
        val normalized = normalize(config)
        val dto = mapOf(
            "layoutMode" to normalized.layoutMode.name,
            "widgetOrder" to normalized.widgetOrder.map { it.id },
            "hiddenWidgets" to normalized.hiddenWidgets.map { it.id }
        )
        return gson.toJson(dto)
    }

    /**
     * Parses a JSON object into a normalized [DashboardConfig].
     * Returns `null` if the JSON is malformed or contains no recognizable fields.
     */
    fun decodeJson(raw: String): DashboardConfig? = runCatching {
        val root = JsonParser.parseString(raw)
        if (!root.isJsonObject) return@runCatching null
        val obj = root.asJsonObject

        val layoutName = obj.get("layoutMode")
            ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
            ?.asString
        val layout = DashboardLayoutMode.entries.firstOrNull { it.name == layoutName }
            ?: DashboardLayoutMode.BALANCED

        val orderIds = obj.get("widgetOrder")
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?.mapNotNull { el ->
                el.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                    ?.asString
                    ?.let(DashboardWidgetId::fromId)
            }
            .orEmpty()

        val hiddenIds = obj.get("hiddenWidgets")
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?.mapNotNull { el ->
                el.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                    ?.asString
                    ?.let(DashboardWidgetId::fromId)
            }
            ?.toSet()
            .orEmpty()

        if (layoutName == null && orderIds.isEmpty() && hiddenIds.isEmpty()) {
            return@runCatching null
        }

        normalize(
            DashboardConfig(
                layoutMode = layout,
                widgetOrder = orderIds,
                hiddenWidgets = hiddenIds
            )
        )
    }.getOrNull()
}
