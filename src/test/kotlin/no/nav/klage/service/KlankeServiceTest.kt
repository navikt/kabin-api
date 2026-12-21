package no.nav.klage.service

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import no.nav.klage.clients.klageunleashproxy.KlageUnleashProxyClient
import no.nav.klage.clients.klanke.HandledInKabalInput
import no.nav.klage.clients.klanke.KlankeClient
import no.nav.klage.clients.klanke.KlankeSearchInput
import no.nav.klage.util.TokenUtil
import org.junit.jupiter.api.Test
import java.time.LocalDate

class KlankeServiceTest {
    private val klankeClient = mockk<KlankeClient>(relaxed = true)
    private val klankeMockClient = mockk<KlankeClient>(relaxed = true)
    private val klageUnleashProxyClient = mockk<KlageUnleashProxyClient>()
    private val tokenUtil = mockk<TokenUtil> { every { getCurrentIdent() } returns "Z999999" }

    private fun klankeService(klankeMockClient: KlankeClient?) =
        KlankeService(
            klankeClient = klankeClient,
            klankeMockClient = klankeMockClient,
            klageUnleashProxyClient = klageUnleashProxyClient,
            tokenUtil = tokenUtil,
        )

    @Test
    fun `uses klanke-mock when mock client exists and flag is on`() {
        every { klageUnleashProxyClient.isEnabled(feature = "use-klanke-mock", navIdent = "Z999999") } returns true

        klankeService(klankeMockClient = klankeMockClient).getSakAppAccess(sakId = "1", saksbehandlerIdent = "Z999999")

        verify(exactly = 1) { klankeMockClient.getSakAppAccess(sakId = "1", saksbehandlerIdent = "Z999999") }
        verify(exactly = 0) { klankeClient.getSakAppAccess(sakId = any(), saksbehandlerIdent = any()) }
    }

    @Test
    fun `uses real Klanke when mock client exists and flag is off`() {
        every { klageUnleashProxyClient.isEnabled(feature = "use-klanke-mock", navIdent = "Z999999") } returns false

        klankeService(klankeMockClient = klankeMockClient).getSakAppAccess(sakId = "1", saksbehandlerIdent = "Z999999")

        verify(exactly = 1) { klankeClient.getSakAppAccess(sakId = "1", saksbehandlerIdent = "Z999999") }
        verify(exactly = 0) { klankeMockClient.getSakAppAccess(sakId = any(), saksbehandlerIdent = any()) }
    }

    @Test
    fun `uses real Klanke without asking Unleash when there is no mock client, as in prod`() {
        klankeService(klankeMockClient = null).getSakAppAccess(sakId = "1", saksbehandlerIdent = "Z999999")

        verify(exactly = 1) { klankeClient.getSakAppAccess(sakId = "1", saksbehandlerIdent = "Z999999") }
        verify(exactly = 0) { klageUnleashProxyClient.isEnabled(feature = any(), navIdent = any()) }
    }

    @Test
    fun `searches all sakstyper for muligheter in one call`() {
        klankeService(klankeMockClient = null).getMuligheterFromInfotrygdAsMono(fnr = "12345678910")

        verify(exactly = 1) {
            klankeClient.searchKlanke(
                input = KlankeSearchInput(fnr = "12345678910", sakstyper = listOf("KLAGE", "KLAGE_TILBAKEBETALING", "ANKE")),
            )
        }
    }

    @Test
    fun `sends frist as date when setting sak to handled in Kabal`() {
        klankeService(klankeMockClient = null).setToHandledInKabal(sakId = "1", frist = LocalDate.of(2027, 3, 4))

        verify(exactly = 1) {
            klankeClient.setToHandledInKabal(sakId = "1", input = HandledInKabalInput(frist = LocalDate.of(2027, 3, 4)))
        }
    }
}
