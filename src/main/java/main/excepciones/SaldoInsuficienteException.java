package main.excepciones;

public class SaldoInsuficienteException extends BancoException {

    public SaldoInsuficienteException() {
        super("Saldo insuficiente para realizar la operacion.");
    }
}
