package co.sena.cafearoma.web;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;
public final class AccessFilter implements Filter {
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8"); response.setCharacterEncoding("UTF-8");
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("Content-Security-Policy", "default-src 'self'; style-src 'self'; script-src 'self'; img-src 'self' data:; frame-ancestors 'none'; form-action 'self'");
        String path = req.getServletPath();
        HttpSession session = req.getSession();
        if (session.getAttribute("csrf") == null) { session.setAttribute("csrf", UUID.randomUUID().toString()); }
        if (req.getMethod().equals("POST") && !session.getAttribute("csrf").equals(req.getParameter("csrf"))) {
            res.sendError(403, "Solicitud no autorizada."); return;
        }
        if (!path.equals("/login") && !path.startsWith("/assets/") && session.getAttribute("user") == null) {
            res.sendRedirect(req.getContextPath() + "/login"); return;
        }
        if (session.getAttribute("user") != null && !"ADMIN".equals(session.getAttribute("role")) && !path.equals("/logout") && !path.equals("/login") && !path.startsWith("/assets/")) {
            res.sendError(403, "El catálogo es de administración."); return;
        }
        res.setHeader("Cache-Control", "no-store"); chain.doFilter(request, response);
    }
}
