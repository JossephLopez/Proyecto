package main.servidor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import main.excepciones.BancoException;
import main.modelo.Cuenta;
import main.modelo.Transaccion;

public class ManejadorCliente implements Runnable {

    private Socket socket;
    private Banco banco;
    private int id;
    private String cuentaActual;

    public ManejadorCliente(Socket socket, Banco banco, int id) {
        this.socket = socket;
        this.banco = banco;
        this.id = id;
    }

    @Override
    public void run() {
        Servidor.CONECTADOS.incrementAndGet();
        Bitacora.registrar("Cajero #" + id + " conectado (" + socket.getRemoteSocketAddress() + ")");
        try (Socket s = socket;
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter salida = new PrintWriter(
                     new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {
            String linea;
            while ((linea = entrada.readLine()) != null) {
                String respuesta = procesar(linea);
                Bitacora.registrar(etiqueta() + " " + comando(linea) + " -> " + respuesta);
                salida.println(respuesta);
            }
        } catch (IOException e) {
            Bitacora.registrar("Cajero #" + id + " conexion cerrada: " + e.getMessage());
        } finally {
            Servidor.CONECTADOS.decrementAndGet();
        }
        Bitacora.registrar("Cajero #" + id + " desconectado");
    }

    private String etiqueta() {
        return "Cajero #" + id + (cuentaActual != null ? " [cuenta " + cuentaActual + "]" : "");
    }

    private String comando(String linea) {
        String nombre = linea.split("\\|", 2)[0];
        return nombre.length() > 20 ? nombre.substring(0, 20) : nombre;
    }

    private String procesar(String linea) {
        String[] p = linea.split("\\|", -1);
        try {
            return switch (p[0]) {
                case "ABRIR" -> abrir(p);
                case "LOGIN" -> login(p);
                case "SALDO" -> saldo(p);
                case "RETIRAR" -> retirar(p);
                case "DEPOSITAR" -> depositar(p);
                case "TRANSFERIR" -> transferir(p);
                case "ULTIMA" -> ultima(p);
                case "CERRAR" -> cerrar(p);
                default -> throw new BancoException("Comando desconocido.");
            };
        } catch (BancoException e) {
            return "ERR|" + e.getMessage();
        }
    }

    private String abrir(String[] p) throws BancoException {
        exigir(p, 7);
        Cuenta cuenta = banco.abrirCuenta(p[1], p[2], p[3], p[4], p[5], leerMonto(p[6]));
        return "OK|" + cuenta.getNumero();
    }

    private String login(String[] p) throws BancoException {
        exigir(p, 3);
        cuentaActual = null;
        Cuenta cuenta = banco.autenticar(p[1], p[2]);
        cuentaActual = cuenta.getNumero();
        return "OK|" + cuentaActual;
    }

    private String saldo(String[] p) throws BancoException {
        exigir(p, 1);
        return "OK|" + banco.consultarSaldo(sesion());
    }

    private String retirar(String[] p) throws BancoException {
        exigir(p, 2);
        return respuesta(banco.retirar(sesion(), leerMonto(p[1])));
    }

    private String depositar(String[] p) throws BancoException {
        exigir(p, 2);
        return respuesta(banco.depositar(sesion(), leerMonto(p[1])));
    }

    private String transferir(String[] p) throws BancoException {
        exigir(p, 3);
        return respuesta(banco.transferir(sesion(), p[1], leerMonto(p[2])));
    }

    private String ultima(String[] p) throws BancoException {
        exigir(p, 1);
        Transaccion t = banco.ultimaTransaccion(sesion());
        return t == null ? "OK|NINGUNA" : respuesta(t);
    }

    private String cerrar(String[] p) {
        cuentaActual = null;
        return "OK";
    }

    private String sesion() throws BancoException {
        if (cuentaActual == null) {
            throw new BancoException("Debe iniciar sesion.");
        }
        return cuentaActual;
    }

    private void exigir(String[] p, int cantidad) throws BancoException {
        if (p.length != cantidad) {
            throw new BancoException("Solicitud invalida.");
        }
    }

    private double leerMonto(String texto) throws BancoException {
        try {
            return Double.parseDouble(texto);
        } catch (NumberFormatException e) {
            throw new BancoException("Monto invalido.");
        }
    }

    private String respuesta(Transaccion t) {
        return "OK|" + t.getIdTexto() + "|" + t.getFechaTexto() + "|" + t.getTipo() + "|"
                + t.getOrigen().getNumero() + "|" + t.getCuentaDestino() + "|" + t.getMonto();
    }
}
