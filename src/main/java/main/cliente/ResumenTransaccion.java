package main.cliente;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import main.excepciones.BancoException;

public class ResumenTransaccion {

    private String id;
    private String fecha;
    private String tipo;
    private String origen;
    private String destino;
    private double monto;

    public ResumenTransaccion(String id, String fecha, String tipo, String origen, String destino, double monto) {
        this.id = id;
        this.fecha = fecha;
        this.tipo = tipo;
        this.origen = origen;
        this.destino = destino;
        this.monto = monto;
    }

    public static ResumenTransaccion desdeRespuesta(String[] p) throws BancoException {
        try {
            if (p.length != 7) {
                throw new BancoException("Respuesta invalida del servidor.");
            }
            return new ResumenTransaccion(p[1], p[2], p[3], p[4], p[5], Double.parseDouble(p[6]));
        } catch (NumberFormatException e) {
            throw new BancoException("Respuesta invalida del servidor.");
        }
    }

    public static String formatear(double monto) {
        return String.format(Locale.US, "CRC %.2f", monto);
    }

    public String getId() {
        return id;
    }

    public String getFecha() {
        return fecha;
    }

    public String getTipo() {
        return tipo;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public double getMonto() {
        return monto;
    }

    public Path guardarComprobante() throws IOException {
        Path carpeta = Paths.get("comprobantes");
        Files.createDirectories(carpeta);
        Path archivo = carpeta.resolve("COMP-" + id + ".txt");
        String texto = String.join(System.lineSeparator(),
                "FideBank ATM - Comprobante de la transaccion",
                "--------------------------------------------",
                "N. de transaccion: " + id,
                "Fecha y hora:      " + fecha,
                "Tipo:              " + tipo,
                "Cuenta origen:     " + origen,
                "Cuenta destino:    " + destino,
                "Monto:             " + formatear(monto),
                "");
        Files.writeString(archivo, texto);
        return archivo;
    }
}
