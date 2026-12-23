package bloodchain;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;

/** All database access. Every change made in the GUI goes through here straight into MySQL. */
public final class Db {
    public static final String DATABASE = "BloodChain";
    private static String host, port, user, password;
    private static Connection conn;

    private Db() {}

    /** A table of results: column names plus rows. */
    public static final class Result {
        public final List<String> columns = new ArrayList<String>();
        public final List<Object[]> rows = new ArrayList<Object[]>();
    }

    public interface Work { void run(Connection c) throws Exception; }

    private static Connection open(String database) throws SQLException {
        try {
            Class.forName("org.mariadb.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Database driver not found. Keep the 'lib' folder next to BloodChain.jar.");
        }
        String url = "jdbc:mariadb://" + host + ":" + port + "/" + database
                + "?connectTimeout=5000&allowPublicKeyRetrieval=true";
        return DriverManager.getConnection(url, user, password);
    }

    /** Checks the server login. Returns true if the BloodChain tables already exist. */
    public static boolean connect(String h, String p, String u, String pw) throws SQLException {
        host = h; port = p; user = u; password = pw;
        Connection server = open("");
        try {
            PreparedStatement ps = server.prepareStatement(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE LOWER(table_schema)=LOWER(?) "
                    + "AND LOWER(table_name) IN ('donor','recipient','bloodbank','donation','bloodinventory','request')");
            ps.setString(1, DATABASE);
            ResultSet rs = ps.executeQuery();
            rs.next();
            int found = rs.getInt(1);
            if (found == 6) { conn = open(DATABASE); return true; }
            if (found > 0) {
                throw new SQLException("Database '" + DATABASE + "' has only " + found + " of the 6 tables. "
                        + "Finish running your SQL script, then connect again.");
            }
            return false;
        } finally {
            server.close();
        }
    }

    /** Creates the database from the bundled SQL script (CREATE TABLE and INSERT statements only). */
    public static void createFromScript() throws SQLException, IOException {
        InputStream in = Db.class.getResourceAsStream("/schema.sql");
        if (in == null) throw new IOException("schema.sql is missing from the application.");
        StringBuilder sql = new StringBuilder();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        try {
            for (String line; (line = r.readLine()) != null; ) sql.append(line).append('\n');
        } finally {
            r.close();
        }
        Connection server = open("");
        try {
            Statement st = server.createStatement();
            st.execute("CREATE DATABASE IF NOT EXISTS " + DATABASE);
            server.setCatalog(DATABASE);
            st = server.createStatement();
            for (String part : sql.toString().split(";")) {
                String s = part.trim();
                String upper = s.toUpperCase(Locale.ROOT);
                if (upper.startsWith("CREATE TABLE") || upper.startsWith("INSERT")) st.execute(s);
            }
        } finally {
            server.close();
        }
        conn = open(DATABASE);
    }

    private static Connection connection() throws SQLException {
        if (conn == null || !conn.isValid(3)) conn = open(DATABASE);
        return conn;
    }

    private static PreparedStatement prepare(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
        return ps;
    }

    public static Result query(String sql, Object... args) throws SQLException {
        return query(connection(), sql, args);
    }

    public static Result query(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement ps = prepare(c, sql, args);
        try {
            ResultSet rs = ps.executeQuery();
            ResultSetMetaData md = rs.getMetaData();
            Result out = new Result();
            for (int i = 1; i <= md.getColumnCount(); i++) out.columns.add(md.getColumnLabel(i));
            while (rs.next()) {
                Object[] row = new Object[md.getColumnCount()];
                for (int i = 0; i < row.length; i++) {
                    // Dates are read as text so they always show as yyyy-MM-dd.
                    row[i] = md.getColumnType(i + 1) == Types.DATE ? rs.getString(i + 1) : rs.getObject(i + 1);
                }
                out.rows.add(row);
            }
            return out;
        } finally {
            ps.close();
        }
    }

    public static long number(String sql, Object... args) throws SQLException {
        Object v = query(sql, args).rows.get(0)[0];
        return v == null ? 0 : ((Number) v).longValue();
    }

    public static int update(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement ps = prepare(c, sql, args);
        try {
            return ps.executeUpdate();
        } finally {
            ps.close();
        }
    }

    public static int update(String sql, Object... args) throws SQLException {
        return update(connection(), sql, args);
    }

    /** Runs several statements as one unit: all succeed, or none are saved. */
    public static void transaction(Work work) throws Exception {
        Connection c = connection();
        c.setAutoCommit(false);
        try {
            work.run(c);
            c.commit();
        } catch (Exception e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    /** Turns database errors into messages a person can act on. */
    public static String friendly(Throwable e) {
        String m = e.getMessage() == null ? e.toString() : e.getMessage();
        if (e instanceof SQLException) {
            int code = ((SQLException) e).getErrorCode();
            if (code == 1062) {
                if (m.toLowerCase().contains("phone")) return "That phone number is already registered.";
                if (m.toLowerCase().contains("email")) return "That email address is already registered.";
                return "That record already exists.";
            }
            if (code == 3819 || code == 4025) return "A value breaks a database rule (for example, donor age must be 18 or above).";
            if (code == 1452) return "The selected linked record no longer exists. Press Refresh and try again.";
            if (code == 1045) return "Wrong MySQL username or password.";
            if (m.contains("Connection refused") || m.contains("Socket fail")) {
                return "Cannot reach MySQL. Check that the MySQL server is running and the port is correct.";
            }
        }
        return m;
    }
}
