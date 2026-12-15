package main.cliente;

import javax.swing.JButton;
import javax.swing.JLabel;
import main.excepciones.BancoException;

public class PanelMenu extends PanelBase {

    private JLabel lblCuenta;

    public PanelMenu(VentanaATM ventana) {
        super(ventana);

        titulo("Menu principal");
        textoGris("Cuenta:", 40, 70, 60);
        lblCuenta = caja(100, 68, 200);

        JButton btnSaldo = boton("Consultar saldo", 40, 120, 225, 90, true);
        JButton btnRetirar = boton("Retirar", 287, 120, 225, 90, true);
        JButton btnDepositar = boton("Depositar", 534, 120, 225, 90, true);
        JButton btnTransferir = boton("Transferir", 40, 240, 225, 90, true);
        JButton btnComprobante = boton("Comprobante", 287, 240, 225, 90, true);
        JButton btnSalir = boton("Salir", 534, 240, 225, 90, false);

        btnSaldo.addActionListener(e -> consultarSaldo());
        btnRetirar.addActionListener(e -> ventana.mostrar("RETIRO"));
        btnDepositar.addActionListener(e -> ventana.mostrar("DEPOSITO"));
        btnTransferir.addActionListener(e -> ventana.mostrar("TRANSFERENCIA"));
        btnComprobante.addActionListener(e -> verUltimoComprobante());
        btnSalir.addActionListener(e -> ventana.cerrarSesion());
    }

    @Override
    public void alMostrar() {
        lblCuenta.setText(ventana.getNumeroCuenta());
    }

    private void consultarSaldo() {
        try {
            ventana.mostrarInfo("Saldo disponible: " + ResumenTransaccion.formatear(ventana.getCliente().consultarSaldo()));
        } catch (BancoException ex) {
            ventana.mostrarError(ex.getMessage());
        }
    }

    private void verUltimoComprobante() {
        try {
            ResumenTransaccion ultima = ventana.getCliente().ultimaTransaccion();
            if (ultima == null) {
                ventana.mostrarInfo("Aun no ha realizado transacciones.");
            } else {
                ventana.mostrarComprobante(ultima);
            }
        } catch (BancoException ex) {
            ventana.mostrarError(ex.getMessage());
        }
    }
}
