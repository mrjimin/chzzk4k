package io.github.mrjimin.chzzk4k

import io.github.mrjimin.chzzk4k.category.CategoryType
import io.github.mrjimin.chzzk4k.channel.ChannelRole
import io.github.mrjimin.chzzk4k.channel.SubscriberSort
import io.github.mrjimin.chzzk4k.chat.ChatAvailableGroup
import io.github.mrjimin.chzzk4k.chat.ChatSettings
import io.github.mrjimin.chzzk4k.internal.ChzzkJson
import io.github.mrjimin.chzzk4k.session.SessionEventType
import io.github.mrjimin.chzzk4k.session.SessionType
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val JSON = headersOf(HttpHeaders.ContentType, "application/json")

/** 마지막 요청을 기록하고 [content]를 봉투에 담아 돌려주는 테스트용 클라이언트 */
private class Recorder(content: String = "null", apiKey: Boolean = true, oauth: Boolean = true) {
    lateinit var request: HttpRequestData
    val body: String get() = (request.body as? TextContent)?.text.orEmpty()
    val chzzk = Chzzk {
        if (apiKey) apiKey("cid", "secret")
        if (oauth) oauth("token")
        httpClient = HttpClient(MockEngine { request ->
            this@Recorder.request = request
            respond("""{"code":200,"message":null,"content":$content}""", HttpStatusCode.OK, JSON)
        })
    }
}

class OpenApiServiceTest {

    @Test
    fun `팔로워는 페이지 정보와 함께 읽는다`() = runTest {
        val recorder = Recorder(
            """{"page":1,"totalCount":31,"totalPages":2,"data":[{"channelId":"c1","channelName":"n1","createdDate":"2024-01-01"}]}""",
        )
        val page = recorder.chzzk.channels.followers(page = 1, size = 30)

        assertEquals("/open/v1/channels/followers", recorder.request.url.encodedPath)
        assertEquals("1", recorder.request.url.parameters["page"])
        assertEquals("Bearer token", recorder.request.headers[HttpHeaders.Authorization])
        assertEquals("c1", page.items.single().channelId)
        assertEquals(31, page.totalCount)
        assertFalse(page.hasNext)
    }

    @Test
    fun `구독자 정렬과 관리자 역할을 매핑한다`() = runTest {
        val subscribers = Recorder("""{"data":[{"channelId":"c1","month":3,"tierNo":2}]}""")
        val subscriber = subscribers.chzzk.channels.subscribers(sort = SubscriberSort.LONGER).items.single()
        assertEquals("LONGER", subscribers.request.url.parameters["sort"])
        assertEquals(2, subscriber.tierNo)

        val managers = Recorder("""{"data":[{"managerChannelId":"m1","userRole":"STREAMING_CHAT_MANAGER"},{"managerChannelId":"m2","userRole":"NEW_ROLE"}]}""")
        val roles = managers.chzzk.channels.managers().map { it.userRole }
        assertEquals(listOf(ChannelRole.CHAT_MANAGER, null), roles)
    }

    @Test
    fun `OAuth가 필요한 API는 토큰이 없으면 요청 전에 실패한다`() = runTest {
        val recorder = Recorder(oauth = false)
        assertFailsWith<ChzzkException.NotLoggedIn> { recorder.chzzk.channels.followers() }
        assertFailsWith<IllegalArgumentException> { Recorder().chzzk.channels.followers(size = 51) }
    }

    @Test
    fun `팔로잉과 추천 채널은 쿠키 로그인이 필요하다`() = runTest {
        assertFailsWith<ChzzkException.UnsupportedAuth> { Recorder().chzzk.channels.followings() }

        var path = ""
        val chzzk = Chzzk {
            cookies("aut", "ses")
            httpClient = HttpClient(MockEngine { request ->
                path = request.url.encodedPath
                respond(
                    """{"code":200,"content":{"followingList":[{"channel":{"channelId":"c1","personalData":{"following":{"following":true,"notification":true}}}}]}}""",
                    HttpStatusCode.OK, JSON,
                )
            })
        }
        val following = chzzk.channels.followings().single()
        assertEquals("/service/v1/channels/followings", path)
        assertEquals(true, following.personalData?.following?.notification)
    }

