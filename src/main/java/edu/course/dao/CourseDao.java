package edu.course.dao;

import edu.course.model.Course;
import edu.course.model.StudentAccount;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据访问层：只负责连接数据库、执行查询、映射结果、释放资源。
 * 不实现登录验证，也不实现可选课程过滤。
 */
public class CourseDao {

    private static final String ENV_DB_URL = "COURSE_DB_URL";
    private static final String ENV_DB_USER = "COURSE_DB_USER";
    private static final String ENV_DB_PASSWORD = "COURSE_DB_PASSWORD";

    /**
     * 数据库不可达时不允许无限等待：连接与查询各自最多 5 秒。
     * 否则主机丢包时 Tomcat 请求线程会被占住到 TCP 超时（Windows 约 21 秒）。
     */
    private static final int TIMEOUT_SECONDS = 5;

    static {
        DriverManager.setLoginTimeout(TIMEOUT_SECONDS);
    }

    private static final String SQL_FIND_STUDENT_BY_ID =
            "SELECT student_id, student_name, password "
                    + "FROM student_account WHERE student_id = ?";

    private static final String SQL_FIND_ALL_COURSES =
            "SELECT course_id, course_name, teacher_name, credits, capacity, remaining "
                    + "FROM course ORDER BY course_id ASC";

    public CourseDao() {
    }

    /**
     * 按完整学号精确匹配，区分大小写；找不到、null 或空字符串返回 null。
     * 本方法不验证密码。
     */
    public StudentAccount findStudentById(String studentId) {
        if (studentId == null || studentId.isEmpty()) {
            return null;
        }
        try (Connection conn = openConnection();
             PreparedStatement stmt = conn.prepareStatement(SQL_FIND_STUDENT_BY_ID)) {
            stmt.setQueryTimeout(TIMEOUT_SECONDS);
            stmt.setString(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new StudentAccount(
                        rs.getString("student_id"),
                        rs.getString("student_name"),
                        rs.getString("password"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("数据库访问失败：查询学生账号", e);
        }
    }

    /**
     * 返回全部课程（包括满员课程），按 courseId 升序；无数据返回空 List。
     */
    public List<Course> findAllCourses() {
        List<Course> courses = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement stmt = conn.prepareStatement(SQL_FIND_ALL_COURSES)) {
            stmt.setQueryTimeout(TIMEOUT_SECONDS);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    courses.add(new Course(
                            rs.getString("course_id"),
                            rs.getString("course_name"),
                            rs.getString("teacher_name"),
                            rs.getInt("credits"),
                            rs.getInt("capacity"),
                            rs.getInt("remaining")));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("数据库访问失败：查询课程列表", e);
        }
        return List.copyOf(courses);
    }

    /**
     * 每次查询都新开连接，避免在请求之间共享可变 Connection。
     * 连接配置只从进程环境变量读取。
     */
    private Connection openConnection() throws SQLException {
        loadDriver();

        String url = System.getenv(ENV_DB_URL);
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("未配置数据库连接环境变量 " + ENV_DB_URL);
        }
        String user = System.getenv(ENV_DB_USER);
        String password = System.getenv(ENV_DB_PASSWORD);
        if (user == null || user.isBlank()) {
            return DriverManager.getConnection(url);
        }
        return DriverManager.getConnection(url, user, password == null ? "" : password);
    }

    private static void loadDriver() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("未找到数据库驱动", e);
        }
    }
}
