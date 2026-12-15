package main.servidor;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import main.modelo.Cliente;
import main.modelo.Cuenta;
import main.modelo.Deposito;
import main.modelo.Retiro;
import main.modelo.Transaccion;
import main.modelo.Transferencia;

public class BaseDatos {

    private String url;
    private String usuario;
    private String clave;
    private Connection conexion;

    protected BaseDatos() {
    }

    public BaseDatos(String url, String usuario, String clave) throws SQLException {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
        this.conexion = DriverManager.getConnection(url, usuario, clave);
        try (Statement st = conexion.createStatement()) {
            st.execute(SQL_CLIENTES);
            st.execute(SQL_CUENTAS);
            st.execute(SQL_TRANSACCIONES);
        }
    }

    private Connection conexion() throws SQLException {
        if (!conexion.isValid(2)) {
            conexion = DriverManager.getConnection(url, usuario, clave);
        }
        return conexion;
    }

    public void registrarCuenta(Cliente cliente, Cuenta cuenta) throws SQLException {
        Connection con = conexion();
        con.setAutoCommit(false);
        try (PreparedStatement pc = con.prepareStatement(
                "INSERT INTO clientes (cedula, nombre, telefono) VALUES (?, ?, ?)");
             PreparedStatement pu = con.prepareStatement(
                "INSERT INTO cuentas (numero, cedula, pin_hash, saldo, bloqueada, intentos) "
                + "VALUES (?, ?, ?, ?, ?, ?)")) {
            pc.setString(1, cliente.getCedula());
            pc.setString(2, cliente.getNombre());
            pc.setString(3, cliente.getTelefono());
            pc.executeUpdate();
            pu.setString(1, cuenta.getNumero());
            pu.setString(2, cliente.getCedula());
            pu.setString(3, cuenta.getPinHash());
            pu.setDouble(4, cuenta.getSaldo());
            pu.setInt(5, cuenta.isBloqueada() ? 1 : 0);
            pu.setInt(6, cuenta.getIntentosFallidos());
            pu.executeUpdate();
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }

    public void actualizarCuenta(Cuenta cuenta) throws SQLException {
        try (PreparedStatement p = conexion().prepareStatement(SQL_ACTUALIZAR_CUENTA)) {
            asignarCuenta(p, cuenta);
            p.executeUpdate();
        }
    }

    public void guardarTransaccion(Transaccion t) throws SQLException {
        Connection con = conexion();
        con.setAutoCommit(false);
        try (PreparedStatement pc = con.prepareStatement(SQL_ACTUALIZAR_CUENTA);
             PreparedStatement pt = con.prepareStatement(
                "INSERT INTO transacciones (id, fecha, tipo, origen, destino, monto) "
                + "VALUES (?, ?, ?, ?, ?, ?)")) {
            for (Cuenta cuenta : t.getCuentasAfectadas()) {
                asignarCuenta(pc, cuenta);
                pc.executeUpdate();
            }
            pt.setInt(1, t.getId());
            pt.setString(2, t.getFechaHora().toString());
            pt.setString(3, t.getTipo());
            pt.setString(4, t.getOrigen().getNumero());
            pt.setString(5, t.getCuentaDestino());
            pt.setDouble(6, t.getMonto());
            pt.executeUpdate();
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }

    public Map<String, Cliente> cargarClientes() throws SQLException {
        Map<String, Cliente> clientes = new HashMap<>();
        try (Statement st = conexion().createStatement();
             ResultSet rs = st.executeQuery("SELECT cedula, nombre, telefono FROM clientes")) {
            while (rs.next()) {
                Cliente c = new Cliente(rs.getString("cedula"), rs.getString("nombre"), rs.getString("telefono"));
                clientes.put(c.getCedula(), c);
            }
        }
        return clientes;
    }

    public List<Cuenta> cargarCuentas(Map<String, Cliente> clientes) throws SQLException {
        List<Cuenta> cuentas = new ArrayList<>();
        try (Statement st = conexion().createStatement();
             ResultSet rs = st.executeQuery(
                "SELECT numero, cedula, pin_hash, saldo, bloqueada, intentos FROM cuentas ORDER BY numero")) {
            while (rs.next()) {
                Cliente titular = clientes.get(rs.getString("cedula"));
                Cuenta cuenta = new Cuenta(rs.getString("numero"), rs.getString("pin_hash"),
                        rs.getDouble("saldo"), rs.getInt("bloqueada") == 1, rs.getInt("intentos"), titular);
                titular.agregarCuenta(cuenta);
                cuentas.add(cuenta);
            }
        }
        return cuentas;
    }

    public List<Transaccion> cargarTransacciones(Map<String, Cuenta> cuentas) throws SQLException {
        List<Transaccion> transacciones = new ArrayList<>();
        try (Statement st = conexion().createStatement();
             ResultSet rs = st.executeQuery(
                "SELECT id, fecha, tipo, origen, destino, monto FROM transacciones ORDER BY id")) {
            while (rs.next()) {
                Cuenta origen = cuentas.get(rs.getString("origen"));
                double monto = rs.getDouble("monto");
                Transaccion t;
                switch (rs.getString("tipo")) {
                    case "RETIRO" -> t = new Retiro(origen, monto);
                    case "DEPOSITO" -> t = new Deposito(origen, monto);
                    default -> t = new Transferencia(origen, cuentas.get(rs.getString("destino")), monto);
                }
                t.setId(rs.getInt("id"));
                t.setFechaHora(LocalDateTime.parse(rs.getString("fecha")));
                transacciones.add(t);
            }
        }
        return transacciones;
    }

    public void cerrar() {
        try {
            if (conexion != null) {
                conexion.close();
            }
        } catch (SQLException e) {
            System.err.println("No se pudo cerrar la base de datos: " + e.getMessage());
        }
    }

    static final String SQL_CLIENTES = "CREATE TABLE IF NOT EXISTS clientes ("
            + "cedula VARCHAR(9) PRIMARY KEY, "
            + "nombre VARCHAR(100) NOT NULL, "
            + "telefono VARCHAR(8) NOT NULL) "
            + "ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

    static final String SQL_CUENTAS = "CREATE TABLE IF NOT EXISTS cuentas ("
            + "numero VARCHAR(10) PRIMARY KEY, "
            + "cedula VARCHAR(9) NOT NULL, "
            + "pin_hash VARCHAR(64) NOT NULL, "
            + "saldo DOUBLE NOT NULL, "
            + "bloqueada TINYINT NOT NULL, "
            + "intentos INT NOT NULL, "
            + "FOREIGN KEY (cedula) REFERENCES clientes (cedula)) "
            + "ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

    static final String SQL_TRANSACCIONES = "CREATE TABLE IF NOT EXISTS transacciones ("
            + "id INT PRIMARY KEY, "
            + "fecha VARCHAR(30) NOT NULL, "
            + "tipo VARCHAR(15) NOT NULL, "
            + "origen VARCHAR(10) NOT NULL, "
            + "destino VARCHAR(10) NOT NULL, "
            + "monto DOUBLE NOT NULL) "
            + "ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

    static final String SQL_ACTUALIZAR_CUENTA =
            "UPDATE cuentas SET saldo = ?, bloqueada = ?, intentos = ? WHERE numero = ?";

    private static void asignarCuenta(PreparedStatement p, Cuenta cuenta) throws SQLException {
        p.setDouble(1, cuenta.getSaldo());
        p.setInt(2, cuenta.isBloqueada() ? 1 : 0);
        p.setInt(3, cuenta.getIntentosFallidos());
        p.setString(4, cuenta.getNumero());
    }
}
