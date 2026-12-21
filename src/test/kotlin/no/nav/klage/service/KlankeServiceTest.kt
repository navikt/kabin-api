package no.nav.klage.service

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import no.nav.klage.clients.klageunleashproxy.KlageUnleashProxyClient
import no.nav.klage.clients.klanke.KlankeClient
import org.junit.jupiter.api.Test

class KlankeServiceTest {
    private val klankeClient = mockk<KlankeClient>(relaxed = true)
    private val klankeMockClient = mockk<KlankeClient>(relaxed = true)
    private val klageUnleashProxyClient = mockk<KlageUnleashProxyClient>()

    private fun klankeService(klankeMockClient: KlankeClient?) =
        KlankeService(
            klankeClient = klankeClient,
            klankeMockClient = klankeMockClient,
            klageUnleashProxyClient = klageUnleashProxyClient,
            tokenUtil = mockk(),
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
}
