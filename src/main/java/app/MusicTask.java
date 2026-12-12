package app;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.*;

public class MusicTask {

    private static final String URL = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1";
    private static final String USER = "sa";
    private static final String PASS = "";

    public static void run() throws Exception {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {

            // Выполняем music-create.sql
            try (InputStream is = MusicTask.class.getClassLoader().getResourceAsStream("music-create.sql");
                 InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                StringBuilder sb = new StringBuilder();
                int c;
                while ((c = reader.read()) != -1) sb.append((char) c);
                try (Statement stmt = conn.createStatement()) {
                    for (String sql : sb.toString().split(";")) {
                        String t = sql.trim();
                        if (!t.isEmpty()) stmt.execute(t);
                    }
                }
            }

            // Задание 1: все композиции
            System.out.println("\n[Задание 1] Все композиции:");
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM study.music ORDER BY id")) {
                while (rs.next()) {
                    System.out.println("  id=" + rs.getInt("id") + ", name=" + rs.getString("name"));
                }
            }

            // Задание 2: без букв m и t (без учёта регистра)
            System.out.println("\n[Задание 2] Без букв m и t:");
            String sql2 = "SELECT * FROM study.music " +
                    "WHERE LOWER(name) NOT LIKE '%m%' AND LOWER(name) NOT LIKE '%t%' " +
                    "ORDER BY id";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql2)) {
                while (rs.next()) {
                    System.out.println("  " + rs.getString("name"));
                }
            }

            // Задание 3: добавить любимую композицию
            System.out.println("\n[Задание 3] Добавляю любимую композицию:");
            String sql3 = "INSERT INTO study.music (id, name) VALUES (?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql3)) {
                ps.setInt(1, 999);
                ps.setString(2, "My Favorite Song");
                int rows = ps.executeUpdate();
                System.out.println("  Добавлено строк: " + rows);
            }

            // Проверяем что добавилась
            System.out.println("  Проверка:");
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM study.music WHERE id = 999")) {
                while (rs.next()) {
                    System.out.println("    id=" + rs.getInt("id") + ", name=" + rs.getString("name"));
                }
            }
        }
    }
}