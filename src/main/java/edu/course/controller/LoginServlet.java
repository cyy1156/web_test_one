package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Student;
import edu.course.service.CourseService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 登录接口：POST /api/login
 * 只负责 HTTP 参数解析、会话管理和响应输出，业务判断交给 CourseService。
 */
@WebServlet("/api/login")
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final int SESSION_TIMEOUT_SECONDS = 1800;
    private static final String SESSION_ATTR_STUDENT_ID = "studentId";
    private static final String FORM_CONTENT_TYPE = "application/x-www-form-urlencoded";

    private final transient CourseService service = new CourseService(new CourseDao());

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        try {
            if (!isFormUrlEncoded(request)) {
                rejectWithInvalidParameter(request, response);
                return;
            }
            if (request.getQueryString() != null) {
                rejectWithInvalidParameter(request, response);
                return;
            }

            String[] studentIds = request.getParameterValues("studentId");
            String[] passwords = request.getParameterValues("password");
            if (studentIds == null || studentIds.length != 1
                    || passwords == null || passwords.length != 1) {
                rejectWithInvalidParameter(request, response);
                return;
            }

            String studentId = studentIds[0];
            String password = passwords[0];
            if (isBlank(studentId) || isBlank(password)) {
                rejectWithInvalidParameter(request, response);
                return;
            }

            Student student = service.login(studentId, password);
            if (student == null) {
                invalidateSession(request);
                JsonResponse.write(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "INVALID_CREDENTIALS", "学号或密码错误", "null");
                return;
            }

            invalidateSession(request);
            HttpSession session = request.getSession(true);
            session.setAttribute(SESSION_ATTR_STUDENT_ID, student.studentId());
            session.setMaxInactiveInterval(SESSION_TIMEOUT_SECONDS);

            String data = "{\"studentId\":" + JsonResponse.quote(student.studentId())
                    + ",\"studentName\":" + JsonResponse.quote(student.studentName()) + "}";
            JsonResponse.write(response, HttpServletResponse.SC_OK, "SUCCESS", "登录成功", data);

        } catch (RuntimeException e) {
            getServletContext().log("登录处理发生内部错误：" + e.getClass().getSimpleName());
            invalidateSession(request);
            JsonResponse.write(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "INTERNAL_ERROR", "服务器内部错误", "null");
        }
    }

    private static void rejectWithInvalidParameter(HttpServletRequest request,
                                                   HttpServletResponse response) throws IOException {
        invalidateSession(request);
        JsonResponse.write(response, HttpServletResponse.SC_BAD_REQUEST,
                "INVALID_PARAMETER", "学号和密码参数无效", "null");
    }

    private static boolean isFormUrlEncoded(HttpServletRequest request) {
        String contentType = request.getContentType();
        if (contentType == null) {
            return false;
        }
        return contentType.toLowerCase(Locale.ROOT).startsWith(FORM_CONTENT_TYPE);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static void invalidateSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            try {
                session.invalidate();
            } catch (IllegalStateException alreadyInvalidated) {
                // 会话已失效，无需处理
            }
        }
    }
}
