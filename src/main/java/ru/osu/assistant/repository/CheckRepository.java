package ru.osu.assistant.repository;

import org.springframework.stereotype.Repository;
import ru.osu.assistant.model.Assignment;
import ru.osu.assistant.model.CheckResult;
import ru.osu.assistant.model.Submission;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Работа с таблицами проверки: assignment (задания), submission (работы студентов)
// и check_result (результаты проверки).
@Repository
public class CheckRepository extends BaseRepository<CheckResult> {

    public CheckRepository(Database database) {
        super(database);
    }

    public void saveAssignment(Assignment assignment) {
        String sql = "INSERT INTO assignment (title, type, task_text, reference, max_score) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, assignment.getTitle());
            statement.setString(2, assignment.getType().name());
            statement.setString(3, assignment.getTaskText());
            statement.setString(4, assignment.getReference());
            statement.setDouble(5, assignment.getMaxScore());
            statement.executeUpdate();
            assignment.setId(readNewId(statement));
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось сохранить задание", e);
        }
    }

    public void saveSubmission(Submission submission) {
        String sql = "INSERT INTO submission (assignment_id, work_code, answer_text) VALUES (?, ?, ?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, submission.getAssignmentId());
            statement.setString(2, submission.getWorkCode());
            statement.setString(3, submission.getAnswerText());
            statement.executeUpdate();
            submission.setId(readNewId(statement));
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось сохранить работу студента", e);
        }
    }

    @Override
    public void save(CheckResult result) {
        String sql = "INSERT INTO check_result (submission_id, score, max_score, comment, checked_by_ai, checked_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, result.getSubmission().getId());
            statement.setDouble(2, result.getScore());
            statement.setDouble(3, result.getMaxScore());
            statement.setString(4, result.getComment());
            statement.setInt(5, result.isCheckedByAi() ? 1 : 0);   // в SQLite нет типа boolean
            statement.setString(6, result.getCheckedAt().toString());
            statement.executeUpdate();
            result.setId(readNewId(statement));
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось сохранить результат проверки", e);
        }
    }

    @Override
    public List<CheckResult> findAll() {
        List<CheckResult> results = new ArrayList<>();
        String sql = "SELECT r.*, s.assignment_id, s.work_code, s.answer_text "
                + "FROM check_result r JOIN submission s ON s.id = r.submission_id ORDER BY r.id DESC";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                Submission submission = new Submission(rs.getInt("assignment_id"),
                        rs.getString("work_code"), rs.getString("answer_text"));
                submission.setId(rs.getInt("submission_id"));

                CheckResult result = new CheckResult(submission, rs.getDouble("score"), rs.getDouble("max_score"),
                        rs.getString("comment"), rs.getInt("checked_by_ai") == 1);
                result.setId(rs.getInt("id"));
                result.setCheckedAt(LocalDateTime.parse(rs.getString("checked_at")));
                results.add(result);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось прочитать результаты проверки", e);
        }
        return results;
    }
}
