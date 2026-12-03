package com.nsfy.app.data.model

import com.nsfy.app.data.db.MessageWithTopic
import java.util.Calendar
import java.util.Locale

enum class MessageSort(val label: String) {
    NEWEST("最新优先"), OLDEST("最早优先"),
    PRIORITY_DESC("优先级：高到低"), PRIORITY_ASC("优先级：低到高"), TITLE("标题 A–Z"),
}

enum class ReadFilter(val label: String) { ALL("全部"), UNREAD("未读"), READ("已读") }
enum class TimeFilter(val label: String) { ALL("不限"), TODAY("今天"), DAYS_7("最近 7 天"), DAYS_30("最近 30 天") }
enum class DeliveryFilter(val label: String) {
    ALL("全部"), POPUP("要求弹窗"), SILENT("不弹窗"), BYPASS("无视勿扰"),
}

data class MessageQuery(
    val text: String = "",
    val sort: MessageSort = MessageSort.NEWEST,
    val read: ReadFilter = ReadFilter.ALL,
    val priority: Int? = null,
    val time: TimeFilter = TimeFilter.ALL,
    val delivery: DeliveryFilter = DeliveryFilter.ALL,
    val category: String = "",
    val topic: String = "",
) {
    fun activeFilterCount(includeRead: Boolean = true): Int = listOf(
        includeRead && read != ReadFilter.ALL,
        priority != null,
        time != TimeFilter.ALL,
        delivery != DeliveryFilter.ALL,
        topic.isNotEmpty(),
    ).count { it }
}

fun queryMessages(
    messages: List<MessageEntity>,
    query: MessageQuery,
    nowSeconds: Long = System.currentTimeMillis() / 1000,
): List<MessageEntity> = queryItems(messages, query, nowSeconds, { it }, { "" })

fun queryTimeline(
    rows: List<MessageWithTopic>,
    query: MessageQuery,
    nowSeconds: Long = System.currentTimeMillis() / 1000,
): List<MessageWithTopic> = queryItems(rows, query, nowSeconds, { it.msg }, { it.topicName })

private fun <T> queryItems(
    items: List<T>,
    query: MessageQuery,
    nowSeconds: Long,
    messageOf: (T) -> MessageEntity,
    topicOf: (T) -> String,
): List<T> {
    val needle = query.text.trim().lowercase(Locale.CHINA)
    val cutoff = cutoff(query.time, nowSeconds)
    return items.filter { item ->
        val message = messageOf(item)
        val topic = topicOf(item)
        (query.read == ReadFilter.ALL || message.read == (query.read == ReadFilter.READ)) &&
            (query.priority == null || message.priority == query.priority) &&
            (cutoff == null || message.time >= cutoff) &&
            (query.topic.isEmpty() || topic == query.topic) &&
            matchesCategory(message, query.category) &&
            matchesDelivery(message, query.delivery) &&
            (needle.isEmpty() || searchableText(message, topic).contains(needle))
    }.sortedWith(comparator(query.sort, messageOf))
}

private fun searchableText(message: MessageEntity, topic: String): String = listOf(
    message.title, message.message, message.tags, categorySegments(message.category).joinToString("\n"), topic,
).joinToString("\n").lowercase(Locale.CHINA)

private fun matchesCategory(message: MessageEntity, selected: String): Boolean {
    if (selected.isEmpty()) return true
    val path = categorySegments(message.category).joinToString("/")
    return path == selected || path.startsWith("$selected/")
}

private fun matchesDelivery(message: MessageEntity, filter: DeliveryFilter): Boolean = when (filter) {
    DeliveryFilter.ALL -> true
    DeliveryFilter.POPUP -> message.popup
    DeliveryFilter.SILENT -> !message.popup
    DeliveryFilter.BYPASS -> message.bypassDnd
}

private fun cutoff(filter: TimeFilter, nowSeconds: Long): Long? = when (filter) {
    TimeFilter.ALL -> null
    TimeFilter.DAYS_7 -> nowSeconds - 7 * 86_400
    TimeFilter.DAYS_30 -> nowSeconds - 30 * 86_400
    TimeFilter.TODAY -> Calendar.getInstance().run {
        timeInMillis = nowSeconds * 1000
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        timeInMillis / 1000
    }
}

private fun <T> comparator(sort: MessageSort, messageOf: (T) -> MessageEntity): Comparator<T> = Comparator { a, b ->
    val left = messageOf(a)
    val right = messageOf(b)
    when (sort) {
        MessageSort.NEWEST -> compareValuesBy(a, b, { -messageOf(it).time }, { messageOf(it).id })
        MessageSort.OLDEST -> compareValuesBy(a, b, { messageOf(it).time }, { messageOf(it).id })
        MessageSort.PRIORITY_DESC -> compareValuesBy(a, b, { -messageOf(it).priority }, { -messageOf(it).time })
        MessageSort.PRIORITY_ASC -> compareValuesBy(a, b, { messageOf(it).priority }, { -messageOf(it).time })
        MessageSort.TITLE -> {
            val title = (left.title.ifEmpty { left.message }).compareTo(right.title.ifEmpty { right.message }, ignoreCase = true)
            if (title != 0) title else right.time.compareTo(left.time)
        }
    }
}
