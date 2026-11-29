package br.com.marketplace;

import br.com.marketplace.dto.avaliacao.CriarAvaliacaoRequest;
import br.com.marketplace.dto.figurinhaColada.CriarFigurinhaColadaRequest;
import br.com.marketplace.entity.*;
import br.com.marketplace.entity.enums.*;
import br.com.marketplace.entity.id.AlbumId;
import br.com.marketplace.entity.id.FigurinhaId;
import br.com.marketplace.exception.RegraDeNegocioException;
import br.com.marketplace.messaging.pagamento.PagamentoConsumer;
import br.com.marketplace.messaging.pagamento.ProcessarPagamentoMessage;
import br.com.marketplace.repository.*;
import br.com.marketplace.service.AvaliacaoService;
import br.com.marketplace.service.FigurinhaColadaService;
import br.com.marketplace.service.OfertaExpiracaoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração dos fluxos críticos sobre o MongoDB.
 */
@AutoConfigureMockMvc
class FluxosIntegracaoTest extends IntegracaoMongoTest {

    private static final String CPF_ANA = "12345678909";
    private static final String CPF_BRUNO = "98765432100";
    private static final FigurinhaId BRA10 = new FigurinhaId("BRA10", TipoFigurinha.LEGEND_OURO);
    private static final FigurinhaId ARG10 = new FigurinhaId("ARG10", TipoFigurinha.LEGEND_OURO);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder passwordEncoder;

    @Autowired UsuarioRepository usuarioRepository;
    @Autowired FigurinhaRepository figurinhaRepository;
    @Autowired PosseFigurinhaRepository posseRepository;
    @Autowired OfertaRepository ofertaRepository;
    @Autowired ConcretizacaoRepository concretizacaoRepository;
    @Autowired AlbumRepository albumRepository;

    @Autowired PagamentoConsumer pagamentoConsumer;
    @Autowired AvaliacaoService avaliacaoService;
    @Autowired FigurinhaColadaService figurinhaColadaService;
    @Autowired OfertaExpiracaoService ofertaExpiracaoService;

    @BeforeEach
    void catalogo() {
        Figurinha neymar = new Figurinha(BRA10, "Neymar Júnior");
        neymar.atualizarDados("Neymar Júnior", new BigDecimal("65.00"));
        Figurinha messi = new Figurinha(ARG10, "Lionel Messi");
        messi.atualizarDados("Lionel Messi", new BigDecimal("90.00"));
        figurinhaRepository.save(neymar);
        figurinhaRepository.save(messi);
    }

    /* =========================================================
     * Fluxo completo de venda pela API REST
     * ========================================================= */

    @Test
    void fluxoCompletoDeVenda() throws Exception {
        cadastrar(CPF_ANA, "Ana Souza", "ana@teste.com");
        cadastrar(CPF_BRUNO, "Bruno Lima", "bruno@teste.com");

        MockHttpSession ana = login("ana@teste.com");
        MockHttpSession bruno = login("bruno@teste.com");

        String idPosse = adicionarPosse(ana, CPF_ANA, "BRA10", 3);

        JsonNode venda = postJson(ana, "/api/usuarios/" + CPF_ANA + "/vendas", """
                {"valorDaProposta": 120.50, "prazoLimite": "%s", "descricao": "Vendo Neymar",
                 "itensOfertados": [{"idPosse": "%s", "quantidadeOfertada": 2, "condicao": "EXCELENTE"}]}
                """.formatted(LocalDateTime.now().plusDays(10), idPosse), 201);

        String idOferta = venda.get("idOferta").asText();
        assertThat(venda.get("valorDeMercado").decimalValue()).isEqualByComparingTo("130.00");

        JsonNode concretizacao = postJson(bruno, "/api/concretizacoes/ofertas/" + idOferta,
                "{\"cpfAceitante\": \"" + CPF_BRUNO + "\"}", 202);
        String idConcretizacao = concretizacao.get("idConcretizacao").asText();
        assertThat(concretizacao.get("statusPagamento").asText()).isEqualTo("PENDENTE");

        // O evento é publicado após o commit da transação MongoDB.
        verify(pagamentoProducer).solicitarProcessamento(idConcretizacao);

        // Em vez de passar pelo RabbitMQ, chama o consumer diretamente.
        pagamentoConsumer.processar(new ProcessarPagamentoMessage(idConcretizacao));

        assertThat(ofertaRepository.findById(idOferta).orElseThrow().getStatus())
                .isEqualTo(StatusOferta.CONCRETIZADA);
        Concretizacao paga = concretizacaoRepository.findById(idConcretizacao).orElseThrow();
        assertThat(paga.getStatusPagamento()).isEqualTo(StatusPagamento.PAGO);
        assertThat(paga.getCodigoTransacao()).isNotBlank();

        // A oferta concretizada não aparece mais na busca do Bruno.
        MvcResult busca = mvc.perform(get("/api/ofertas/busca").session(bruno))
                .andExpect(status().isOk()).andReturn();
        assertThat(json.readTree(busca.getResponse().getContentAsString())).isEmpty();
    }

