package main.cliente;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import main.excepciones.BancoException;

public class ClienteBanco {

    private String host;
    private int puerto;
    private Socket socket;
    private BufferedReader entrada;
    private PrintWriter salida;

    public ClienteBanco(String host, int puerto) {
        this.host = host;
        this.puerto = puerto;
    }

    private void conectar() throws IOException {
        if (socket != null && !socket.isClosed()) {
            return;
        }
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, puerto), 3000);
        socket.setSoTimeout(15000);
        entrada = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        salida = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    private void desconectar() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Error al cerrar la conexion: " + e.getMessage());
        }
        socket = null;
    }

    private synchronized String[] enviar(String... campos) throws BancoException {
        try {
            conectar();
            String[] limpios = new String[campos.length];
            for (int i = 0; i < campos.length; i++) {
                limpios[i] = campos[i].replaceAll("[|\\r\\n]", " ");
            }
            salida.println(String.join("|", limpios));
            String respuesta = entrada.readLine();
            if (respuesta == null) {
                throw new IOException("Conexion cerrada por el servidor");
            }
            String[] partes = respuesta.split("\\|", -1);
            if (partes[0].equals("OK")) {
                return partes;
            }
            throw new BancoException(partes.length > 1 ? partes[1] : "Error del servidor.");
        } catch (IOException e) {
            desconectar();
            throw new BancoException("No se pudo comunicar con el servidor (" + host + ":" + puerto + ").");
        }
    }

    public String abrirCuenta(String cedula, String nombre, String telefono, String pin,
                              String confirmarPin, double deposito) throws BancoException {
        return enviar("ABRIR", cedula, nombre, telefono, pin, confirmarPin, String.valueOf(deposito))[1];
    }

    public String autenticar(String cedula, String pin) throws BancoException {
        return enviar("LOGIN", cedula, pin)[1];
    }

    public double consultarSaldo() throws BancoException {
        try {
            return Double.parseDouble(enviar("SALDO")[1]);
        } catch (NumberFormatException e) {
            throw new BancoException("Respuesta invalida del servidor.");
        }
    }

    public ResumenTransaccion retirar(double monto) throws BancoException {
        return ResumenTransaccion.desdeRespuesta(enviar("RETIRAR", String.valueOf(monto)));
    }

    public ResumenTransaccion depositar(double monto) throws BancoException {
        return ResumenTransaccion.desdeRespuesta(enviar("DEPOSITAR", String.valueOf(monto)));
    }

    public ResumenTransaccion transferir(String cuentaDestino, double monto) throws BancoException {
        return ResumenTransaccion.desdeRespuesta(enviar("TRANSFERIR", cuentaDestino, String.valueOf(monto)));
    }

    public ResumenTransaccion ultimaTransaccion() throws BancoException {
        String[] respuesta = enviar("ULTIMA");
        if (respuesta[1].equals("NINGUNA")) {
            return null;
        }
        return ResumenTransaccion.desdeRespuesta(respuesta);
    }

    public void cerrarSesion() {
        try {
            enviar("CERRAR");
        } catch (BancoException e) {
            desconectar();
        }
    }
}
