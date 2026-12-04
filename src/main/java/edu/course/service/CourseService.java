package edu.course.service;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.model.Student;
import edu.course.model.StudentAccount;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 业务逻辑层：验证学生身份、筛选可选课程。
 * 不接触 Servlet / HTTP / Session 对象，也不维护用户会话。
 */
public class CourseService {

    private final CourseDao dao;

    public CourseService(CourseDao dao) {
        if (dao == null) {
            throw new IllegalArgumentException("CourseDao 不能为 null");
        }
        this.dao = dao;
    }

    /**
     * 登录成功返回新的 Student 对象，失败返回 null。
     * 学号与密码均按原始字符串精确比较，不做大小写转换，也不去除空格。
     */
    public Student login(String studentId, String password) {
        if (isBlank(studentId) || isBlank(password)) {
            return null;
        }
        StudentAccount account = dao.findStudentById(studentId);
        if (account == null) {
            return null;
        }
        if (!password.equals(account.password())) {
            return null;
        }
        return new Student(account.studentId(), account.studentName());
    }

    /**
     * 只保留 remaining > 0 的课程，并保持 courseId 升序；无符合条件返回空 List。
     */
    public List<Course> getAvailableCourses() {
        List<Course> all = dao.findAllCourses();
        List<Course> available = new ArrayList<>();
        for (Course course : all) {
            if (course.remaining() > 0) {
                available.add(course);
            }
        }
        available.sort(Comparator.comparing(Course::courseId));
        return List.copyOf(available);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
