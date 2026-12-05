dependencies {
    implementation(project(":chat"))
    implementation(project(":session"))
    runtimeOnly(libs.slf4j.nop)
}

val examples = mapOf(
    "runChannel" to ("ChannelExampleKt" to "채널 정보와 방송 상태를 조회해요. 인자: <채널 ID>"),
    "runLiveWatch" to ("LiveWatchExampleKt" to "방송 시작과 종료를 감시해요. 인자: <채널 ID> [확인 간격(초)]"),
    "runChat" to ("ChatExampleKt" to "채팅을 실시간으로 출력해요. 인자: <채널 ID>"),
    "runSession" to ("SessionExampleKt" to "공식 세션으로 내 방송 채팅·후원·구독을 받아요. API 키와 토큰 환경 변수가 필요해요."),
    "runMyChannel" to ("MyChannelExampleKt" to "내 채널 팔로워, 구독자, 설정을 조회해요. 토큰 환경 변수가 필요해요."),
    "runLogin" to ("LoginExampleKt" to "공식 OAuth로 로그인해요. 환경 변수 CHZZK_CLIENT_ID, CHZZK_CLIENT_SECRET이 필요해요."),
)

examples.forEach { (taskName, example) ->
    val (className, summary) = example
    tasks.register<JavaExec>(taskName) {
        group = "examples"
        description = summary
        classpath = sourceSets["main"].runtimeClasspath
        // 컴파일한 툴체인(JDK 25)으로 실행. 지정 안 하면 Gradle을 띄운 JDK로 실행돼서 버전이 안 맞음
        javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
        mainClass.set("io.github.mrjimin.chzzk4k.example.$className")
        standardInput = System.`in`
    }
}
