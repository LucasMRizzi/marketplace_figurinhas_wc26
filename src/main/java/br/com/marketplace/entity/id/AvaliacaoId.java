package br.com.marketplace.entity.id;

import lombok.*;

import java.io.Serializable;

/**
 * Chave natural da avaliação: {cpfAvaliador, cpfAvaliado, idConcretizacao}.
 */
@Getter
@EqualsAndHashCode
@ToString
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class AvaliacaoId implements Serializable {

    private String cpfAvaliador;

    private String cpfAvaliado;

    private String idConcretizacao;
}
