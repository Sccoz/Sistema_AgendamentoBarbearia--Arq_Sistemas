package br.com.navalha.application.port;

/** Contrato para proteger senhas; o algoritmo fica na infraestrutura. */
public interface SenhaHasher {
    String gerar(String senha);
    boolean confere(String senha, String armazenado);
}
