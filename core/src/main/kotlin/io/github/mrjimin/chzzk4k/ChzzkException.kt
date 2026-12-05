package io.github.mrjimin.chzzk4k

/** chzzk4k 예외의 부모 */
sealed class ChzzkException(message: String, cause: Throwable? = null) : RuntimeException(message, cause) {

    /** 로그인이 필요한 기능을 익명으로 호출 */
    class NotLoggedIn(message: String) : ChzzkException(message)

    /** 필요한 인증 수단(OAuth 토큰, 쿠키, API 키) 없음 */
    class UnsupportedAuth(message: String) : ChzzkException(message)

    /** OAuth 로그인 실패 (거부, 시간 초과) */
    class OAuth(message: String, cause: Throwable? = null) : ChzzkException(message, cause)

    /**
     * 인증 실패로 거절됨
     *
     * @property status HTTP 상태 코드 (401, 403)
     */
    class Unauthorized(message: String, val status: Int) : ChzzkException(message)

    /** 대상 없음 */
    class NotFound(message: String) : ChzzkException(message)

    /**
     * 그 밖의 API 오류
     *
     * @property status HTTP 상태 코드
     * @property code 응답 봉투의 `code`
     * @property body 응답 본문 원문
     */
    class Api(val status: Int, val code: Int?, val body: String?, message: String? = null) :
        ChzzkException(message ?: "Request failed (status=$status, code=$code): ${body?.take(300)}")

    /** 채팅 연결에 필요한 정보(채팅 채널 ID, 토큰)를 얻지 못함 */
    class ChatUnavailable(message: String) : ChzzkException(message)

    /**
     * 채팅 서버가 연결 거절. 재시도해도 같아서 재연결 안 함
     *
     * @property returnCode 서버의 `retCode`
     * @property returnMessage 서버의 `retMsg`
     */
    class ChatRejected(val returnCode: Int, val returnMessage: String?) :
        ChzzkException("Failed to connect to chat: $returnCode ${returnMessage.orEmpty()}")

    /** 세션 소켓 연결 실패 */
    class SessionUnavailable(message: String, cause: Throwable? = null) : ChzzkException(message, cause)
}
