package io.github.mrjimin.chzzk4k.session

import io.github.mrjimin.chzzk4k.ChzzkException
import io.github.mrjimin.chzzk4k.Page
import io.github.mrjimin.chzzk4k.internal.ChzzkHttp
import io.github.mrjimin.chzzk4k.internal.ChzzkUrls
import io.github.mrjimin.chzzk4k.internal.RawPage
import io.github.mrjimin.chzzk4k.internal.decode
import io.github.mrjimin.chzzk4k.internal.requireSize
import io.github.mrjimin.chzzk4k.internal.stringField

/** 공식 세션 HTTP API (`chzzk.sessions`). 소켓 연결은 session 모듈의 `chzzk.sessionSocket()` */
class SessionService internal constructor(private val http: ChzzkHttp) {

    /** 소켓 연결 주소 발급. [SessionType.USER]는 OAuth, [SessionType.CLIENT]는 API 키 */
    suspend fun createUrl(type: SessionType): String {
        val content = when (type) {
            SessionType.USER -> {
                http.requireOAuth("create a user session")
                http.get("$SESSIONS_URL/auth")
            }
            SessionType.CLIENT -> {
                http.requireApiKey("create a client session")
                http.get("$SESSIONS_URL/auth/client", withAccessToken = false)
            }
        }
        return content.stringField("url") ?: throw ChzzkException.SessionUnavailable("The session url is missing")
    }

    /** 최근 90일 세션 목록 */
    suspend fun list(type: SessionType, page: Int = 0, size: Int = DEFAULT_SIZE): Page<SessionInfo> {
        requireSize(size, 1..MAX_SIZE)
        val content = when (type) {
            SessionType.USER -> {
                http.requireOAuth("fetch user sessions")
                http.get(ChzzkUrls.withQuery(SESSIONS_URL, "page" to page, "size" to size))
            }
            SessionType.CLIENT -> {
                http.requireApiKey("fetch client sessions")
                http.get(ChzzkUrls.withQuery("$SESSIONS_URL/client", "page" to page, "size" to size), withAccessToken = false)
            }
        }
        return content.decode<RawPage<SessionInfo>>().toPage()
    }

    /** 세션에 [eventType] 이벤트 구독 (OAuth) */
    suspend fun subscribe(sessionKey: String, eventType: SessionEventType) {
        http.requireOAuth("subscribe to session events")
        http.post(eventUrl("subscribe", sessionKey, eventType))
    }

    /** 세션의 [eventType] 이벤트 구독 취소 (OAuth) */
    suspend fun unsubscribe(sessionKey: String, eventType: SessionEventType) {
        http.requireOAuth("unsubscribe from session events")
        http.post(eventUrl("unsubscribe", sessionKey, eventType))
    }

    private fun eventUrl(action: String, sessionKey: String, eventType: SessionEventType): String =
        ChzzkUrls.withQuery("$SESSIONS_URL/events/$action/${eventType.name.lowercase()}", "sessionKey" to sessionKey)

    private companion object {
        const val SESSIONS_URL = "${ChzzkUrls.OPEN_API}/open/v1/sessions"
        const val DEFAULT_SIZE = 20
        const val MAX_SIZE = 50
    }
}
