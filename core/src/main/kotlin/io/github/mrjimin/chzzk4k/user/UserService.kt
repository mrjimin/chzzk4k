package io.github.mrjimin.chzzk4k.user

import io.github.mrjimin.chzzk4k.internal.ChzzkHttp
import io.github.mrjimin.chzzk4k.internal.ChzzkUrls
import io.github.mrjimin.chzzk4k.internal.decode
import io.github.mrjimin.chzzk4k.internal.orNotFound
import kotlinx.serialization.Serializable

/** 로그인한 사용자 조회 (`chzzk.users`) */
class UserService internal constructor(private val http: ChzzkHttp) {

    /** 지금 로그인한 사용자. OAuth만 있으면 OpenAPI, 쿠키가 있으면 비공식 API */
    suspend fun me(): User {
        http.requireLogin("fetch the logged-in user")
        return if (http.isOAuthOnly) {
            http.get("${ChzzkUrls.OPEN_API}/open/v1/users/me")
                .orNotFound(USER_NOT_FOUND)
                .decode<OpenApiUser>()
                .toUser()
        } else {
            http.get("${ChzzkUrls.GAME_API}/v1/user/getUserStatus")
                .orNotFound(USER_NOT_FOUND)
                .decode<CookieUserStatus>()
                .toUser()
        }
    }

    private companion object {
        const val USER_NOT_FOUND = "Failed to fetch the user"
    }
}

/** `getUserStatus` 응답 원본 */
@Serializable
internal data class CookieUserStatus(
    val hasProfile: Boolean = false,
    val userIdHash: String? = null,
    val nickname: String? = null,
    val profileImageUrl: String? = null,
    val verifiedMark: Boolean = false,
    val loggedIn: Boolean = false,
) {
    /** [User]로 변환 */
    fun toUser() = User(
        userId = userIdHash,
        nickname = nickname,
        profileImageUrl = profileImageUrl,
        hasProfile = hasProfile,
        verifiedMark = verifiedMark,
        loggedIn = loggedIn,
    )
}

/** `/open/v1/users/me` 응답 원본 */
@Serializable
internal data class OpenApiUser(
    val channelId: String? = null,
    val nickname: String? = null,
) {
    /** [User]로 변환. 사용자 ID 자리에 채널 ID */
    fun toUser() = User(userId = channelId, nickname = nickname, hasProfile = nickname != null)
}
