package no.nav.klage.clients.klanke

import no.nav.klage.util.TokenUtil
import no.nav.klage.util.getLogger
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.bodyToMono
import reactor.core.publisher.Mono

// Created in KlankeClientConfiguration, once for the real Klanke and, in dev, once for klanke-mock.
class KlankeClient(
    private val klankeWebClient: WebClient,
    private val tokenUtil: TokenUtil,
    // false for klanke-mock, which does not validate tokens and should not receive tokens meant for Klanke
    private val sendTokens: Boolean,
) {
    companion object {
        @Suppress("JAVA_CLASS_ON_COMPANION")
        private val logger = getLogger(javaClass.enclosingClass)
    }

    fun searchKlanke(input: KlankeSearchInput): Mono<List<SakFromKlanke>> =
        klankeWebClient
            .post()
            .uri("/rest/saker")
            .headers { if (sendTokens) it.setBearerAuth(tokenUtil.getOnBehalfOfTokenWithKlankeScope()) }
            .bodyValue(input)
            .retrieve()
            .bodyToMono<List<SakFromKlanke>>()

    fun getSakAppAccess(
        sakId: String,
        saksbehandlerIdent: String,
    ): SakFromKlanke =
        klankeWebClient
            .post()
            .uri { it.path("/rest/saker/{sakId}").build(sakId) }
            .headers { if (sendTokens) it.setBearerAuth(tokenUtil.getMaskinTilMaskinTokenWithKlankeScope()) }
            .bodyValue(
                GetSakAppAccessInput(
                    saksbehandlerIdent = saksbehandlerIdent,
                ),
            ).retrieve()
            .bodyToMono<SakFromKlanke>()
            .block()
            ?: throw RuntimeException("Empty result")

    fun checkAccess(): Access =
        klankeWebClient
            .get()
            .uri { it.path("/rest/access").build() }
            .headers { if (sendTokens) it.setBearerAuth(tokenUtil.getOnBehalfOfTokenWithKlankeScope()) }
            .retrieve()
            .bodyToMono<Access>()
            .block()
            ?: throw RuntimeException("Empty result")

    fun setToHandledInKabal(
        sakId: String,
        input: HandledInKabalInput,
    ) {
        klankeWebClient
            .post()
            .uri { it.path("/rest/saker/{sakId}/handledinkabal").build(sakId) }
            .headers { if (sendTokens) it.setBearerAuth(tokenUtil.getOnBehalfOfTokenWithKlankeScope()) }
            .bodyValue(input)
            .retrieve()
            .bodyToMono<Unit>()
            .block()
    }
}
