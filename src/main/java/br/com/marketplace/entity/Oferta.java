package br.com.marketplace.entity;

import br.com.marketplace.entity.enums.StatusOferta;
import br.com.marketplace.entity.enums.TipoOferta;
import br.com.marketplace.entity.id.FigurinhaId;
import br.com.marketplace.exception.RecursoNaoEncontradoException;
import br.com.marketplace.exception.RegraDeNegocioException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Coleção "ofertas".
 *
 * Reúne as tabelas Oferta, Venda, Troca, Item_Ofertado e Item_Solicitado.
 * A especialização Venda/Troca é representada pelo discriminador "tipo":
 * <ul>
 *     <li>VENDA: possui valorDaProposta;</li>
 *     <li>TROCA: possui itensSolicitados.</li>
 * </ul>
 * Os itens (relação 1:N, sempre lidos junto com a oferta) ficam embutidos,
 * o que elimina os joins e torna atômicas as alterações na oferta.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Document(collection = "ofertas")
@CompoundIndexes({
        @CompoundIndex(name = "idx_oferta_tipo_status", def = "{'tipo': 1, 'status': 1}"),
        @CompoundIndex(name = "idx_oferta_proponente", def = "{'cpfProponente': 1}"),
        @CompoundIndex(name = "idx_oferta_status_prazo", def = "{'status': 1, 'prazoLimite': 1}"),
        @CompoundIndex(name = "idx_oferta_item_posse", def = "{'itensOfertados.idPosse': 1}")
})
public class Oferta {

    /**
     * =========================================================
     * Variáveis
     * =========================================================
     */

    @Id
    private String idOferta;

    private TipoOferta tipo;

    private StatusOferta status;

    private String descricao;

    private LocalDateTime dataCriacao;

    private LocalDateTime prazoLimite;

    private BigDecimal valorDeMercado;

    /** Referência para "usuarios" (cpf). */
    private String cpfProponente;

    /** Antiga tabela Venda. Nulo em ofertas do tipo TROCA. */
    private BigDecimal valorDaProposta;

    private List<ItemOfertado> itensOfertados = new ArrayList<>();

    /** Antiga tabela Item_Solicitado. Vazio em ofertas do tipo VENDA. */
    private List<ItemSolicitado> itensSolicitados = new ArrayList<>();

    /**
     * =========================================================
     * Métodos
     * =========================================================
     */

    public Oferta(
            TipoOferta tipo,
            String cpfProponente,
            LocalDateTime prazoLimite,
            String descricao
    ) {
        if (tipo == null) {
            throw new IllegalArgumentException(
                    "O tipo da oferta é obrigatório."
            );
        }

        if (cpfProponente == null || cpfProponente.isBlank()) {
            throw new IllegalArgumentException(
                    "O usuário proponente é obrigatório."
            );
        }

        validarPrazoLimite(prazoLimite);
        validarDescricao(descricao);

        this.tipo = tipo;
        this.cpfProponente = cpfProponente;
        this.status = StatusOferta.PENDENTE;
        this.dataCriacao = LocalDateTime.now();
        this.prazoLimite = prazoLimite;
        this.descricao = descricao;
        this.valorDeMercado = BigDecimal.ZERO;
    }

    public void atualizarOferta(
            LocalDateTime prazoLimite,
            String descricao
    ){
        validarPrazoLimite(prazoLimite);
        validarDescricao(descricao);

        this.prazoLimite = prazoLimite;
        this.descricao = descricao;
    }

    public boolean estaPendente() {
        return status == StatusOferta.PENDENTE;
    }

    public boolean ehVenda() {
        return tipo == TipoOferta.VENDA;
    }

    public boolean ehTroca() {
        return tipo == TipoOferta.TROCA;
    }

    public boolean pertenceA(String cpf) {
        return cpfProponente.equals(cpf);
    }

    public void concretizar() {

        if (!estaPendente()) {
            throw new IllegalStateException(
                    "Apenas ofertas pendentes podem ser concretizadas."
            );
        }

        this.status = StatusOferta.CONCRETIZADA;
    }

    public void expirar() {
        if (!estaPendente()) {
            throw new IllegalStateException(
                    "Apenas ofertas pendentes podem expirar."
            );
        }

        this.status = StatusOferta.EXPIRADA;
    }