    @Test
    void itemOfertadoComPosseDeOutroUsuarioRetorna400() throws Exception {
        cadastrar(CPF_ANA, "Ana Souza", "ana@teste.com");
        cadastrar(CPF_BRUNO, "Bruno Lima", "bruno@teste.com");
        MockHttpSession ana = login("ana@teste.com");
        MockHttpSession bruno = login("bruno@teste.com");

        String possedoBruno = adicionarPosse(bruno, CPF_BRUNO, "ARG10", 1);

        JsonNode erro = postJson(ana, "/api/usuarios/" + CPF_ANA + "/vendas", vendaComItem(possedoBruno, 1), 400);
        assertThat(erro.get("message").asText()).contains("não pertence ao proponente");
        assertThat(ofertaRepository.count()).isZero();
    }

    @Test
    void quantidadeOfertadaMaiorQueAPossuidaRetorna400() throws Exception {
        cadastrar(CPF_ANA, "Ana Souza", "ana@teste.com");
        MockHttpSession ana = login("ana@teste.com");
        String idPosse = adicionarPosse(ana, CPF_ANA, "BRA10", 1);

        JsonNode erro = postJson(ana, "/api/usuarios/" + CPF_ANA + "/vendas", vendaComItem(idPosse, 5), 400);
        assertThat(erro.get("message").asText()).contains("maior que a quantidade possuída");
    }

    /* =========================================================
     * Avaliações (antigos triggers)
     * ========================================================= */

