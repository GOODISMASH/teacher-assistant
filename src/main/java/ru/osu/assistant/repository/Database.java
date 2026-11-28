package ru.osu.assistant.repository;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Подключение к базе данных SQLite через JDBC.
// Таблицы создаются сами при первом запуске программы.
@Component
public class Database {

    private final String url;

    public Database(@Value("${db.url}") String url) {
        this.url = url;
    }

    // Открывает новое соединение с базой. Закрывает его тот, кто вызвал метод.
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url);
    }

    // Spring вызывает этот метод сам, сразу после создания объекта.
    @PostConstruct
    public void createTables() {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS lesson (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        discipline TEXT NOT NULL,
                        topic TEXT NOT NULL,
                        lesson_type TEXT NOT NULL,
                        duration_min INTEGER NOT NULL,
                        course INTEGER NOT NULL,
                        created_at TEXT NOT NULL
                    )""");

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS lesson_plan (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        lesson_id INTEGER NOT NULL REFERENCES lesson(id),
                        plan_text TEXT NOT NULL,
                        generation_sec REAL NOT NULL,
                        rating INTEGER NOT NULL DEFAULT 0,
                        created_at TEXT NOT NULL
                    )""");

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS question (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        lesson_id INTEGER NOT NULL REFERENCES lesson(id),
                        text TEXT NOT NULL,
                        rating INTEGER NOT NULL DEFAULT 0
                    )""");

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS assignment (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        title TEXT NOT NULL,
                        type TEXT NOT NULL,
                        task_text TEXT,
                        reference TEXT NOT NULL,
                        max_score REAL NOT NULL
                    )""");

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS submission (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        assignment_id INTEGER NOT NULL REFERENCES assignment(id),
                        work_code TEXT NOT NULL,
                        answer_text TEXT NOT NULL
                    )""");

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS check_result (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        submission_id INTEGER NOT NULL REFERENCES submission(id),
                        score REAL NOT NULL,
                        max_score REAL NOT NULL,
                        comment TEXT,
                        checked_by_ai INTEGER NOT NULL,
                        checked_at TEXT NOT NULL
                    )""");

        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось подготовить базу данных: " + e.getMessage(), e);
        }
    }
}
