package main.servidor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import main.Configuracion;
import main.excepciones.BancoException;

public class Servidor {

    public static final int PUERTO = Configuracion.PUERTO;
    public static final String URL_BD = "jdbc:mysql://localhost:3306/fidebank"
            + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
    public static final String USUARIO_BD = "root";
    public static final String CLAVE_BD = "";
    public static final AtomicInteger CONECTADOS = new AtomicInteger();
    private static final AtomicInteger CONTADOR_CAJEROS = new AtomicInteger();
    private static final int TIEMPO_INACTIVO_MS = 10 * 60 * 1000;

    public static void main(String[] args) {
        int puerto = args.length > 0 ? Integer.parseInt(args[0]) : PUERTO;
        String usuario = args.length > 1 ? args[1] : USUARIO_BD;
        String clave = args.length > 2 ? args[2] : CLAVE_BD;
        VentanaServidor ventana = new VentanaServidor();
        Bitacora.setDestino(ventana::agregar);
        SwingUtilities.invokeLater(() -> ventana.setVisible(true));
        try (ServerSocket servidor = new ServerSocket(puerto)) {
            Bitacora.registrar("Conectando a MySQL...");
            Banco banco = new Banco(new BaseDatos(URL_BD, usuario, clave));
            ventana.setEstado("Activo en el puerto " + puerto + "  |  MySQL conectado");
            Bitacora.registrar("Servidor escuchando en el puerto " + puerto);
            atender(servidor, banco);
        } catch (SQLException | BancoException e) {
            ventana.setEstado("ERROR: sin conexion a MySQL");
            Bitacora.registrar("No se pudo conectar a MySQL (revise que este encendido, el usuario y la clave): " + e.getMessage());
        } catch (IOException e) {
            ventana.setEstado("ERROR: no se pudo iniciar el servidor");
            Bitacora.registrar("No se pudo iniciar el servidor: " + e.getMessage());
        }
    }

    public static void atender(ServerSocket servidor, Banco banco) throws IOException {
        while (!servidor.isClosed()) {
            Socket cliente = servidor.accept();
            cliente.setSoTimeout(TIEMPO_INACTIVO_MS);
            new Thread(new ManejadorCliente(cliente, banco, CONTADOR_CAJEROS.incrementAndGet())).start();
        }
    }
}
