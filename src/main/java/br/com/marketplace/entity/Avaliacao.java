package br.com.marketplace.entity;

import br.com.marketplace.entity.id.AvaliacaoId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Coleção "avaliacoes".
 *
 * Mantida separada para permitir a agregação da média por avaliado
 * (antigo trigger trg_atualizar_media_avaliacao_usuario).
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Document(collection = "avaliacoes")
public class Avaliacao {

    /**
     * =========================================================
     * Variáveis
     * =========================================================
     */

    /** _id composto {cpfAvaliador, cpfAvaliado, idConcretizacao}. */
    @Id
    private AvaliacaoId id;

    private BigDecimal nota;

    private String comentario;

    private LocalDateTime data;

    /**
     * =========================================================
     * Métodos
     * =========================================================
     */

    public Avaliacao(
            String cpfAvaliador,
            String cpfAvaliado,
            Concretizacao concretizacao,
            String cpfProponente,
            BigDecimal nota,
            String comentario
    ) {
        validarParticipantes(
                cpfAvaliador,
                cpfAvaliado,
                concretizacao,
                cpfProponente
        );

        validarNota(nota);
        validarComentario(comentario);

        if (concretizacao.getIdConcretizacao() == null) {
            throw new IllegalStateException(
                    "A concretização precisa estar salva antes de ser avaliada."
            );
        }

        this.id = new AvaliacaoId(
                cpfAvaliador,
                cpfAvaliado,
                concretizacao.getIdConcretizacao()
        );

        this.nota = nota;
        this.comentario = comentario;
        this.data = LocalDateTime.now();
    }

    public void alterarAvaliacao(
            BigDecimal novaNota,
            String novoComentario
    ) {
        validarNota(novaNota);
        validarComentario(novoComentario);

        this.nota = novaNota;
        this.comentario = novoComentario;
    }

    public String getCpfAvaliador() {
        return id.getCpfAvaliador();
    }

    public String getCpfAvaliado() {
        return id.getCpfAvaliado();
    }

    public String getIdConcretizacao() {
        return id.getIdConcretizacao();
    }

    /**
     * =========================================================
     * Métodos Auxiliares
     * =========================================================
     */

    private void validarNota(BigDecimal nota) {
        if (nota == null
                || nota.compareTo(BigDecimal.ZERO) < 0
                || nota.compareTo(
                new BigDecimal("5.00")
        ) > 0) {
            throw new IllegalArgumentException(
                    "A nota deve estar entre 0 e 5."
            );
        }
    }

    private void validarComentario(String comentario) {
        if (comentario != null
                && comentario.length() > 150) {
            throw new IllegalArgumentException(
                    "O comentário deve possuir no máximo 150 caracteres."
            );
        }
    }

    /**
     * Antigos triggers trg_impedir_autoavaliacao e trg_validar_usuarios_avaliacao.
     */
    private void validarParticipantes(
            String avaliador,
            String avaliado,
            Concretizacao concretizacao,
            String proponente
    ) {
        if (avaliador == null || avaliado == null) {
            throw new IllegalArgumentException(
                    "Avaliador e avaliado são obrigatórios."
            );
        }

        if (concretizacao == null) {
            throw new IllegalArgumentException(
                    "A concretização é obrigatória."
            );
        }

        if (avaliador.equals(avaliado)) {
            throw new IllegalArgumentException(
                    "Um usuário não pode avaliar a si mesmo."
            );
        }

        String aceitante = concretizacao.getCpfAceitante();

        boolean proponenteAvaliaAceitante =
                avaliador.equals(proponente)
                        && avaliado.equals(aceitante);

        boolean aceitanteAvaliaProponente =
                avaliador.equals(aceitante)
                        && avaliado.equals(proponente);

        if (!proponenteAvaliaAceitante
                && !aceitanteAvaliaProponente) {
            throw new IllegalArgumentException(
                    "A avaliação deve ocorrer entre os participantes da negociação."
            );
        }
    }
}