    @Test
    fun `방송 설정 변경은 바꿀 필드만 PATCH로 보낸다`() = runTest {
        val recorder = Recorder()
        recorder.chzzk.lives.updateSetting(categoryType = CategoryType.GAME, tags = emptyList())

        assertEquals(HttpMethod.Patch, recorder.request.method)
        assertEquals("/open/v1/lives/setting", recorder.request.url.encodedPath)
        val body = ChzzkJson.parseToJsonElement(recorder.body).jsonObject
        assertEquals(setOf("categoryType", "tags"), body.keys)
        assertEquals("GAME", body["categoryType"]!!.jsonPrimitive.content)
        assertTrue(body["tags"]!!.jsonArray.isEmpty())
    }

    @Test
    fun `라이브 목록과 카테고리 검색은 API 키만 쓴다`() = runTest {
        val lives = Recorder("""{"data":[{"liveId":1,"liveTitle":"t","categoryType":"SPORTS","channelId":"c1"}],"page":{"next":"abc"}}""")
        val page = lives.chzzk.lives.list(size = 10)
        assertNull(lives.request.headers[HttpHeaders.Authorization])
        assertEquals("cid", lives.request.headers["Client-Id"])
        assertEquals(CategoryType.SPORTS, page.items.single().categoryType)
        assertEquals("abc", page.next)
        assertTrue(page.hasNext)

        val categories = Recorder("""{"data":[{"categoryType":"GAME","categoryId":"lol","categoryValue":"리그 오브 레전드"}]}""")
        val found = categories.chzzk.categories.search("리그 오브")
        assertEquals("리그 오브", categories.request.url.parameters["query"])
        assertEquals("lol", found.single().categoryId)
    }

    @Test
    fun `공식 채팅 전송과 설정 변경`() = runTest {
        val send = Recorder("""{"messageId":"m1"}""")
        assertEquals("m1", send.chzzk.chats.send("안녕"))
        assertTrue("\"message\":\"안녕\"" in send.body, send.body)
        assertFailsWith<IllegalArgumentException> { send.chzzk.chats.send("a".repeat(101)) }

        val settings = Recorder()
        settings.chzzk.chats.updateSettings(ChatSettings(chatAvailableGroup = ChatAvailableGroup.FOLLOWER, minFollowerMinute = 60))
        assertEquals(HttpMethod.Put, settings.request.method)
        val body = ChzzkJson.parseToJsonElement(settings.body).jsonObject
        assertEquals(6, body.size)
        assertEquals("FOLLOWER", body["chatAvailableGroup"]!!.jsonPrimitive.content)
        assertFailsWith<IllegalArgumentException> {
            settings.chzzk.chats.updateSettings(ChatSettings(chatSlowModeSec = 7))
        }
    }

    @Test
    fun `활동 제한 해제는 DELETE 본문에 대상을 담는다`() = runTest {
        val recorder = Recorder()
        recorder.chzzk.restrictions.removeTemporary("target", "chat")

        assertEquals(HttpMethod.Delete, recorder.request.method)
        assertEquals("/open/v1/temporary-restrict-channels", recorder.request.url.encodedPath)
        val body = ChzzkJson.parseToJsonElement(recorder.body).jsonObject
        assertEquals("target", body["targetChannelId"]!!.jsonPrimitive.content)
        assertEquals("chat", body["chatChannelId"]!!.jsonPrimitive.content)
    }

    @Test
    fun `세션 주소 발급과 이벤트 구독`() = runTest {
        val client = Recorder("""{"url":"https://ssio08.nchat.naver.com:443?auth=abc"}""")
        assertEquals("https://ssio08.nchat.naver.com:443?auth=abc", client.chzzk.sessions.createUrl(SessionType.CLIENT))
        assertEquals("/open/v1/sessions/auth/client", client.request.url.encodedPath)
        assertNull(client.request.headers[HttpHeaders.Authorization])

        val subscribe = Recorder()
        subscribe.chzzk.sessions.subscribe("key 1", SessionEventType.DONATION)
        assertEquals(HttpMethod.Post, subscribe.request.method)
        assertEquals("/open/v1/sessions/events/subscribe/donation", subscribe.request.url.encodedPath)
        assertEquals("key 1", subscribe.request.url.parameters["sessionKey"])
    }
}
