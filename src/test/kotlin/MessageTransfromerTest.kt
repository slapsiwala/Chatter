package com.chatter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MessageTransformerTest {

    @Test
    fun `serialize turns a message into json`() {
        val json = MessageTransformer.serialize(ServerMessage("chat", "Sahil", "hi", 1000))

        assertTrue(json.contains("\"from\":\"Sahil\""))
        assertTrue(json.contains("\"text\":\"hi\""))
    }

    @Test
    fun `deserialize reads valid json`() {
        val message = MessageTransformer.deserialize("""{"text":"hello"}""")
        assertEquals("hello", message?.text)
    }

    @Test
    fun `deserialize returns null for bad json`() {
        assertNull(MessageTransformer.deserialize("not json"))
    }
}