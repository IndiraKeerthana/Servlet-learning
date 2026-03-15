package servlets;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Handles POST from login form. Validates credentials, creates session,
 * and redirects to index.html on success.
 */
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        if (username == null || password == null
                || (username = username.trim()).isEmpty()
                || (password = password.trim()).isEmpty()) {
            response.sendRedirect(getContextPath(request) + "/login.html?error=missing");
            return;
        }

        if (!validateCredentials(username, password)) {
            response.sendRedirect(getContextPath(request) + "/login.html?error=invalid");
            return;
        }

        HttpSession session = request.getSession(true);
        session.setAttribute("username", username);
        session.setAttribute("lastActivity", System.currentTimeMillis());

        response.sendRedirect(getContextPath(request) + "/index.html");
    }

    private boolean validateCredentials(String username, String password) {
        switch (username.toLowerCase()) {
            case "alice":
                return "pass123".equals(password);
            case "bob":
                return "library@99".equals(password);
            case "librarian":
                return "admin2024".equals(password);
            default:
                return false;
        }
    }

    private String getContextPath(HttpServletRequest request) {
        String ctx = request.getContextPath();
        return (ctx == null || ctx.isEmpty()) ? "" : ctx;
    }
}
