package br.com.marketplace.entity.id;

import lombok.*;

import java.io.Serializable;

/**
 * Chave natural do álbum: {nome, usuario}.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class AlbumId implements Serializable {

    private String nome;

    private String usuario;
}
