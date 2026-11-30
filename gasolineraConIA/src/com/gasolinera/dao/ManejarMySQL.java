package com.gasolinera.dao;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class ManejarMySQL {

    private static final String CONFIGURACION_POR_DEFECTO = "db.properties";

    public static Connection conectar() {
        Properties configuracion = cargarConfiguracion();
        if (configuracion == null) {
            return null;
        }

        String url = configuracion.getProperty("db.url").trim();
        String usuario = configuracion.getProperty("db.usuario").trim();
        String clave = configuracion.getProperty("db.clave", "").trim();

        Connection conexion = null;
        try {
            conexion = DriverManager.getConnection(url, usuario, clave);

            // hecho con IA para saber la version de cada cosa
            DatabaseMetaData datos = conexion.getMetaData();
            System.out.println("Gestor: " + datos.getDatabaseProductName());
            System.out.println("Versión del gestor: " + datos.getDatabaseProductVersion());
            System.out.println("Driver: " + datos.getDriverName());
            System.out.println("Conexión válida: " + conexion.isValid(2));

        } catch (SQLException e) {
            System.err.println("Error al conectar con MySQL: " + e.getMessage());
            System.err.println("SQLState: " + e.getSQLState());
        }
        return conexion;
    }

    private static Properties cargarConfiguracion() {
        String rutaConfigurada = System.getProperty("db.properties");
        Path archivo = Path.of(
                rutaConfigurada == null || rutaConfigurada.isBlank()
                        ? CONFIGURACION_POR_DEFECTO
                        : rutaConfigurada);

        if (!Files.exists(archivo)) {
            System.err.println("No se encontró el fichero de configuración: " + archivo.toAbsolutePath());
            System.err.println("Copia db.properties.example a db.properties y define db.url, db.usuario y db.clave.");
            System.err.println("Se continúa sin MySQL: CSV y JSON siguen funcionando.");
            return null;
        }

        Properties propiedades = new Properties();
        try {
            String contenido = Files.readString(archivo);
            // Algunos editores de Windows guardan UTF-8 con BOM; sin quitarlo,
            // la primera clave se leería como "\uFEFFdb.url".
            if (contenido.startsWith("\uFEFF")) {
                contenido = contenido.substring(1);
            }
            propiedades.load(new StringReader(contenido));
        } catch (IOException e) {
            System.err.println("ERROR al leer el fichero de configuración " + archivo.toAbsolutePath()
                    + ": " + e.getMessage());
            System.err.println("Se continúa sin MySQL: CSV y JSON siguen funcionando.");
            return null;
        }

        List<String> faltan = new ArrayList<>();
        if (propiedades.getProperty("db.url", "").isBlank()) {
            faltan.add("db.url");
        }
        if (propiedades.getProperty("db.usuario", "").isBlank()) {
            faltan.add("db.usuario");
        }

        if (!faltan.isEmpty()) {
            System.err.println("La configuración de " + archivo.toAbsolutePath() + " está incompleta.");
            System.err.println("Faltan las claves: " + String.join(", ", faltan));
            System.err.println("Copia db.properties.example a db.properties y define db.url, db.usuario y db.clave.");
            System.err.println("Se continúa sin MySQL: CSV y JSON siguen funcionando.");
            return null;
        }

        return propiedades;
    }

    public static void inicializarBaseDatos() {
        String sqlClientes = "CREATE TABLE IF NOT EXISTS clientes (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "nombre VARCHAR(100) NOT NULL, " +
                "telefono VARCHAR(20) NOT NULL, " +
                "fecha VARCHAR(20) NOT NULL, " +
                "matricula VARCHAR(20) UNIQUE NOT NULL" +
                ");";

        String sqlPagos = "CREATE TABLE IF NOT EXISTS pagos (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "id_cliente INT NOT NULL, " +
                "fecha VARCHAR(20) NOT NULL, " +
                "importe DOUBLE NOT NULL, " +
                "litros DOUBLE NOT NULL, " +
                "combustible VARCHAR(50) NOT NULL, " +
                "FOREIGN KEY (id_cliente) REFERENCES clientes(id)" +
                ");";

        Connection conexion = conectar();
        if (conexion == null) {
            return;
        }

        try (conexion;
             Statement stmt = conexion.createStatement()) {

            // se crean las tablas
            stmt.execute(sqlClientes);
            stmt.execute(sqlPagos);
            System.out.println("Estructura de la base de datos creada o verificada correctamente en MySQL.");

        } catch (SQLException e) {
            System.err.println("ERROR al crear las tablas en la base de datos: " + e.getMessage());
            System.err.println("SQLState: " + e.getSQLState());
        }
    }
}
