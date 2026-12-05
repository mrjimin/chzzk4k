package io.github.mrjimin.chzzk4k.session.socket

import io.github.mrjimin.chzzk4k.internal.decode
import io.github.mrjimin.chzzk4k.session.socket.SocketIoProtocol.Packet
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SocketIoProtocolTest {

    @Test
    fun `세션 주소를 Socket_IO WebSocket 주소로 바꾼다`() {
        val url = SocketIoProtocol.webSocketUrl("https://ssio08.nchat.naver.com:443?auth=TOKEN")
        assertEquals("wss://ssio08.nchat.naver.com/socket.io/?auth=TOKEN&EIO=3&transport=websocket", url)
    }

    @Test
    fun `Engine_IO 패킷을 해석한다`() {
        assertEquals(
            Packet.Open(25000, 5000),
            SocketIoProtocol.parse("""0{"sid":"abc","upgrades":[],"pingInterval":25000,"pingTimeout":5000}"""),
        )
        assertEquals(Packet.Ping, SocketIoProtocol.parse("2"))
        assertEquals(Packet.Pong, SocketIoProtocol.parse("3"))
        assertEquals(Packet.Connected, SocketIoProtocol.parse("40"))
        assertEquals(Packet.Disconnected, SocketIoProtocol.parse("41"))
        assertEquals(Packet.Error("\"bad\""), SocketIoProtocol.parse("44\"bad\""))
    }

    @Test
    fun `이벤트 인자가 객체든 JSON 문자열이든 똑같이 읽는다`() {
        val asObject = assertIs<Packet.Event>(
            SocketIoProtocol.parse("""42["SYSTEM",{"type":"connected","data":{"sessionKey":"k1"}}]"""),
        )
        val asString = assertIs<Packet.Event>(
            SocketIoProtocol.parse("""42["SYSTEM","{\"type\":\"connected\",\"data\":{\"sessionKey\":\"k1\"}}"]"""),
        )
        assertEquals("SYSTEM", asObject.name)
        assertEquals(asObject, asString)
        assertEquals("k1", asObject.data!!.jsonObject["data"]!!.jsonObject["sessionKey"]!!.jsonPrimitive.content)
    }

    @Test
    fun `후원 금액이 문자열로 와도 숫자로 읽는다`() {
        val event = assertIs<Packet.Event>(
            SocketIoProtocol.parse(
                """42["DONATION",{"donationType":"CHAT","channelId":"c1","donatorChannelId":"d1","donatorNickname":"닉","payAmount":"1000","donationText":"응원"}]""",
            ),
        )
        val donation = event.data!!.decode<SessionDonation>()
        assertEquals(1000, donation.payAmount)
        assertEquals("응원", donation.donationText)
    }

    @Test
    fun `채팅 이벤트를 읽는다`() {
        val event = assertIs<Packet.Event>(
            SocketIoProtocol.parse(
                """42["CHAT",{"channelId":"c1","senderChannelId":"s1","chatChannelId":"N1","profile":{"nickname":"닉","badges":[{"imageUrl":"b"}],"verifiedMark":false},"userRoleCode":"common_user","content":"안녕","emojis":{},"messageTime":1700000000000}]""",
            ),
        )
        val chat = event.data!!.decode<SessionChat>()
        assertEquals("안녕", chat.content)
        assertEquals("b", chat.profile?.badges?.single()?.imageUrl)
        assertEquals(1700000000000, chat.messageTime)
    }
}
