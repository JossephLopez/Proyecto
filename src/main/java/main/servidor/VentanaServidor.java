package main.servidor;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.BadLocationException;

public class VentanaServidor extends JFrame {

    private static final int MAX_LINEAS = 1000;
    private static final Color TEXTO = new Color(40, 40, 40);

    private JLabel lblEstado = new JLabel("Iniciando...");
    private JLabel lblCajeros = new JLabel("Cajeros conectados: 0");
    private JTextArea area = new JTextArea();

    public VentanaServidor() {
        super("FideBank ATM - Servidor");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel titulo = new JLabel("FideBank Servidor");
        titulo.setFont(new Font("SansSerif", Font.BOLD, 16));
        titulo.setForeground(TEXTO);

        lblEstado.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblEstado.setForeground(TEXTO);
        lblCajeros.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblCajeros.setForeground(TEXTO);

        JPanel estado = new JPanel(new BorderLayout());
        estado.setOpaque(false);
        estado.add(lblEstado, BorderLayout.NORTH);
        estado.add(lblCajeros, BorderLayout.SOUTH);

        JPanel encabezado = new JPanel(new BorderLayout(20, 0));
        encabezado.setBackground(new Color(225, 228, 235));
        encabezado.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, TEXTO),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)));
        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(estado, BorderLayout.EAST);

        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setForeground(TEXTO);
        area.setBackground(Color.WHITE);
        area.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(null);

        add(encabezado, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        setPreferredSize(new Dimension(900, 500));
        pack();
        setLocationRelativeTo(null);

        new Timer(500, e -> lblCajeros.setText("Cajeros conectados: " + Servidor.CONECTADOS.get())).start();
    }

    public void setEstado(String texto) {
        SwingUtilities.invokeLater(() -> lblEstado.setText(texto));
    }

    public void agregar(String linea) {
        SwingUtilities.invokeLater(() -> {
            area.append(linea + "\n");
            if (area.getLineCount() > MAX_LINEAS) {
                try {
                    area.getDocument().remove(0, area.getLineEndOffset(area.getLineCount() - MAX_LINEAS - 1));
                } catch (BadLocationException e) {
                    area.setText("");
                }
            }
            area.setCaretPosition(area.getDocument().getLength());
        });
    }
}