    @Test
    void autoavaliacaoEhBloqueadaEAvaliacaoValidaAtualizaMedia() {
        Usuario ana = salvarUsuario(CPF_ANA, "ana@teste.com");
        Usuario bruno = salvarUsuario(CPF_BRUNO, "bruno@teste.com");
        Concretizacao concretizacao = concretizacaoDeVenda(CPF_ANA, CPF_BRUNO);

        // trg_impedir_autoavaliacao: regra mantida na entidade.
        assertThatThrownBy(() -> new Avaliacao(CPF_ANA, CPF_ANA, concretizacao, CPF_ANA,
                new BigDecimal("5"), "auto"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("avaliar a si mesmo");

        // trg_validar_usuarios_avaliacao: quem não participou não avalia.
        Usuario intruso = salvarUsuario("45612378955", "carla@teste.com");
        assertThatThrownBy(() -> avaliacaoService.criar(concretizacao.getIdConcretizacao(),
                new CriarAvaliacaoRequest(intruso.getCpf(), new BigDecimal("1"), "x"), intruso))
                .isInstanceOf(RegraDeNegocioException.class);

        // trg_atualizar_media_avaliacao_usuario: média recalculada por agregação.
        avaliacaoService.criar(concretizacao.getIdConcretizacao(),
                new CriarAvaliacaoRequest(CPF_BRUNO, new BigDecimal("4.5"), "Ótima vendedora"), bruno);

        assertThat(usuarioRepository.findById(CPF_ANA).orElseThrow().getAvaliacaoMedia())
                .isEqualByComparingTo("4.50");

        avaliacaoService.criar(concretizacao.getIdConcretizacao(),
                new CriarAvaliacaoRequest(CPF_ANA, new BigDecimal("3"), "Ok"), ana);

        assertThat(usuarioRepository.findById(CPF_BRUNO).orElseThrow().getAvaliacaoMedia())
                .isEqualByComparingTo("3.00");
    }

    /* =========================================================
     * Álbum: figurinhas coladas embutidas
     * ========================================================= */

    @Test
    void colarFigurinhaAtualizaACompletude() {
        salvarUsuario(CPF_ANA, "ana@teste.com");
        posseRepository.save(new PosseFigurinha(CPF_ANA, BRA10, 1));
        albumRepository.save(new Album("Copa 2026", CPF_ANA));

        figurinhaColadaService.colar(CPF_ANA, "Copa 2026",
                new CriarFigurinhaColadaRequest("BRA10", TipoFigurinha.LEGEND_OURO));

        Album album = albumRepository.findById(new AlbumId("Copa 2026", CPF_ANA)).orElseThrow();
        assertThat(album.getFigurinhasColadas()).containsExactly(Album.FiguraColada.de(BRA10));
        assertThat(album.getCompletude()).isEqualByComparingTo("50.00"); // 1 de 2 do catálogo

        // Sem a posse, não pode colar.
        assertThatThrownBy(() -> figurinhaColadaService.colar(CPF_ANA, "Copa 2026",
                new CriarFigurinhaColadaRequest("ARG10", TipoFigurinha.LEGEND_OURO)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    /* =========================================================
     * Expiração agendada
     * ========================================================= */

    @Test
    void ofertaComPrazoVencidoExpira() {
        salvarUsuario(CPF_ANA, "ana@teste.com");
        Oferta oferta = new Oferta(TipoOferta.VENDA, CPF_ANA, LocalDateTime.now().plusDays(1), "x");
        oferta.definirValorDaProposta(BigDecimal.TEN);
        String id = ofertaRepository.save(oferta).getIdOferta();

        // Força o prazo para o passado (o construtor não permite).
        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(new org.bson.types.ObjectId(id))),
                Update.update("prazoLimite", LocalDateTime.now().minusDays(1)),
                Oferta.class);

        ofertaExpiracaoService.verificarEExpirarOfertas();

        assertThat(ofertaRepository.findById(id).orElseThrow().getStatus()).isEqualTo(StatusOferta.EXPIRADA);
    }

    /* =========================================================
     * Auxiliares
     * ========================================================= */

    private void cadastrar(String cpf, String nome, String email) throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                {"cpf": "%s", "nome": "%s", "email": "%s", "telefone": "19999999999", "senha": "senha1234",
                 "endereco": {"logradouro": "Rua A", "numero": 1, "caixaPostal": "1",
                              "cidade": "Rio Claro", "cep": "13500000"}}
                """.formatted(cpf, nome, email)))
                .andExpect(status().isCreated());
    }

    private MockHttpSession login(String email) throws Exception {
        MvcResult resultado = mvc.perform(post("/login").param("email", email).param("senha", "senha1234"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    private String adicionarPosse(MockHttpSession sessao, String cpf, String codigo, int quantidade) throws Exception {
        return postJson(sessao, "/api/usuarios/" + cpf + "/posses", """
                {"cpfUsuario": "%s", "codigoFigurinha": "%s", "tipoFigurinha": "LEGEND_OURO", "quantidade": %d}
                """.formatted(cpf, codigo, quantidade), 201).get("idPosse").asText();
    }

    private String vendaComItem(String idPosse, int quantidade) {
        return """
                {"valorDaProposta": 50, "prazoLimite": "%s", "descricao": "x",
                 "itensOfertados": [{"idPosse": "%s", "quantidadeOfertada": %d, "condicao": "EXCELENTE"}]}
                """.formatted(LocalDateTime.now().plusDays(5), idPosse, quantidade);
    }

    private JsonNode postJson(MockHttpSession sessao, String url, String corpo, int esperado) throws Exception {
        MvcResult resultado = mvc.perform(post(url).session(sessao)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().is(esperado))
                .andReturn();
        return json.readTree(resultado.getResponse().getContentAsString());
    }

    private Usuario salvarUsuario(String cpf, String email) {
        return usuarioRepository.save(new Usuario(cpf, "Usuário " + cpf, email, "19999999999",
                new Endereco("Rua A", 1, "1", "Rio Claro", "13500000"),
                passwordEncoder.encode("senha1234")));
    }

    private Concretizacao concretizacaoDeVenda(String proponente, String aceitante) {
        Oferta oferta = new Oferta(TipoOferta.VENDA, proponente, LocalDateTime.now().plusDays(1), "x");
        oferta.definirValorDaProposta(BigDecimal.TEN);
        oferta = ofertaRepository.save(oferta);
        return concretizacaoRepository.save(new Concretizacao(oferta, aceitante));
    }
}
