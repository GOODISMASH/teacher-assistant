package ru.osu.assistant.repository;

import org.springframework.stereotype.Repository;
import ru.osu.assistant.model.Lesson;
import ru.osu.assistant.model.LessonPlan;
import ru.osu.assistant.model.LessonType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Работа с таблицами lesson (занятия) и lesson_plan (планы занятий).
@Repository
public class LessonRepository extends BaseRepository<Lesson> {

    // Общая часть запроса для планов: JOIN сразу подтягивает занятие, к которому относится план
    private static final String PLAN_SELECT =
            "SELECT p.id AS plan_id, p.plan_text, p.generation_sec, p.rating, p.created_at AS plan_created, l.* "
                    + "FROM lesson_plan p JOIN lesson l ON l.id = p.lesson_id ";

    public LessonRepository(Database database) {
        super(database);
    }

    @Override
    public void save(Lesson lesson) {
        String sql = "INSERT INTO lesson (discipline, topic, lesson_type, duration_min, course, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, lesson.getDiscipline());
            statement.setString(2, lesson.getTopic());
            statement.setString(3, lesson.getType().name());
            statement.setInt(4, lesson.getDurationMinutes());
            statement.setInt(5, lesson.getCourse());
            statement.setString(6, lesson.getCreatedAt().toString());
            statement.executeUpdate();
            lesson.setId(readNewId(statement));
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось сохранить занятие", e);
        }
    }

    @Override
    public List<Lesson> findAll() {
        List<Lesson> lessons = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM lesson ORDER BY id DESC");
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                lessons.add(readLesson(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось прочитать занятия", e);
        }
        return lessons;
    }

    // Возвращает занятие по id или null, если такого нет.
    public Lesson findById(int id) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM lesson WHERE id = ?")) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return readLesson(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось найти занятие", e);
        }
        return null;
    }

    public void savePlan(LessonPlan plan) {
        String sql = "INSERT INTO lesson_plan (lesson_id, plan_text, generation_sec, rating, created_at) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, plan.getLesson().getId());
            statement.setString(2, plan.getText());
            statement.setDouble(3, plan.getGenerationSeconds());
            statement.setInt(4, plan.getRating());
            statement.setString(5, plan.getCreatedAt().toString());
            statement.executeUpdate();
            plan.setId(readNewId(statement));
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось сохранить план занятия", e);
        }
    }

    public List<LessonPlan> findAllPlans() {
        List<LessonPlan> plans = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(PLAN_SELECT + "ORDER BY p.id DESC");
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                plans.add(readPlan(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось прочитать планы занятий", e);
        }
        return plans;
    }

    public LessonPlan findPlanById(int id) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(PLAN_SELECT + "WHERE p.id = ?")) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return readPlan(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось найти план занятия", e);
        }
        return null;
    }

    public void updatePlanRating(int planId, int rating) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("UPDATE lesson_plan SET rating = ? WHERE id = ?")) {
            statement.setInt(1, rating);
            statement.setInt(2, planId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось сохранить оценку плана", e);
        }
    }

    // Собирает объект Lesson из текущей строки результата запроса.
    private Lesson readLesson(ResultSet rs) throws SQLException {
        Lesson lesson = new Lesson();
        lesson.setId(rs.getInt("id"));
        lesson.setDiscipline(rs.getString("discipline"));
        lesson.setTopic(rs.getString("topic"));
        lesson.setType(LessonType.valueOf(rs.getString("lesson_type")));
        lesson.setDurationMinutes(rs.getInt("duration_min"));
        lesson.setCourse(rs.getInt("course"));
        lesson.setCreatedAt(LocalDateTime.parse(rs.getString("created_at")));
        return lesson;
    }

    private LessonPlan readPlan(ResultSet rs) throws SQLException {
        LessonPlan plan = new LessonPlan();
        plan.setId(rs.getInt("plan_id"));
        plan.setLesson(readLesson(rs));
        plan.setText(rs.getString("plan_text"));
        plan.setGenerationSeconds(rs.getDouble("generation_sec"));
        plan.setRating(rs.getInt("rating"));
        plan.setCreatedAt(LocalDateTime.parse(rs.getString("plan_created")));
        return plan;
    }
}
