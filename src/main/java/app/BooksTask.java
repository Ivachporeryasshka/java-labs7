package app;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.List;

public class BooksTask {

    private static final String URL = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1";
    private static final String USER = "sa";
    private static final String PASS = "";

    public static class Book {
        public String name;
        public String author;
        public int publishingYear;
        public String isbn;
        public String publisher;
    }

    public static class Visitor {
        public String name;
        public String surname;
        public String phone;
        public boolean subscribed;
        public List<Book> favoriteBooks;
    }

    public static void run() throws Exception {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {

            // Создаём таблицы
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("CREATE TABLE IF NOT EXISTS visitors (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY, " +
                        "name VARCHAR(255) NOT NULL, " +
                        "surname VARCHAR(255) NOT NULL, " +
                        "phone VARCHAR(50), " +
                        "subscribed BOOLEAN, " +
                        "UNIQUE(name, surname))");

                stmt.execute("CREATE TABLE IF NOT EXISTS books (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY, " +
                        "name VARCHAR(255) NOT NULL, " +
                        "author VARCHAR(255) NOT NULL, " +
                        "publishing_year INT, " +
                        "isbn VARCHAR(50), " +
                        "publisher VARCHAR(255), " +
                        "UNIQUE(isbn))");

                stmt.execute("CREATE TABLE IF NOT EXISTS visitor_books (" +
                        "visitor_id INT NOT NULL, " +
                        "book_id INT NOT NULL, " +
                        "PRIMARY KEY(visitor_id, book_id), " +
                        "FOREIGN KEY(visitor_id) REFERENCES visitors(id), " +
                        "FOREIGN KEY(book_id) REFERENCES books(id))");
            }

            // Читаем JSON
            Gson gson = new Gson();
            try (InputStream is = BooksTask.class.getClassLoader().getResourceAsStream("books.json");
                 InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                List<Visitor> visitors = gson.fromJson(reader, new TypeToken<List<Visitor>>() {}.getType());

                // Trim всех строк (в JSON пробелы в ключах и значениях)
                visitors.forEach(v -> {
                    v.name = trim(v.name);
                    v.surname = trim(v.surname);
                    v.phone = trim(v.phone);
                    if (v.favoriteBooks != null) {
                        v.favoriteBooks.forEach(b -> {
                            b.name = trim(b.name);
                            b.author = trim(b.author);
                            b.isbn = trim(b.isbn);
                            b.publisher = trim(b.publisher);
                        });
                    }
                });

                // Задание 4: загрузка уникальных записей
                System.out.println("\n[Задание 4] Загрузка данных из JSON...");
                int visitorCount = 0, bookCount = 0;
                for (Visitor v : visitors) {
                    int visitorId = insertVisitor(conn, v.name, v.surname, v.phone, v.subscribed);
                    visitorCount++;
                    if (v.favoriteBooks != null) {
                        for (Book b : v.favoriteBooks) {
                            int bookId = insertBook(conn, b.name, b.author, b.publishingYear, b.isbn, b.publisher);
                            linkVisitorBook(conn, visitorId, bookId);
                            bookCount++;
                        }
                    }
                }
                System.out.println("  Загружено посетителей: " + visitorCount);
                System.out.println("  Загружено книг (связей): " + bookCount);

                // Задание 5: сортировка книг по году
                System.out.println("\n[Задание 5] Книги, отсортированные по году издания:");
                String sql5 = "SELECT name, author, publishing_year FROM books ORDER BY publishing_year";
                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql5)) {
                    while (rs.next()) {
                        System.out.println("  " + rs.getInt("publishing_year") + " — " +
                                rs.getString("name") + " (" + rs.getString("author") + ")");
                    }
                }

                // Задание 6: книги до 2000 года
                System.out.println("\n[Задание 6] Книги до 2000 года:");
                String sql6 = "SELECT name, author, publishing_year FROM books " +
                        "WHERE publishing_year < 2000 ORDER BY publishing_year";
                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql6)) {
                    while (rs.next()) {
                        System.out.println("  " + rs.getInt("publishing_year") + " — " +
                                rs.getString("name") + " (" + rs.getString("author") + ")");
                    }
                }

                // Задание 7: добавить себя и любимые книги
                System.out.println("\n[Задание 7] Добавляю себя и любимые книги:");
                int myId = insertVisitor(conn, "Иван", "Найденов", "555-000-0000", true);
                int b1 = insertBook(conn, "The Lord of the Rings", "J.R.R. Tolkien", 1954, "0395026468", "Allen & Unwin");
                int b2 = insertBook(conn, "1984", "George Orwell", 1949, "0451534852", "Signet Classics");
                linkVisitorBook(conn, myId, b1);
                linkVisitorBook(conn, myId, b2);
                System.out.println("  Данные добавлены.");

                // Читаем обратно
                System.out.println("  Мои данные из базы:");
                String sql7 = "SELECT v.name, v.surname, b.name AS book_name, b.author " +
                        "FROM visitors v " +
                        "JOIN visitor_books vb ON v.id = vb.visitor_id " +
                        "JOIN books b ON vb.book_id = b.id " +
                        "WHERE v.surname = 'Найденов'";
                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql7)) {
                    while (rs.next()) {
                        System.out.println("    " + rs.getString("name") + " " + rs.getString("surname") +
                                " — " + rs.getString("book_name") + " (" + rs.getString("author") + ")");
                    }
                }

                // Задание 8: удаление таблиц
                System.out.println("\n[Задание 8] Удаление таблиц visitors, books, visitor_books:");
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("DROP TABLE IF EXISTS visitor_books");
                    stmt.execute("DROP TABLE IF EXISTS books");
                    stmt.execute("DROP TABLE IF EXISTS visitors");
                    System.out.println("  Таблицы удалены.");
                }
            }
        }
    }

    private static int insertVisitor(Connection conn, String name, String surname, String phone, boolean subscribed) throws SQLException {
        String sql = "MERGE INTO visitors (name, surname, phone, subscribed) KEY(name, surname) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, surname);
            ps.setString(3, phone);
            ps.setBoolean(4, subscribed);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM visitors WHERE name = ? AND surname = ?")) {
            ps.setString(1, name);
            ps.setString(2, surname);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("id");
            }
        }
        return -1;
    }

    private static int insertBook(Connection conn, String name, String author, int year, String isbn, String publisher) throws SQLException {
        String sql = "MERGE INTO books (name, author, publishing_year, isbn, publisher) KEY(isbn) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, author);
            ps.setInt(3, year);
            ps.setString(4, isbn);
            ps.setString(5, publisher);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM books WHERE isbn = ?")) {
            ps.setString(1, isbn);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("id");
            }
        }
        return -1;
    }

    private static void linkVisitorBook(Connection conn, int visitorId, int bookId) throws SQLException {
        String sql = "MERGE INTO visitor_books (visitor_id, book_id) KEY(visitor_id, book_id) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, visitorId);
            ps.setInt(2, bookId);
            ps.executeUpdate();
        }
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}