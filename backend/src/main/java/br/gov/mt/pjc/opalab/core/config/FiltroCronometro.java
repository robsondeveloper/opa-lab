package br.gov.mt.pjc.opalab.core.config;

import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import jakarta.inject.Inject;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;

/**
 * Marca o início de cada requisição para que {@code duracaoMs} meça a requisição inteira.
 */
public class FiltroCronometro {

    @Inject
    RegistroChamadas registroChamadas;

    @ServerRequestFilter
    public void iniciarCronometro() {
        registroChamadas.iniciar();
    }
}
