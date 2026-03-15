package filters;

import java.io.IOException;
import java.io.InputStream;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * ╔══════════════════════════════════════════════════════════╗
 * ║          ACE College Library — GuestEntranceFilter       ║
 * ╠══════════════════════════════════════════════════════════╣
 * ║  MISSION 1 │ Guest Entrance                             ║
 * ║             │ → Show library_rules.html first           ║
 * ║             │ → If missing, fall back to login.html     ║
 * ╠══════════════════════════════════════════════════════════╣
 * ║  MISSION 2 │ Friendly 404                               ║
 * ║             │ → Bad book URL → book_not_found.html      ║
 * ╠══════════════════════════════════════════════════════════╣
 * ║  MISSION 3 │ Session Security                           ║
 * ║             │ → Idle > 2 min → invalidate session       ║
 * ╚══════════════════════════════════════════════════════════╝
 */
public class GuestEntranceFilter implements Filter {

    // 2 minutes in milliseconds
    private static final long TIMEOUT_MS = 2 * 60 * 1000L;

    private ServletContext context;

    @Override
    public void init(FilterConfig config) throws ServletException {
        this.context = config.getServletContext();
        context.log("GuestEntranceFilter initialized.");
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest  request  = (HttpServletRequest)  req;
        HttpServletResponse response = (HttpServletResponse) res;

        String uri = request.getRequestURI();                  // e.g. /ACE-Intellectual-Hub/findBook/Magic123
        String ctx = request.getContextPath();                 // e.g. /ACE-Intellectual-Hub

        // Strip context path → relative path
        String path = uri.substring(ctx.length());             // e.g. /findBook/Magic123

        // ─────────────────────────────────────────────────────────
        // Always allow static assets and public pages through
        // ─────────────────────────────────────────────────────────
        if (isPublicResource(path)) {
            chain.doFilter(request, response);
            return;
        }

        // ═════════════════════════════════════════════════════════
        // MISSION 2 — Friendly 404 for bad /findBook/* URLs
        // ═════════════════════════════════════════════════════════
        if (path.startsWith("/findBook/")) {
            String bookId = path.substring("/findBook/".length()).toUpperCase();

            if (!isKnownBook(bookId)) {
                // Don't show ugly white screen — forward to friendly page
                request.setAttribute("searchedId", bookId);
                request.getRequestDispatcher("/book_not_found.html")
                       .forward(request, response);
                return;
            }
            // Known book — let it pass through
            chain.doFilter(request, response);
            return;
        }

        // ═════════════════════════════════════════════════════════
        // MISSION 3 — Session Security: auto-expire after 2 min
        // ═════════════════════════════════════════════════════════
        HttpSession session = request.getSession(false);

        if (session != null && session.getAttribute("username") != null) {
            Long lastActivity = (Long) session.getAttribute("lastActivity");

            if (lastActivity != null) {
                long idleTime = System.currentTimeMillis() - lastActivity;

                if (idleTime > TIMEOUT_MS) {
                    // Student was idle > 2 minutes → clear their session
                    session.invalidate();
                    response.sendRedirect(ctx + "/login.html?timeout=true");
                    return;
                }
            }
            // Still active — refresh the last-activity stamp
            session.setAttribute("lastActivity", System.currentTimeMillis());

            // Logged-in user → allow through
            chain.doFilter(request, response);
            return;
        }

        // ═════════════════════════════════════════════════════════
        // MISSION 1 — Guest Entrance
        // No session / not logged in → show rules first
        // ═════════════════════════════════════════════════════════

        // Already heading to login or rules → don't loop
        if (path.equals("/login") || path.equals("/login.html")
                || path.equals("/library_rules.html")) {
            chain.doFilter(request, response);
            return;
        }

        // Check if library_rules.html exists on the server
        InputStream rules = context.getResourceAsStream("/library_rules.html");

        if (rules != null) {
            rules.close();
            // Show rules page first (guest entrance)
            response.sendRedirect(ctx + "/library_rules.html");
        } else {
            // Rules page missing — fall back directly to login
            response.sendRedirect(ctx + "/login.html");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Helper: known book IDs in the catalog
    // ─────────────────────────────────────────────────────────────
    private boolean isKnownBook(String bookId) {
        switch (bookId) {
            case "CS101": case "DB202": case "OS303":
            case "NET404": case "ML505": case "WEB606":
                return true;
            default:
                return false;
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Helper: resources that never need a session check
    // ─────────────────────────────────────────────────────────────
    private boolean isPublicResource(String path) {
        return path.endsWith(".css")
            || path.endsWith(".js")
            || path.endsWith(".png")
            || path.endsWith(".ico")
            || path.equals("/library_rules.html")
            || path.equals("/login.html")
            || path.equals("/book_not_found.html")
            || path.equals("/login")       // POST target
            || path.equals("/logout");
    }

    @Override
    public void destroy() {
        context.log("GuestEntranceFilter destroyed.");
    }
}
