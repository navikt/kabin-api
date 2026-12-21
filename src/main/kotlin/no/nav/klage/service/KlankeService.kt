package no.nav.klage.service

import no.nav.klage.clients.klageunleashproxy.KlageUnleashProxyClient
import no.nav.klage.clients.klanke.Access
import no.nav.klage.clients.klanke.HandledInKabalInput
import no.nav.klage.clients.klanke.KlankeClient
import no.nav.klage.clients.klanke.KlankeSearchInput
import no.nav.klage.clients.klanke.SakFromKlanke
import no.nav.klage.util.TokenUtil
import no.nav.klage.util.getLogger
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono

@Service
class KlankeService(
    @Qualifier("klankeClient")
    private val klankeClient: KlankeClient,
    // Only present in dev, see KlankeClientConfiguration
    @Qualifier("klankeMockClient")
    private val klankeMockClient: KlankeClient?,
    private val klageUnleashProxyClient: KlageUnleashProxyClient,
    private val tokenUtil: TokenUtil,
) {
    companion object {
        @Suppress("JAVA_CLASS_ON_COMPANION")
        private val logger = getLogger(javaClass.enclosingClass)

        private const val USE_KLANKE_MOCK = "use-klanke-mock"
    }

    private fun clientFor(navIdent: String): KlankeClient {
        if (klankeMockClient != null && klageUnleashProxyClient.isEnabled(feature = USE_KLANKE_MOCK, navIdent = navIdent)) {
            logger.debug("Using klanke-mock for navident {}", navIdent)
            return klankeMockClient
        }
        return klankeClient
    }

    fun searchKlanke(input: KlankeSearchInput): Mono<List<SakFromKlanke>> =
        clientFor(navIdent = tokenUtil.getCurrentIdent()).searchKlanke(input = input)

    fun getSakAppAccess(
        sakId: String,
        saksbehandlerIdent: String,
    ): SakFromKlanke = clientFor(navIdent = saksbehandlerIdent).getSakAppAccess(sakId = sakId, saksbehandlerIdent = saksbehandlerIdent)

    fun checkAccess(): Access = clientFor(navIdent = tokenUtil.getCurrentIdent()).checkAccess()

    fun setToHandledInKabal(
        sakId: String,
        input: HandledInKabalInput,
    ) {
        clientFor(navIdent = tokenUtil.getCurrentIdent()).setToHandledInKabal(sakId = sakId, input = input)
    }
}
