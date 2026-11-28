package ru.osu.assistant.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

// Общий родитель для всех репозиториев.
// T - тип объектов, с которыми работает репозиторий (Lesson, Question, CheckResult).
// Каждый наследник обязан уметь сохранять объект и выдавать все записи,
// а подключение к базе и чтение нового id написаны здесь один раз.
public abstract class BaseRepository<T> {

    private final Database database;

    protected BaseRepository(Database database) {
        this.database = database;
    }

    // Сохранить объект в базу. После сохранения у объекта появляется id.
    public abstract void save(T item);

    // Получить все записи таблицы.
    public abstract List<T> findAll();

    protected Connection getConnection() throws SQLException {
        return database.getConnection();
    }

    // После INSERT база сама выдаёт id новой строки - забираем его.
    protected int readNewId(PreparedStatement statement) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
        }
        throw new SQLException("База не вернула id новой записи");
    }
}
