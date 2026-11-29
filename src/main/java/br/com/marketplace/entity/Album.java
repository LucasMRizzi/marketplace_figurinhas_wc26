package br.com.marketplace.entity;

import br.com.marketplace.entity.enums.TipoFigurinha;
import br.com.marketplace.entity.id.AlbumId;
import br.com.marketplace.entity.id.FigurinhaId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Coleção "albuns" (tabelas Album + Figurinhas_Coladas).
 *
 * As figurinhas coladas só existem dentro de um álbum e sempre são lidas
 * junto com ele, por isso ficam embutidas no array figurinhasColadas.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Document(collection = "albuns")
public class Album {

    private static final BigDecimal COMPLETUDE_MINIMA =
            BigDecimal.ZERO;

    private static final BigDecimal COMPLETUDE_MAXIMA =
            new BigDecimal("100.00");

    /**
     * =========================================================
     * Variáveis
     * =========================================================
     */

    /** _id composto {nome, usuario}. */
    @Id
    private AlbumId id;

    private BigDecimal completude;

    private List<FiguraColada> figurinhasColadas = new ArrayList<>();

    /**
     * Figurinha colada embutida no álbum (antiga tabela Figurinhas_Coladas).
     */
    public record FiguraColada(String codigo, TipoFigurinha tipo) {

        public static FiguraColada de(FigurinhaId id) {
            return new FiguraColada(id.getCodigo(), id.getTipo());
        }

        public FigurinhaId toFigurinhaId() {
            return new FigurinhaId(codigo, tipo);
        }
    }

    /**
     * =========================================================
     * Métodos
     * =========================================================
     */

    public Album(
            String nome,
            String cpfUsuario
    ) {
        validarNome(nome);

        if(cpfUsuario == null || cpfUsuario.isBlank()){
            throw new IllegalArgumentException(
                    "O usuário é obrigatório."
            );
        }

        this.id = new AlbumId(
                nome.trim(),
                cpfUsuario
        );

        this.completude = BigDecimal.ZERO;
    }

    public void colar(FigurinhaId figurinhaId) {
        if (figurinhaId == null) {
            throw new IllegalArgumentException(
                    "A figurinha é obrigatória."
            );
        }

        if (estaColada(figurinhaId)) {
            throw new IllegalStateException(
                    "Essa figurinha já está colada no álbum."
            );
        }

        figurinhasColadas.add(FiguraColada.de(figurinhaId));
    }

    public boolean descolar(FigurinhaId figurinhaId) {
        return figurinhasColadas.removeIf(colada ->
                colada.toFigurinhaId().equals(figurinhaId)
        );
    }

    public boolean estaColada(FigurinhaId figurinhaId) {
        return figurinhasColadas.stream()
                .anyMatch(colada ->
                        colada.toFigurinhaId().equals(figurinhaId)
                );
    }

    public int getTotalColadas() {
        return figurinhasColadas.size();
    }

    public void atualizarCompletude(
            BigDecimal novaCompletude
    ) {
        validarCompletude(novaCompletude);

        this.completude = novaCompletude.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    public String getNome(){
        return this.id.getNome();
    }

    public String getCpfUsuario(){
        return this.id.getUsuario();
    }

    /**
     * =========================================================
     * Métodos Auxiliares
     * =========================================================
     */

    private void validarNome(String nome){
        if(nome == null || nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome do álbum é obrigatório."
            );
        }

        if(nome.length() > 100) {
            throw new IllegalArgumentException(
                    "O nome do álbum deve ter no máximo 100 caracteres."
            );
        }
    }

    private void validarCompletude(BigDecimal completude) {
        if(completude == null) {
            throw new IllegalArgumentException(
                    "A completude é obrigatória."
            );
        }

        if(completude.compareTo(COMPLETUDE_MINIMA) < 0
                || completude.compareTo(COMPLETUDE_MAXIMA) > 0) {
            throw new IllegalArgumentException(
                    "A completude deve estar entre 0 e 100."
            );
        }
    }

}
