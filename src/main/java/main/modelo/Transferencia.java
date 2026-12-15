package main.modelo;

import java.util.List;
import main.excepciones.BancoException;

public class Transferencia extends Transaccion {

    private Cuenta destino;

    public Transferencia(Cuenta origen, Cuenta destino, double monto) {
        super(origen, monto);
        this.destino = destino;
    }

    @Override
    public String getTipo() {
        return "TRANSFERENCIA";
    }

    @Override
    public String getCuentaDestino() {
        return destino.getNumero();
    }

    @Override
    public List<Cuenta> getCuentasAfectadas() {
        return List.of(getOrigen(), destino);
    }

    @Override
    public void aplicar() throws BancoException {
        getOrigen().retirar(getMonto());
        destino.depositar(getMonto());
    }
}
