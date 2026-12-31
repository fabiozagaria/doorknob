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

    /** Entirely made up. The password deliberately does not look like a real service key. */
    private static final byte[] FAKE_FILE = """
            APP_ENV=production
            APP_DEBUG=false
            DB_HOST=127.0.0.1
            DB_PORT=5432
            DB_DATABASE=app
            DB_USERNAME=app_admin
            DB_PASSWORD=winter-lantern-42
            """.getBytes(StandardCharsets.UTF_8);

    private final transient TrapLogger trapLogger;

    TrapFilter(TrapLogger trapLogger) {
        this.trapLogger = trapLogger;
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!isTrap(request)) {
            chain.doFilter(request, response);
            return;
        }
        trapLogger.log(new TrapHit(request.getRemoteAddr(), request.getMethod(),
                request.getContextPath() + TRAP_PATH, request.getHeader("User-Agent")));
        sendFakeFile(request, response);
    }

    private static boolean isTrap(HttpServletRequest request) {
        return TRAP_METHODS.contains(request.getMethod()) && TRAP_PATH.equals(decodedPath(request));
    }

    /** The path decoded by the server, so that {@code /%2eenv} is recognised too. */
    private static String decodedPath(HttpServletRequest request) {
        String pathInfo = request.getPathInfo();
        return pathInfo == null ? request.getServletPath() : request.getServletPath() + pathInfo;
    }

    private static void sendFakeFile(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/plain;charset=UTF-8");
        response.setContentLength(FAKE_FILE.length);
        // A cached copy would hide later visits from us.
        response.setHeader("Cache-Control", "no-store");
        if (!"HEAD".equals(request.getMethod())) {
            response.getOutputStream().write(FAKE_FILE);
        }
    }
}
