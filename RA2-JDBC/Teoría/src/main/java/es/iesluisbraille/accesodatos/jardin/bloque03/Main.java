package es.iesluisbraille.accesodatos.jardin.bloque03;

import es.iesluisbraille.accesodatos.Arbol;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * P2 - Consultas de lectura sobre el esquema "jardin".
 *
 * La conexión NO está hardcodeada: se recibe por args para poder ejecutar la
 * misma aplicación contra ficheros SQLite distintos sin recompilar y sin
 * dejar rutas escritas en el código fuente.
 *
 * Orden de args:
 *   0) gestor -> sqlite
 *   1) ruta del fichero de base de datos (o :memory:)
 *
 * Ejemplo de ejecución:
 *   java es.iesluisbraille.accesodatos.jardin.bloque03.Main \
 *        sqlite C:\jardin\jardin.db
 *
 * Si faltan argumentos se muestra el uso y se termina sin lanzar excepciones.
 */
public final class Main {

    private static final int NUM_ARGS = 2;

    private Main() {
    }

    public static void main(String[] args) {
        if (args.length != NUM_ARGS) {
            mostrarUso();
            return;
        }

        String gestor = args[0];
        String rutaBaseDatos = args[1];

        String url;
        try {
            url = construirUrl(gestor, rutaBaseDatos);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            mostrarUso();
            return;
        }

        try (Connection conexion = DriverManager.getConnection(url)) {
            consulta1ArbolesMayores(conexion);
            consulta2ArbolYParque(conexion);
            consulta3EspeciesAbundantes(conexion);
            consulta4ArbolesSobreMedia(conexion);
            consulta5BuscarArbol(conexion);
        } catch (SQLException e) {
            System.err.println("Error de base de datos: " + e.getMessage());
        }
    }

    private static void consulta1ArbolesMayores(Connection conexion) throws SQLException {
        String sql = "SELECT id, nombre, especie, edad "
                + "FROM arbol "
                + "WHERE edad >= 20 "
                + "ORDER BY edad DESC, id ASC "
                + "LIMIT 10";

        System.out.println();
        System.out.println("1) Árboles con edad >= 20 (máximo 10, de mayor a menor edad)");

        try (Statement sentencia = conexion.createStatement();
             ResultSet rs = sentencia.executeQuery(sql)) {
            boolean hayResultados = false;

            while (rs.next()) {
                hayResultados = true;
                System.out.printf("   id=%d | nombre=%s | especie=%s | edad=%d%n",
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        rs.getString("especie"),
                        rs.getInt("edad"));
            }

            if (!hayResultados) {
                System.out.println("   (consulta vacía: no hay árboles con edad >= 20)");
            }
        }
    }

    private static void consulta2ArbolYParque(Connection conexion) throws SQLException {
        String sql = "SELECT a.id AS arbol_id, a.nombre AS arbol_nombre, p.nombre AS parcela_nombre "
                + "FROM arbol a "
                + "JOIN parcela p ON a.parcela_id = p.id "
                + "ORDER BY a.id ASC "
                + "LIMIT 10";

        System.out.println();
        System.out.println("2) Árboles con el nombre de su parcela (máximo 10, ordenados por id de árbol)");

        try (Statement sentencia = conexion.createStatement();
             ResultSet rs = sentencia.executeQuery(sql)) {
            boolean hayResultados = false;

            while (rs.next()) {
                hayResultados = true;
                System.out.printf("   id=%d | árbol=%s | parcela=%s%n",
                        rs.getInt("arbol_id"),
                        rs.getString("arbol_nombre"),
                        rs.getString("parcela_nombre"));
            }

            if (!hayResultados) {
                System.out.println("   (consulta vacía: no hay árboles con parcela asociada)");
            }
        }
    }

    private static void consulta3EspeciesAbundantes(Connection conexion) throws SQLException {
        String sql = "SELECT especie, COUNT(*) AS total "
                + "FROM arbol "
                + "GROUP BY especie "
                + "HAVING COUNT(*) >= 100 "
                + "ORDER BY total DESC, especie ASC";

        System.out.println();
        System.out.println("3) Especies con 100 o más árboles");

        try (Statement sentencia = conexion.createStatement();
             ResultSet rs = sentencia.executeQuery(sql)) {
            boolean hayResultados = false;

            while (rs.next()) {
                hayResultados = true;
                System.out.printf("   especie=%s | total=%d%n",
                        rs.getString("especie"),
                        rs.getInt("total"));
            }

            if (!hayResultados) {
                System.out.println("   (consulta vacía: ninguna especie alcanza 100 árboles)");
            }
        }
    }

    private static void consulta4ArbolesSobreMedia(Connection conexion) throws SQLException {
        String sql = "SELECT id, nombre, altura "
                + "FROM arbol "
                + "WHERE altura > (SELECT AVG(altura) FROM arbol) "
                + "ORDER BY altura DESC, id ASC "
                + "LIMIT 10";

        System.out.println();
        System.out.println("4) Árboles con altura superior a la media (máximo 10)");

        try (Statement sentencia = conexion.createStatement();
             ResultSet rs = sentencia.executeQuery(sql)) {
            boolean hayResultados = false;

            while (rs.next()) {
                hayResultados = true;
                System.out.printf("   id=%d | nombre=%s | altura=%.2f m%n",
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        rs.getDouble("altura"));
            }

            if (!hayResultados) {
                System.out.println("   (consulta vacía: no hay árboles por encima de la altura media)");
            }
        }
    }

    private static void consulta5BuscarArbol(Connection conexion) throws SQLException {
        System.out.println();
        System.out.println("5) Búsqueda del árbol con id = 4");

        Arbol arbol = buscarArbol(conexion);

        if (arbol == null) {
            System.out.println("   (no existe ningún árbol con id = 4)");
        } else {
            System.out.println("   " + arbol);
        }
    }

    static Arbol buscarArbol(Connection conexion) throws SQLException {
        String sql = "SELECT id, nombre, especie, edad, altura "
                + "FROM arbol "
                + "WHERE id = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, 4);

            try (ResultSet rs = sentencia.executeQuery()) {
                if (rs.next()) {
                    return new Arbol(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getString("especie"),
                            rs.getInt("edad"),
                            rs.getDouble("altura"));
                }
                return null;
            }
        }
    }

    private static String construirUrl(String gestor, String rutaBaseDatos) {
        if (gestor == null || !"sqlite".equalsIgnoreCase(gestor)) {
            throw new IllegalArgumentException("Gestor no soportado: " + gestor);
        }
        if (rutaBaseDatos == null || rutaBaseDatos.isBlank()) {
            throw new IllegalArgumentException("La ruta de la base de datos SQLite no puede estar vacía");
        }
        return "jdbc:sqlite:" + rutaBaseDatos;
    }

    private static void mostrarUso() {
        System.out.println("Uso: java es.iesluisbraille.accesodatos.jardin.bloque03.Main "
                + "<gestor> <rutaBaseDatos>");
        System.out.println("  gestor: sqlite");
        System.out.println("Ejemplo: java es.iesluisbraille.accesodatos.jardin.bloque03.Main "
                + "sqlite C:\\jardin\\jardin.db");
    }
}
