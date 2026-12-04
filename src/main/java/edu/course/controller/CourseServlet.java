package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.service.CourseService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 可选课程接口：GET /api/courses
 * 会话检查与 JSON 输出在本层完成，课程筛选规则交给 CourseService。
 */
@WebServlet("/api/courses")
public class CourseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String SESSION_ATTR_STUDENT_ID = "studentId";

    private final transient CourseService service = new CourseService(new CourseDao());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        try {
            HttpSession session = request.getSession(false);
            Object value = (session == null) ? null : session.getAttribute(SESSION_ATTR_STUDENT_ID);
            if (!(value instanceof String studentId) || studentId.isBlank()) {
                JsonResponse.write(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "UNAUTHORIZED", "请先登录", "null");
                return;
            }

            List<Course> courses = service.getAvailableCourses();
            JsonResponse.write(response, HttpServletResponse.SC_OK,
                    "SUCCESS", "查询成功", toJsonArray(courses));

        } catch (RuntimeException e) {
            getServletContext().log("课程查询发生内部错误：" + e.getClass().getSimpleName());
            JsonResponse.write(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "INTERNAL_ERROR", "服务器内部错误", "null");
        }
    }

    private static String toJsonArray(List<Course> courses) {
        StringBuilder sb = new StringBuilder(256);
        sb.append('[');
        for (int i = 0; i < courses.size(); i++) {
            Course course = courses.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append("{\"courseId\":").append(JsonResponse.quote(course.courseId()))
                    .append(",\"courseName\":").append(JsonResponse.quote(course.courseName()))
                    .append(",\"teacherName\":").append(JsonResponse.quote(course.teacherName()))
                    .append(",\"credits\":").append(course.credits())
                    .append(",\"capacity\":").append(course.capacity())
                    .append(",\"remaining\":").append(course.remaining())
                    .append('}');
        }
        sb.append(']');
        return sb.toString();
    }
}
