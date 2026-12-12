package app;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Лабораторная №7: JDBC ===\n");

        System.out.println("--- Задания 1-3: Музыка ---");
        MusicTask.run();

        System.out.println("\n--- Задания 4-8: Книги из JSON ---");
        BooksTask.run();
    }
}