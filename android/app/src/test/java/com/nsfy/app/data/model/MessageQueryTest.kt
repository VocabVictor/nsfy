package com.nsfy.app.data.model

import com.nsfy.app.data.db.MessageWithTopic
import org.junit.Assert.assertEquals
import org.junit.Test

class MessageQueryTest {
    private fun message(
        id: String,
        time: Long,
        title: String = "",
        body: String = "",
        priority: Int = 3,
        tags: String = "",
        category: String = "[]",
        popup: Boolean = false,
        bypass: Boolean = false,
        read: Boolean = false,
    ) = MessageEntity(id, "topic", time, title, body, priority, tags, category, popup, bypass, read)

    @Test
    fun `search covers all displayed metadata`() {
        val rows = listOf(
            MessageWithTopic(message("title", 1, title = "Build complete"), "alerts", "server"),
            MessageWithTopic(message("body", 2, body = "数据库备份"), "alerts", "server"),
            MessageWithTopic(message("tag", 3, tags = "release"), "alerts", "server"),
            MessageWithTopic(message("category", 4, category = "[\"AI助手\",\"Codex\"]"), "alerts", "server"),
            MessageWithTopic(message("topic", 5), "agent-events", "server"),
        )
        mapOf("BUILD" to "title", "备份" to "body", "release" to "tag", "codex" to "category", "agent-events" to "topic")
            .forEach { (text, id) -> assertEquals(listOf(id), queryTimeline(rows, MessageQuery(text = text)).map { it.msg.id }) }
    }

    @Test
    fun `filters compose and sorting modes remain deterministic`() {
        val now = 2_000_000L
        val rows = listOf(
            MessageWithTopic(message("match", now - 10, priority = 5, category = "[\"AI助手\",\"Codex\"]", popup = true, bypass = true, read = true), "agents", "server"),
            MessageWithTopic(message("other", now - 20, priority = 4), "alerts", "server"),
        )
        val filtered = queryTimeline(rows, MessageQuery(
            read = ReadFilter.READ, priority = 5, time = TimeFilter.TODAY,
            delivery = DeliveryFilter.BYPASS, category = "AI助手", topic = "agents",
        ), now)
        assertEquals(listOf("match"), filtered.map { it.msg.id })

        val values = listOf(
            message("b", 10, title = "乙", priority = 2),
            message("a", 20, title = "甲", priority = 5),
            message("c", 30, title = "丙", priority = 5),
        )
        assertEquals(listOf("c", "a", "b"), queryMessages(values, MessageQuery(sort = MessageSort.NEWEST)).map { it.id })
        assertEquals(listOf("b", "a", "c"), queryMessages(values, MessageQuery(sort = MessageSort.OLDEST)).map { it.id })
        assertEquals(listOf("c", "a", "b"), queryMessages(values, MessageQuery(sort = MessageSort.PRIORITY_DESC)).map { it.id })
        assertEquals(listOf("b", "c", "a"), queryMessages(values, MessageQuery(sort = MessageSort.PRIORITY_ASC)).map { it.id })
    }
}
