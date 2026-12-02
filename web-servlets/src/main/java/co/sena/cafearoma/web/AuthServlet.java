package co.sena.cafearoma.web;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
public final class AuthServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, res);
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        if (req.getServletPath().equals("/logout")) {
            req.getSession().invalidate(); res.sendRedirect(req.getContextPath() + "/login"); return;
        }
        String expected = System.getenv().getOrDefault("APP_PASSWORD", "");
        String user = req.getParameter("email"), password = req.getParameter("password");
        if (!expected.isEmpty() && password != null && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), password.getBytes(StandardCharsets.UTF_8))
                && ("admin@cafearoma.co".equals(user) || "empleado@cafearoma.co".equals(user))) {
            req.changeSessionId(); req.getSession().setAttribute("user", user);
            req.getSession().setAttribute("role", user.startsWith("admin@") ? "ADMIN" : "EMPLOYEE");
            res.sendRedirect(req.getContextPath() + "/productos"); return;
        }
        req.setAttribute("error", "Correo o contraseña incorrectos."); res.setStatus(401); doGet(req, res);
    }
}