    /**
     * Antiga tabela Venda: define o valor pedido pelo proponente.
     * Substitui o trigger trg_validar_tipo_oferta_venda.
     */
    public void definirValorDaProposta(BigDecimal valorDaProposta) {
        if (!ehVenda()) {
            throw new IllegalStateException(
                    "Apenas ofertas do tipo VENDA possuem valor da proposta."
            );
        }

        if (valorDaProposta == null
                || valorDaProposta.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "O valor da proposta não pode ser negativo."
            );
        }

        this.valorDaProposta = valorDaProposta;
    }

    public void adicionarItemOfertado(ItemOfertado item) {
        if (item == null) {
            throw new IllegalArgumentException(
                    "O item ofertado é obrigatório."
            );
        }

        validarPendenteParaItens();

        itensOfertados.add(item);
        calcularValorDeMercado();
    }

    public void removerItemOfertado(String idItem) {
        validarPendenteParaItens();

        boolean removido = itensOfertados.removeIf(item ->
                item.getIdItem().equals(idItem)
        );

        if (!removido) {
            throw new RecursoNaoEncontradoException(
                    "Item ofertado não encontrado."
            );
        }

        calcularValorDeMercado();
    }

    public Optional<ItemOfertado> buscarItemOfertado(String idItem) {
        return itensOfertados.stream()
                .filter(item -> item.getIdItem().equals(idItem))
                .findFirst();
    }

    /**
     * Antiga tabela Item_Solicitado. Substitui o trigger
     * trg_validar_tipo_oferta_troca e a constraint
     * uq_item_solicitado_figurinha_oferta.
     */
    public void adicionarItemSolicitado(ItemSolicitado item) {
        if (item == null) {
            throw new IllegalArgumentException(
                    "O item solicitado é obrigatório."
            );
        }

        if (!ehTroca()) {
            throw new IllegalStateException(
                    "Apenas ofertas do tipo TROCA possuem itens solicitados."
            );
        }

        validarPendenteParaItens();

        if (possuiItemSolicitado(item.getFigurinha())) {
            throw new IllegalStateException(
                    "Essa figurinha já foi solicitada nessa troca."
            );
        }

        itensSolicitados.add(item);
    }

    public boolean possuiItemSolicitado(FigurinhaId figurinhaId) {
        return itensSolicitados.stream()
                .anyMatch(item -> item.getFigurinha().equals(figurinhaId));
    }

    public void removerItemSolicitado(String idItemSolicitado) {
        validarPendenteParaItens();

        boolean removido = itensSolicitados.removeIf(item ->
                item.getIdItemSolicitado().equals(idItemSolicitado)
        );

        if (!removido) {
            throw new RecursoNaoEncontradoException(
                    "Item solicitado não encontrado nessa troca."
            );
        }
    }

    public Optional<ItemSolicitado> buscarItemSolicitado(String idItemSolicitado) {
        return itensSolicitados.stream()
                .filter(item -> item.getIdItemSolicitado().equals(idItemSolicitado))
                .findFirst();
    }

    /**
     * Soma valorUnitario * quantidadeOfertada dos snapshots dos itens.
     */
    public void calcularValorDeMercado(){
        this.valorDeMercado = itensOfertados.stream()
                .map(ItemOfertado::calcularValorDeMercado)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }

    /**
     * =========================================================
     * Métodos Auxiliares
     * =========================================================
     */

    private void validarPendenteParaItens() {
        if (!estaPendente()) {
            throw new RegraDeNegocioException(
                    "Apenas ofertas pendentes podem ter seus itens alterados."
            );
        }
    }

    private void validarPrazoLimite(LocalDateTime prazoLimite) {
        if (prazoLimite == null) {
            throw new IllegalArgumentException(
                    "O prazo limite é obrigatório."
            );
        }

        if (prazoLimite.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "O prazo limite não pode ser anterior à data atual."
            );
        }
    }

    private void validarDescricao(String descricao) {
        if (descricao != null
                && descricao.length() > 150) {
            throw new IllegalArgumentException(
                    "A descrição deve possuir no máximo 150 caracteres."
            );
        }
    }

}
