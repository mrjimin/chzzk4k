package io.github.mrjimin.chzzk4k.chat.socket

import io.github.mrjimin.chzzk4k.chat.socket.ChatProtocol.ServerFrame
import io.github.mrjimin.chzzk4k.internal.ChzzkJson
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ChatProtocolTest {

    @Test
    fun `일반 채팅을 파싱하고 @OPEN 메시지는 건너뛴다`() {
        val text = """
            {"ver":"3","cmd":93101,"svcid":"game","cid":"N1","bdy":[
              {"uid":"@OPEN","msg":"입장","msgTypeCode":1,"ctime":1},
              {"uid":"u1","msg":"안녕","msgTypeCode":1,"ctime":1700000000000,
               "extras":"{\"osType\":\"PC\",\"emojis\":\"\"}",
               "profile":"{\"nickname\":\"nick\",\"userRoleCode\":\"common_user\",\"verifiedMark\":false}"}
            ]}
        """.trimIndent()

        val events = assertIs<ServerFrame.Events>(ChatProtocol.parse(text)).events

        val message = assertIs<ChatEvent.Message>(events.single()).message
        assertEquals("u1", message.userId)
        assertEquals("안녕", message.content)
        assertEquals("nick", message.profile?.nickname)
        assertEquals(1700000000000, message.createdAt.toEpochMilli())
    }

    @Test
    fun `후원과 미션 후원을 구분한다`() {
        fun donation(type: String) = """
            {"cmd":93102,"bdy":[{"uid":"u1","msg":"후원!","msgTypeCode":10,"ctime":1,
             "extras":"{\"payAmount\":1000,\"donationType\":\"$type\"}"}]}
        """.trimIndent()

        val normal = assertIs<ChatEvent.Donation>(
            assertIs<ServerFrame.Events>(ChatProtocol.parse(donation("CHAT"))).events.single(),
        )
        assertEquals(1000, normal.amount)
        assertFalse(normal.isMission)

        val mission = assertIs<ChatEvent.Donation>(
            assertIs<ServerFrame.Events>(ChatProtocol.parse(donation("MISSION"))).events.single(),
        )
        assertTrue(mission.isMission)
    }

    @Test
    fun `구독 메시지를 파싱한다`() {
        val text = """
            {"cmd":93101,"bdy":[{"uid":"u1","msg":"","msgTypeCode":11,"ctime":1,
             "extras":"{\"month\":3,\"tierName\":\"티어1\"}"}]}
        """.trimIndent()

        val subscription = assertIs<ChatEvent.Subscription>(assertIs<ServerFrame.Events>(ChatProtocol.parse(text)).events.single())
        assertEquals(3, subscription.months)
        assertEquals("티어1", subscription.tierName)
    }

    @Test
    fun `extras가 깨져 있어도 메시지는 살린다`() {
        val text = """{"cmd":93101,"bdy":[{"uid":"u1","msg":"hi","msgTypeCode":1,"ctime":1,"extras":"{broken"}]}"""
        val message = assertIs<ChatEvent.Message>(assertIs<ServerFrame.Events>(ChatProtocol.parse(text)).events.single())
        assertEquals("hi", message.message.content)
        assertEquals(null, message.message.extras)
    }

    @Test
    fun `핸드셰이크 응답과 핑을 파싱한다`() {
        assertEquals(ServerFrame.Connected("sid-1"), ChatProtocol.parse("""{"cmd":10100,"retCode":0,"bdy":{"sid":"sid-1"}}"""))
        assertEquals(ServerFrame.ConnectRejected(3, "denied"), ChatProtocol.parse("""{"cmd":10100,"retCode":3,"retMsg":"denied"}"""))
        assertEquals(ServerFrame.Ping, ChatProtocol.parse("""{"cmd":0,"ver":"3"}"""))
        assertEquals(ServerFrame.Ignored, ChatProtocol.parse("""{"cmd":10000}"""))
    }

    @Test
    fun `보내는 프레임 형식`() {
        val connect = ChzzkJson.parseToJsonElement(ChatProtocol.connectFrame("N1", "tok", "uid", canSend = false)).jsonObject
        assertEquals("100", connect["cmd"]!!.jsonPrimitive.content)
        assertEquals("N1", connect["cid"]!!.jsonPrimitive.content)
        assertEquals("READ", connect["bdy"]!!.jsonObject["auth"]!!.jsonPrimitive.content)
        assertEquals("tok", connect["bdy"]!!.jsonObject["accTkn"]!!.jsonPrimitive.content)

        val send = ChzzkJson.parseToJsonElement(
            ChatProtocol.sendChatFrame("N1", "chan", "sid-1", "안녕", 123L),
        ).jsonObject
        assertEquals("3101", send["cmd"]!!.jsonPrimitive.content)
        assertEquals("sid-1", send["sid"]!!.jsonPrimitive.content)
        val body = send["bdy"]!!.jsonObject
        assertEquals("안녕", body["msg"]!!.jsonPrimitive.content)
        assertTrue(body["extras"]!!.jsonPrimitive.content.contains(""""streamingChannelId":"chan""""))
    }

    @Test
    fun `채팅 서버 번호는 1에서 9 사이`() {
        assertEquals(1, ChatSocket.chatServerNumber("0123456789"))
        assertEquals(2, ChatSocket.chatServerNumber("a"))
        assertTrue(ChatSocket.chatServerNumber("bdc57cc4217173f0e89f63fba2f1c6e5") in 1..9)
    }

    @Test
    fun `최근 채팅 요청과 응답`() {
        val request = ChzzkJson.parseToJsonElement(ChatProtocol.recentChatFrame("N1", "sid-1", 50)).jsonObject
        assertEquals("5101", request["cmd"]!!.jsonPrimitive.content)
        assertEquals("sid-1", request["sid"]!!.jsonPrimitive.content)
        assertEquals("50", request["bdy"]!!.jsonObject["recentMessageCount"]!!.jsonPrimitive.content)

        val text = """
            {"cmd":15101,"bdy":{"userCount":7,"messageList":[
              {"userId":"@OPEN","content":"입장","messageTypeCode":1,"createTime":1},
              {"userId":"u1","content":"예전 채팅","messageTypeCode":1,"createTime":1700000000000},
              {"userId":"u2","content":"후원","messageTypeCode":10,"createTime":2,"extras":"{\"payAmount\":500}"}
            ]}}
        """.trimIndent()
        val recent = assertIs<ServerFrame.RecentChats>(ChatProtocol.parse(text)).recentChats

        assertEquals(7, recent.userCount)
        assertEquals(2, recent.events.size)
        assertEquals("예전 채팅", assertIs<ChatEvent.Message>(recent.events[0]).message.content)
        assertEquals(500, assertIs<ChatEvent.Donation>(recent.events[1]).amount)
    }
}
