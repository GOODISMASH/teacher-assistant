package ru.osu.assistant.repository;

import org.springframework.stereotype.Repository;
import ru.osu.assistant.model.Question;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// Работа с таблицей question (вопросы к семинару и их оценки).
@Repository
public class QuestionRepository extends BaseRepository<Question> {

    public QuestionRepository(Database database) {
        super(database);
    }

    @Override
    public void save(Question question) {
        try (Connection connection = getConnection()) {
            insert(connection, question);
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось сохранить вопрос", e);
        }
    }

    // Сохраняет сразу несколько вопросов в одной транзакции:
    // либо сохранятся все вопросы, либо ни одного.
    public void saveAll(List<Question> questions) {
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                for (Question question : questions) {
                    insert(connection, question);
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось сохранить вопросы", e);
        }
    }

    @Override
    public List<Question> findAll() {
        List<Question> questions = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM question ORDER BY id");
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                questions.add(readQuestion(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось прочитать вопросы", e);
        }
        return questions;
    }

    public List<Question> findByLessonId(int lessonId) {
        List<Question> questions = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM question WHERE lesson_id = ? ORDER BY id")) {
            statement.setInt(1, lessonId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    questions.add(readQuestion(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось прочитать вопросы занятия", e);
        }
        return questions;
    }

    public void updateRating(int questionId, int rating) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("UPDATE question SET rating = ? WHERE id = ?")) {
            statement.setInt(1, rating);
            statement.setInt(2, questionId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось сохранить оценку вопроса", e);
        }
    }

    // INSERT вынесен отдельно, чтобы им пользовались и save, и saveAll.
    private void insert(Connection connection, Question question) throws SQLException {
        String sql = "INSERT INTO question (lesson_id, text, rating) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, question.getLessonId());
            statement.setString(2, question.getText());
            statement.setInt(3, question.getRating());
            statement.executeUpdate();
            question.setId(readNewId(statement));
        }
    }

    private Question readQuestion(ResultSet rs) throws SQLException {
        Question question = new Question();
        question.setId(rs.getInt("id"));
        question.setLessonId(rs.getInt("lesson_id"));
        question.setText(rs.getString("text"));
        question.setRating(rs.getInt("rating"));
        return question;
    }
}
