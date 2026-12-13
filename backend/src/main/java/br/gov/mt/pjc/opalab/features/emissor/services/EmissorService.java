package br.gov.mt.pjc.opalab.features.emissor.services;

import br.gov.mt.pjc.opalab.features.emissor.dtos.ChaveEmissorDto;
import br.gov.mt.pjc.opalab.features.emissor.dtos.ChavesEmissorDto;
import br.gov.mt.pjc.opalab.features.emissor.dtos.EmitirTokenDto;
import br.gov.mt.pjc.opalab.features.emissor.dtos.TokenEmitidoDto;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.util.CliUtils;
import br.gov.mt.pjc.opalab.shared.util.MascaraUtils;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jose4j.jwk.JsonWebKey;
import org.jose4j.jwk.JsonWebKeySet;
import org.jose4j.jwk.RsaJsonWebKey;
import org.jose4j.jwk.RsaJwkGenerator;
import org.jose4j.jws.AlgorithmIdentifiers;
import org.jose4j.jws.JsonWebSignature;
import org.jose4j.jwt.JwtClaims;
import org.jose4j.jwt.NumericDate;
import org.jose4j.lang.JoseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mini-emissor de JWT: faz o papel do Keycloak para o OPA validar tokens sem precisar do keycloak-lab
 * rodando. Gera um par RSA na subida (só em memória), publica a JWKS e assina tokens RS256 com o mesmo
 * layout de claims do Keycloak ({@code realm_access.roles}, {@code preferred_username}, {@code aud}, {@code azp}).
 */
@ApplicationScoped
public class EmissorService {

    public static final String IDENTIDADE = "emissor do lab";

    @ConfigProperty(name = "lab.emissor.issuer")
    String issuer;

    @ConfigProperty(name = "lab.backend.url-interna")
    String urlInterna;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    /** Chaves publicadas, a atual por último. A anterior continua na JWKS depois de rotacionar. */
    private final List<ChaveRsa> chaves = new CopyOnWriteArrayList<>();
    /**
     * Identifica esta instância do backend na URL da JWKS. O http.send do OPA guarda a JWKS em cache
     * pela URL: com uma instância nova (outra chave), a URL muda e o cache antigo não atrapalha.
     */
    private final String instancia = UUID.randomUUID().toString().substring(0, 8);
    private int sequencia;

    @PostConstruct
    void inicializar() {
        chaves.add(gerar());
    }

    public String issuer() {
        return issuer;
    }

    public String jwksUrlInterna() {
        return urlInterna + "/v1/emissor/jwks.json?instancia=" + instancia;
    }

    public String kidAtual() {
        return chaves.getLast().jwk().getKeyId();
    }

    public int quantidadeChaves() {
        return chaves.size();
    }

    /** JWKS crua (só as partes públicas), no formato que o OPA e qualquer biblioteca JOSE entendem. */
    public String jwks() {
        List<JsonWebKey> publicas = new ArrayList<>();
        chaves.forEach(chave -> publicas.add(chave.jwk()));
        return new JsonWebKeySet(publicas).toJson(JsonWebKey.OutputControlLevel.PUBLIC_ONLY);
    }

    public ResultadoDto<ChavesEmissorDto> chaves() {
        return registro.resultado(estado());
    }

