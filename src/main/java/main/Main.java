package main;

import javax.swing.SwingUtilities;
import main.cliente.VentanaATM;

public class Main {

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : Configuracion.HOST;
        int puerto = args.length > 1 ? Integer.parseInt(args[1]) : Configuracion.PUERTO;
        SwingUtilities.invokeLater(() -> new VentanaATM(host, puerto).setVisible(true));
    }
}
