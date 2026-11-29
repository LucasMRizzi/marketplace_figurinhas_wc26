package br.com.marketplace.entity;

import br.com.marketplace.entity.id.FigurinhaId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Coleção "posses" (antiga tabela Possui_Figurinha).
 *
 * Referencia o usuário (cpf) e a figurinha ({codigo, tipo}) por id simples.
 * O índice único composto substitui a constraint uq_possui_figurinha.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Document(collection = "posses")
@CompoundIndex(
        name = "uq_posse_usuario_figurinha",
        def = "{'cpfUsuario': 1, 'figurinhaId': 1}",
        unique = true
)
public class PosseFigurinha {

    /**
     * =========================================================
     * Variáveis
     * =========================================================
     */

    @Id
    private String idPosse;

    private String cpfUsuario;

    private FigurinhaId figurinhaId;

    private Integer quantidade;

    /**
     * =========================================================
     * Métodos
     * =========================================================
     */

    public PosseFigurinha(
            String cpfUsuario,
            FigurinhaId figurinhaId,
            Integer quantidade
    ) {
        if (cpfUsuario == null || cpfUsuario.isBlank()) {
            throw new IllegalArgumentException(
                    "O usuário é obrigatório."
            );
        }

        if (figurinhaId == null) {
            throw new IllegalArgumentException(
                    "A figurinha é obrigatória."
            );
        }

        if (quantidade == null || quantidade <= 0) {
            throw new IllegalArgumentException(
                    "A quantidade deve ser maior que zero."
            );
        }

        this.cpfUsuario = cpfUsuario;
        this.figurinhaId = figurinhaId;
        this.quantidade = quantidade;
    }

    public void adicionarQuantidade(int quantidade){
        validarQuantidade(quantidade);

        this.quantidade += quantidade;
    }

    public void removerQuantidade(int quantidade){
        validarQuantidade(quantidade);
        validarQuantidadeSuficiente(quantidade);

        this.quantidade -= quantidade;
    }

    public void alterarQuantidade(int quantidade) {
        validarQuantidade(quantidade);

        this.quantidade = quantidade;
    }

    public boolean pertenceA(String cpf) {
        return cpfUsuario.equals(cpf);
    }

    /**
     * =========================================================
     * Métodos Auxiliares
     * =========================================================
     */

    private void validarQuantidade(Integer quantidade){
        if (quantidade < 0) {
            throw new IllegalArgumentException(
                    "A quantidade não pode ser negativa"
            );
        }
    }

    private void validarQuantidadeSuficiente(Integer quantidade){
        if(quantidade > this.quantidade){
            throw new IllegalArgumentException(
                    "Quantidade insuficiente de figurinhas"
            );
        }
    }
}
