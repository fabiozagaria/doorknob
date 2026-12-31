package io.github.fabiozagaria.doorknob;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Answers {@code /.env} with a fake file and reports the visit. Everything else passes through. */
class TrapFilter extends HttpFilter {

    private static final String TRAP_PATH = "/.env";

    private static final Set<String> TRAP_METHODS = Set.of("GET", "HEAD");

    /** Entirely made up. {@code %1$s} is the bait password, reused as people often do. */
    private static final String FAKE_FILE = """
            APP_ENV=production
            APP_DEBUG=false
            DB_HOST=127.0.0.1
            DB_PORT=5432
            DB_DATABASE=app
            DB_USERNAME=app_admin
            DB_PASSWORD=%1$s
            ADMIN_USERNAME=admin
            ADMIN_PASSWORD=%1$s
            """;

    private final transient Baits baits;

    private final transient TrapLogger trapLogger;

    private final transient Suspects suspects;

    TrapFilter(Baits baits, TrapLogger trapLogger, Suspects suspects) {
        this.baits = baits;
        this.trapLogger = trapLogger;
        this.suspects = suspects;
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!isTrap(request)) {
            chain.doFilter(request, response);
            return;
        }
        String ip = request.getRemoteAddr();
        String bait = baits.idFor(ip);
        trapLogger.trapVisited(new TrapHit(ip, request.getMethod(), request.getContextPath() + TRAP_PATH,
                bait, request.getHeader("User-Agent")));
        suspects.trapVisited(ip, bait);
        sendFakeFile(FAKE_FILE.formatted(baits.passwordFor(ip)), request, response);
    }

    private static boolean isTrap(HttpServletRequest request) {
        return TRAP_METHODS.contains(request.getMethod()) && TRAP_PATH.equals(decodedPath(request));
    }

    /** The path decoded by the server, so that {@code /%2eenv} is recognised too. */
    private static String decodedPath(HttpServletRequest request) {
        String pathInfo = request.getPathInfo();
        return pathInfo == null ? request.getServletPath() : request.getServletPath() + pathInfo;
    }

    private static void sendFakeFile(String content, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        byte[] body = content.getBytes(StandardCharsets.UTF_8);
        response.setContentType("text/plain;charset=UTF-8");
        response.setContentLength(body.length);
        // A cached copy would hide later visits from us.
        response.setHeader("Cache-Control", "no-store");
        if (!"HEAD".equals(request.getMethod())) {
            response.getOutputStream().write(body);
        }
    }
}
