package main.servidor;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import main.excepciones.BancoException;
import main.excepciones.CuentaBloqueadaException;
import main.modelo.Cliente;
import main.modelo.Cuenta;
import main.modelo.Deposito;
import main.modelo.Retiro;
import main.modelo.Transaccion;
import main.modelo.Transferencia;

public class Banco {

    private BaseDatos bd;
    private Map<String, Cliente> clientes = new HashMap<>();
    private Map<String, Cuenta> cuentas = new HashMap<>();
    private List<Transaccion> transacciones = new ArrayList<>();

    public Banco(BaseDatos bd) throws BancoException {
        this.bd = bd;
        cargar();
    }

    private void cargar() throws BancoException {
        try {
            Map<String, Cliente> cargados = bd.cargarClientes();
            Map<String, Cuenta> mapa = new HashMap<>();
            for (Cuenta cuenta : bd.cargarCuentas(cargados)) {
                mapa.put(cuenta.getNumero(), cuenta);
            }
            List<Transaccion> historial = bd.cargarTransacciones(mapa);
            clientes = cargados;
            cuentas = mapa;
            transacciones = historial;
        } catch (SQLException e) {
            throw errorBD(e);
        }
    }

    private BancoException errorBD(SQLException e) {
        Bitacora.registrar("Error de base de datos: " + e.getMessage());
        return new BancoException("Error en la base de datos. Intente de nuevo.");
    }

    private Cuenta buscar(String numero) throws BancoException {
        Cuenta cuenta = cuentas.get(numero);
        if (cuenta == null) {
            throw new BancoException("La cuenta no existe.");
        }
        return cuenta;
    }

    public synchronized Cuenta abrirCuenta(String cedula, String nombre, String telefono, String pin,
                              String confirmarPin, double depositoInicial) throws BancoException {
        if (cedula.isEmpty() || nombre.isEmpty() || telefono.isEmpty()) {
            throw new BancoException("Complete la cedula, el nombre y el telefono.");
        }
        if (!cedula.matches("\\d{9}")) {
            throw new BancoException("La cedula debe tener 9 digitos.");
        }
        if (!telefono.matches("\\d{8}")) {
            throw new BancoException("El telefono debe tener 8 digitos.");
        }
        if (!pin.matches("\\d{4}")) {
            throw new BancoException("El PIN debe tener 4 digitos.");
        }
        if (!pin.equals(confirmarPin)) {
            throw new BancoException("Los PIN no coinciden.");
        }
        if (Double.isNaN(depositoInicial) || Double.isInfinite(depositoInicial) || depositoInicial < 0) {
            throw new BancoException("El deposito inicial no puede ser negativo.");
        }

        if (clientes.containsKey(cedula)) {
            throw new BancoException("Ya existe una cuenta con esa cedula.");
        }
        Cliente cliente = new Cliente(cedula, nombre, telefono);
        long siguiente = 1001L + cuentas.size();
        if (siguiente > 9999) {
            throw new BancoException("Se alcanzo el limite de cuentas del banco.");
        }
        String numero = String.valueOf(siguiente);
        Cuenta cuenta = new Cuenta(numero, pin, depositoInicial, cliente);
        cliente.agregarCuenta(cuenta);
        try {
            bd.registrarCuenta(cliente, cuenta);
        } catch (SQLException e) {
            throw errorBD(e);
        }
        clientes.put(cedula, cliente);
        cuentas.put(numero, cuenta);
        return cuenta;
    }

    public synchronized Cuenta autenticar(String cedula, String pin) throws BancoException {
        Cliente cliente = clientes.get(cedula);
        if (cliente == null) {
            throw new BancoException("Cedula o PIN incorrecto.");
        }
        Cuenta cuenta = cliente.getCuentas().get(0);
        if (cuenta.isBloqueada()) {
            throw new CuentaBloqueadaException("La cuenta esta bloqueada. Comuniquese con el banco.");
        }
        if (!cuenta.validarPin(pin)) {
            cuenta.registrarFallo();
            guardar(cuenta);
            if (cuenta.isBloqueada()) {
                throw new CuentaBloqueadaException("PIN incorrecto. La cuenta fue bloqueada tras "
                        + Cuenta.MAX_INTENTOS + " intentos fallidos.");
            }
            int restantes = Cuenta.MAX_INTENTOS - cuenta.getIntentosFallidos();
            throw new BancoException("Cedula o PIN incorrecto. Intentos restantes: " + restantes);
        }
        if (cuenta.getIntentosFallidos() > 0) {
            cuenta.reiniciarIntentos();
            guardar(cuenta);
        }
        return cuenta;
    }

    private void guardar(Cuenta cuenta) throws BancoException {
        try {
            bd.actualizarCuenta(cuenta);
        } catch (SQLException e) {
            throw errorBD(e);
        }
    }

    public synchronized double consultarSaldo(String numeroCuenta) throws BancoException {
        return buscar(numeroCuenta).getSaldo();
    }

    public synchronized Transaccion retirar(String numeroCuenta, double monto) throws BancoException {
        return ejecutar(new Retiro(buscar(numeroCuenta), monto));
    }

    public synchronized Transaccion depositar(String numeroCuenta, double monto) throws BancoException {
        return ejecutar(new Deposito(buscar(numeroCuenta), monto));
    }

    public synchronized Transaccion transferir(String numeroOrigen, String numeroDestino, double monto)
            throws BancoException {
        Cuenta origen = buscar(numeroOrigen);
        Cuenta destino = cuentas.get(numeroDestino);
        if (destino == null) {
            throw new BancoException("La cuenta destino no existe.");
        }
        if (destino == origen) {
            throw new BancoException("No puede transferir a la misma cuenta.");
        }
        return ejecutar(new Transferencia(origen, destino, monto));
    }

    private Transaccion ejecutar(Transaccion transaccion) throws BancoException {
        transaccion.aplicar();
        transaccion.setId(transacciones.size() + 1);
        try {
            bd.guardarTransaccion(transaccion);
        } catch (SQLException e) {
            cargar();
            throw errorBD(e);
        }
        transacciones.add(transaccion);
        return transaccion;
    }

    public synchronized Transaccion ultimaTransaccion(String numeroCuenta) {
        for (int i = transacciones.size() - 1; i >= 0; i--) {
            if (transacciones.get(i).getOrigen().getNumero().equals(numeroCuenta)) {
                return transacciones.get(i);
            }
        }
        return null;
    }
}
