package br.com.marketplace.entity;

import lombok.AccessLevel;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Document(collection = "usuarios")
public class Usuario {

    /**
     * =========================================================
     * Variáveis
     * =========================================================
     */

    @Id
    private String cpf;

    private String nome;

    @Indexed(unique = true)
    private String email;

    private String telefone;

    private BigDecimal saldo;

    private BigDecimal avaliacaoMedia;

    /** Subdocumento embutido. */
    private Endereco endereco;

    private String senha;

    /**
     * =========================================================
     * Métodos
     * =========================================================
     */

    public Usuario(
            String cpf,
            String nome,
            String email,
            String telefone,
            Endereco endereco,
            String senha
    ) {
        validarNome(nome);
        validarCpf(cpf);
        validarEmail(email);
        validarTelefone(telefone);
        validarEndereco(endereco);
        validarSenha(senha);

        this.cpf = cpf;
        this.nome = nome;
        this.email = email;
        this.telefone = telefone;
        this.endereco = endereco;
        this.saldo = BigDecimal.ZERO;
        this.avaliacaoMedia = BigDecimal.ZERO;
        this.senha = senha;
    }

    public void atualizarDados(
            String nome,
            String email,
            String telefone,
            Endereco endereco
    ) {
        validarNome(nome);
        validarEmail(email);
        validarTelefone(telefone);
        validarEndereco(endereco);


        this.nome = nome;
        this.email = email;
        this.telefone = telefone;
        this.endereco = endereco;
    }

    public void creditar(BigDecimal valor) {
        validarValorPositivo(valor);
        this.saldo = this.saldo.add(valor);
    }

    public void debitar(BigDecimal valor) {
        validarValorPositivo(valor);
        if(this.saldo.compareTo(valor) < 0){
            throw new IllegalStateException("Saldo insuficiente.");
        }
        this.saldo = this.saldo.subtract(valor);
    }

    public void atualizarAvaliacaoMedia(
            BigDecimal novaAvaliacaoMedia
    ) {

        if(novaAvaliacaoMedia.compareTo(BigDecimal.ZERO) < 0
                || novaAvaliacaoMedia.compareTo(BigDecimal.valueOf(5)) > 0){
            throw new IllegalArgumentException(
                    "A avaliação média deve estar entre 0.00 e 5.00."
            );
        }

        this.avaliacaoMedia = novaAvaliacaoMedia;
    }

    public void alterarEndereco(Endereco novo_endereco){
        if(novo_endereco == null){
            throw new IllegalArgumentException(
                    "O endereço não pode ser nulo."
            );
        }
    }

    /**
     * =========================================================
     * Métodos Auxiliares
     * =========================================================
     */

    private void validarValorPositivo(BigDecimal valor){
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException(
                    "O valor deve ser maior que zero"
            );
        }
    }

    private void validarNome(String nome){
        if(nome == null || nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome é obrigatório."
            );
        }

        if(nome.length() > 100) {
            throw new IllegalArgumentException(
                    "O nome não pode ter mais de 100 caracteres."
            );
        }
    }

    private void validarCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) {
            throw new IllegalArgumentException(
                    "O CPF é obrigatório."
            );
        }

        if (!cpf.matches("\\d{11}")) {
            throw new IllegalArgumentException(
                    "O CPF deve ser armazenado com 11 números."
            );
        }
    }

    private void validarEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "O e-mail é obrigatório."
            );
        }

        if (email.length() > 100) {
            throw new IllegalArgumentException(
                    "O e-mail não pode ter mais de 100 caracteres."
            );
        }

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException(
                    "O e-mail informado é inválido."
            );
        }
    }

    private void validarTelefone(String telefone) {
        if (telefone == null || telefone.isBlank()) {
            throw new IllegalArgumentException(
                    "O telefone é obrigatório."
            );
        }

        if (!telefone.matches("\\d{10,11}")) {
            throw new IllegalArgumentException(
                    "O telefone deve ser armazenado com DDD e 10 ou 11 números."
            );
        }
    }

    private void validarEndereco(Endereco endereco) {
        if (endereco == null) {
            throw new IllegalArgumentException(
                    "O endereço é obrigatório."
            );
        }
    }

    private void validarSenha(String senha) {
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException(
                    "A senha é obrigatória."
            );
        }
    }
}