    public ResultadoDto<TokenEmitidoDto> emitir(EmitirTokenDto pedido) {
        long inicio = System.nanoTime();
        ChaveRsa chave = chaves.getLast();
        Instant agora = Instant.now();
        Instant expira = agora.plusSeconds(pedido.getTtlSegundos());

        JwtClaims claims = new JwtClaims();
        claims.setIssuer(issuer);
        claims.setSubject(UUID.nameUUIDFromBytes(pedido.getUsuario().getBytes()).toString());
        claims.setAudience(pedido.getAud() == null || pedido.getAud().isBlank() ? Lab.AUDIENCIA : pedido.getAud());
        claims.setExpirationTime(NumericDate.fromSeconds(expira.getEpochSecond()));
        claims.setIssuedAt(NumericDate.fromSeconds(agora.getEpochSecond()));
        claims.setGeneratedJwtId();
        claims.setClaim("typ", "Bearer");
        claims.setClaim("azp", Lab.AZP);
        claims.setClaim("preferred_username", pedido.getUsuario());
        if (pedido.getDepartamento() != null && !pedido.getDepartamento().isBlank()) {
            claims.setClaim("departamento", pedido.getDepartamento());
        }
        claims.setClaim("realm_access", Map.of("roles", pedido.getPapeis()));

        String token = assinar(claims.toJson(), chave);
        String[] partes = token.split("\\.");
        JsonNode cabecalho = json.readTree(java.util.Base64.getUrlDecoder().decode(partes[0]));
        JsonNode payload = json.readTree(java.util.Base64.getUrlDecoder().decode(partes[1]));
        TokenEmitidoDto dados = new TokenEmitidoDto(token, chave.jwk().getKeyId(), expira, cabecalho, payload);

        ObjectNode corpoPedido = json.valueToTree(pedido);
        ObjectNode resposta = json.createObjectNode();
        resposta.put("token", MascaraUtils.mascarar(token));
        resposta.set("cabecalho", cabecalho);
        resposta.set("payload", payload);
        registrar("ASSINAR", "kid " + chave.jwk().getKeyId(),
                CliUtils.curl("POST", Lab.BACKEND_HOST + "/v1/emissor/tokens", List.of(), corpoPedido),
                corpoPedido.toString(), resposta.toString(), inicio);
        return registro.resultado(dados);
    }

    public ResultadoDto<ChavesEmissorDto> rotacionar() {
        long inicio = System.nanoTime();
        ChaveRsa nova = gerar();
        chaves.add(nova);
        // Mantém só a atual e a anterior (tokens antigos seguem válidos até expirar)
        while (chaves.size() > 2) {
            chaves.removeFirst();
        }
        ChavesEmissorDto estado = estado();
        registrar("ROTACIONAR", "kid " + nova.jwk().getKeyId(),
                "curl -s -X POST " + Lab.BACKEND_HOST + "/v1/emissor/chaves/rotacionar", null,
                json.valueToTree(estado).toString(), inicio);
        return registro.resultado(estado);
    }

    private ChavesEmissorDto estado() {
        List<ChaveEmissorDto> lista = new ArrayList<>();
        String atual = kidAtual();
        for (int i = chaves.size() - 1; i >= 0; i--) {
            ChaveRsa chave = chaves.get(i);
            lista.add(new ChaveEmissorDto(chave.jwk().getKeyId(), chave.criadaEm(), chave.jwk().getKeyId().equals(atual)));
        }
        return new ChavesEmissorDto(issuer, jwksUrlInterna(), atual, lista);
    }

    private synchronized ChaveRsa gerar() {
        try {
            RsaJsonWebKey jwk = RsaJwkGenerator.generateJwk(2048);
            jwk.setKeyId("lab-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + instancia.substring(0, 4) + "-" + (++sequencia));
            jwk.setAlgorithm(AlgorithmIdentifiers.RSA_USING_SHA256);
            jwk.setUse("sig");
            return new ChaveRsa(jwk, Instant.now());
        } catch (JoseException e) {
            throw new IllegalStateException("Não foi possível gerar a chave RSA do emissor", e);
        }
    }

    private static String assinar(String payload, ChaveRsa chave) {
        JsonWebSignature jws = new JsonWebSignature();
        jws.setPayload(payload);
        jws.setKey(chave.jwk().getPrivateKey());
        jws.setKeyIdHeaderValue(chave.jwk().getKeyId());
        jws.setAlgorithmHeaderValue(AlgorithmIdentifiers.RSA_USING_SHA256);
        jws.setHeader("typ", "JWT");
        try {
            return jws.getCompactSerialization();
        } catch (JoseException e) {
            throw new IllegalStateException("Não foi possível assinar o token", e);
        }
    }

    private void registrar(String operacao, String caminho, String cli, String corpo, String resposta, long inicio) {
        if (!RegistroChamadas.ativo()) {
            return;
        }
        registro.registrar(new ChamadaDto(ChamadaDto.ALVO_EMISSOR, cli, operacao, caminho, null,
                RegistroChamadas.duracaoMs(inicio), IDENTIDADE, List.of(),
                corpo == null ? null : MascaraUtils.truncar(corpo), MascaraUtils.truncar(resposta), null));
    }

    private record ChaveRsa(RsaJsonWebKey jwk, Instant criadaEm) {
    }
}
