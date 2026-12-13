package br.gov.mt.pjc.opalab.features.sistema.services;

import br.gov.mt.pjc.opalab.features.bundles.enums.ModoPublicacaoEnum;
import br.gov.mt.pjc.opalab.features.bundles.services.BundleService;
import br.gov.mt.pjc.opalab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.opalab.features.sistema.enums.SituacaoPassoEnum;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Na subida: monta o bundle inicial (o OPA só sobe depois que o backend fica pronto, porque precisa
 * dele para ativar o bundle) e, numa thread separada, espera o OPA responder e roda o preparar com
 * retentativa e backoff. O backend fica UP sem depender do OPA.
 */
@ApplicationScoped
public class InicializadorLab {

    private static final Logger LOG = Logger.getLogger(InicializadorLab.class);
    private static final int TENTATIVAS = 60;

    @ConfigProperty(name = "lab.inicializar")
    boolean inicializar;

    @Inject
    BundleService bundles;

    @Inject
    OpaClient opa;

    @Inject
    PreparacaoService preparacao;

    private volatile Thread tarefa;

    void aoIniciar(@Observes StartupEvent evento) {
        try {
            bundles.publicar(ModoPublicacaoEnum.NORMAL);
            LOG.infof("Bundle inicial publicado: revisão %s", bundles.publicada().revisao());
        } catch (RuntimeException e) {
            LOG.errorf("Não foi possível montar o bundle inicial: %s", e.getMessage());
        }
        if (!inicializar) {
            LOG.info("lab.inicializar=false: o OPA e o OpenFGA não serão preparados automaticamente");
            return;
        }
        tarefa = Thread.ofVirtual().name("preparar-lab").start(this::prepararQuandoPronto);
    }

    void aoParar(@Observes ShutdownEvent evento) {
        if (tarefa != null) {
            tarefa.interrupt();
        }
    }

    private void prepararQuandoPronto() {
        for (int tentativa = 1; tentativa <= TENTATIVAS && !Thread.currentThread().isInterrupted(); tentativa++) {
            if (opa.responde()) {
                try {
                    PreparacaoDto resultado = preparacao.preparar();
                    long mudados = resultado.passos().stream()
                            .filter(passo -> !SituacaoPassoEnum.JA_EXISTIA.name().equals(passo.situacao())).count();
                    LOG.infof("Lab preparado: %d passos verificados, %d criados ou atualizados", resultado.passos().size(), mudados);
                    return;
                } catch (RuntimeException e) {
                    LOG.warnf("Preparação do lab falhou (tentativa %d de %d): %s", tentativa, TENTATIVAS, e.getMessage());
                }
            } else {
                LOG.infof("Aguardando o OPA em %s (tentativa %d de %d)", opa.url(), tentativa, TENTATIVAS);
            }
            try {
                Thread.sleep(Math.min(1000L * tentativa, 5000L));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        LOG.warn("O lab não foi preparado automaticamente. Use Preparar na tela Início.");
    }
}
