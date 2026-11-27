package br.com.navalha.application.exception;
public class TentativasExcedidasException extends RuntimeException {
    public TentativasExcedidasException(String mensagem) { super(mensagem); }
}
