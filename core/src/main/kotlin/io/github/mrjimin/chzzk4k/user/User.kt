package io.github.mrjimin.chzzk4k.user

/**
 * 로그인한 사용자. OAuth로만 로그인하면 [userId], [nickname]만 채워짐
 *
 * @property userId 사용자 ID. OAuth면 채널 ID
 * @property nickname 닉네임
 * @property profileImageUrl 프로필 이미지 주소
 * @property hasProfile 치지직 프로필이 있으면 true
 * @property verifiedMark 인증 마크가 있으면 true
 * @property loggedIn 서버가 로그인 상태로 보면 true
 */
data class User(
    val userId: String?,
    val nickname: String?,
    val profileImageUrl: String? = null,
    val hasProfile: Boolean = false,
    val verifiedMark: Boolean = false,
    val loggedIn: Boolean = true,
)
