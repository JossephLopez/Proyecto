package main.modelo;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import main.excepciones.BancoException;
import main.excepciones.SaldoInsuficienteException;

public class Cuenta {

    public static final int MAX_INTENTOS = 3;

    private String numero;
    private String pinHash;
    private double saldo;
    private boolean bloqueada;
    private int intentosFallidos;
    private Cliente titular;

    public Cuenta(String numero, String pin, double saldoInicial, Cliente titular) {
        this(numero, calcularHash(numero, pin), saldoInicial, false, 0, titular);
    }

    public Cuenta(String numero, String pinHash, double saldo, boolean bloqueada,
                  int intentosFallidos, Cliente titular) {
        this.numero = numero;
        this.pinHash = pinHash;
        this.saldo = saldo;
        this.bloqueada = bloqueada;
        this.intentosFallidos = intentosFallidos;
        this.titular = titular;
    }

    private static String calcularHash(String numero, String pin) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest((numero + ":" + pin).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean validarPin(String pinIngresado) {
        return pinHash.equals(calcularHash(numero, pinIngresado));
    }

    public String getPinHash() {
        return pinHash;
    }

    public void registrarFallo() {
        intentosFallidos++;
        if (intentosFallidos >= MAX_INTENTOS) {
            bloqueada = true;
        }
    }

    public void reiniciarIntentos() {
        intentosFallidos = 0;
    }

    public void depositar(double monto) throws BancoException {
        validarMonto(monto);
        saldo += monto;
    }

    public void retirar(double monto) throws BancoException {
        validarMonto(monto);
        if (monto > saldo) {
            throw new SaldoInsuficienteException();
        }
        saldo -= monto;
    }

    private void validarMonto(double monto) throws BancoException {
        if (Double.isNaN(monto) || Double.isInfinite(monto) || monto <= 0) {
            throw new BancoException("El monto debe ser un numero mayor a 0.");
        }
    }

    public String getNumero() {
        return numero;
    }

    public double getSaldo() {
        return saldo;
    }

    public boolean isBloqueada() {
        return bloqueada;
    }

    public int getIntentosFallidos() {
        return intentosFallidos;
    }

    public Cliente getTitular() {
        return titular;
    }
}
