package main.servidor;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

public class Bitacora {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static volatile Consumer<String> destino;

    public static void setDestino(Consumer<String> nuevoDestino) {
        destino = nuevoDestino;
    }

    public static void registrar(String mensaje) {
        String linea = LocalTime.now().format(HORA) + "  " + mensaje;
        System.out.println(linea);
        Consumer<String> actual = destino;
        if (actual != null) {
            actual.accept(linea);
        }
    }
}
