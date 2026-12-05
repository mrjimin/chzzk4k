package io.github.mrjimin.chzzk4k

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val JSON = headersOf(HttpHeaders.ContentType, "application/json")

private fun chzzkReturning(body: String) =
    Chzzk { httpClient = HttpClient(MockEngine { respond(body, HttpStatusCode.OK, JSON) }) }

class ServiceTest {

    @Test
    fun `채널 조회는 모르는 필드를 무시한다`() = runTest {
        val chzzk = chzzkReturning(
            """{"code":200,"message":null,"content":{"channelId":"abc","channelName":"테스트","followerCount":3,"openLive":true,"newField":1}}""",
        )
        val channel = chzzk.channels.get("abc")
        assertEquals("abc", channel.channelId)
        assertEquals("테스트", channel.channelName)
        assertEquals(3, channel.followerCount)
        assertTrue(channel.isLive)
    }

    @Test
    fun `없는 채널은 NotFound`() = runTest {
        val chzzk = chzzkReturning("""{"code":200,"message":null,"content":null}""")
        assertFailsWith<ChzzkException.NotFound> { chzzk.channels.get("missing") }
    }

    @Test
    fun `방송 상태에서 isOnline을 계산한다`() = runTest {
        val chzzk = chzzkReturning(
            """{"code":200,"content":{"liveTitle":"제목","status":"OPEN","concurrentUserCount":10,"chatChannelId":"N1","tags":["a","b"]}}""",
        )
        val status = chzzk.lives.status("abc")
        assertTrue(status.isOnline)
        assertEquals(10, status.concurrentUserCount)
        assertEquals(listOf("a", "b"), status.tags)
    }

    @Test
    fun `chatChannelId가 null이면 ChatUnavailable`() = runTest {
        val chzzk = chzzkReturning("""{"code":200,"content":{"chatChannelId":null}}""")
        assertFailsWith<ChzzkException.ChatUnavailable> { chzzk.lives.chatChannelId("abc") }
    }

    @Test
    fun `이모티콘 팩은 채널 ID와 같은 팩만 고른다`() = runTest {
        val chzzk = chzzkReturning(
            """{"code":200,"content":{"subscriptionEmojiPacks":[
                {"emojiPackId":"other","emojiPackName":"x","emojis":[]},
                {"emojiPackId":"abc","emojiPackName":"mine","emojis":[{"emojiId":"e1","imageUrl":"u"}]}
            ]}}""",
        )
        val pack = chzzk.channels.emojiPack("abc")
        assertEquals("mine", pack?.emojiPackName)
        assertEquals("e1", pack?.emojis?.single()?.emojiId)
        assertNull(chzzkReturning("""{"code":200,"content":{"subscriptionEmojiPacks":[]}}""").channels.emojiPack("abc"))
    }

    @Test
    fun `익명으로 me를 부르면 NotLoggedIn`() = runTest {
        val chzzk = chzzkReturning("{}")
        assertFailsWith<ChzzkException.NotLoggedIn> { chzzk.users.me() }
    }

    @Test
    fun `OAuth만 있으면 OpenAPI users me를 쓴다`() = runTest {
        var path = ""
        val chzzk = Chzzk {
            oauth("token")
            httpClient = HttpClient(MockEngine { request ->
                path = request.url.encodedPath
                respond("""{"code":200,"content":{"channelId":"c1","nickname":"nick"}}""", HttpStatusCode.OK, JSON)
            })
        }
        val user = chzzk.users.me()
        assertEquals("/open/v1/users/me", path)
        assertEquals("c1", user.userId)
        assertEquals("nick", user.nickname)
    }
}
