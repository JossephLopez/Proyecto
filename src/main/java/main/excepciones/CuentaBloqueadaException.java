package main.excepciones;

public class CuentaBloqueadaException extends BancoException {

    public CuentaBloqueadaException(String mensaje) {
        super(mensaje);
    }
}
