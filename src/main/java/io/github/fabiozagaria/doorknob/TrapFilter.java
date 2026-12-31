package io.github.fabiozagaria.doorknob;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Answers the addresses of the traps with fake content and reports the visit. Everything else passes through. */
class TrapFilter extends HttpFilter {

    private static final Set<String> TRAP_METHODS = Set.of("GET", "HEAD");

    private final transient Map<String, Trap> trapsByPath;

    private final transient Baits baits;

    private final transient TrapLogger trapLogger;

    private final transient Suspects suspects;

    TrapFilter(List<Trap> traps, Baits baits, TrapLogger trapLogger, Suspects suspects) {
        this.trapsByPath = traps.stream().collect(Collectors.toUnmodifiableMap(Trap::path, trap -> trap));
        this.baits = baits;
        this.trapLogger = trapLogger;
        this.suspects = suspects;
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        Trap trap = findTrap(request);
        if (trap == null) {
            chain.doFilter(request, response);
            return;
        }
        String ip = request.getRemoteAddr();
        String bait = baits.idFor(ip);
        trapLogger.trapVisited(new TrapHit(ip, request.getMethod(), request.getContextPath() + trap.path(),
                bait, request.getHeader("User-Agent")));
        suspects.trapVisited(ip, bait);
        sendFakeContent(trap, baits.passwordFor(ip), request, response);
    }

    private Trap findTrap(HttpServletRequest request) {
        return TRAP_METHODS.contains(request.getMethod()) ? trapsByPath.get(decodedPath(request)) : null;
    }

    /** The path decoded by the server, so that {@code /%2eenv} is recognised too. */
    private static String decodedPath(HttpServletRequest request) {
        String pathInfo = request.getPathInfo();
        return pathInfo == null ? request.getServletPath() : request.getServletPath() + pathInfo;
    }

    private static void sendFakeContent(Trap trap, String password, HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        byte[] body = trap.contentWith(password).getBytes(StandardCharsets.UTF_8);
        response.setContentType(trap.contentType());
        response.setContentLength(body.length);
        // A cached copy would hide later visits from us.
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Robots-Tag", "noindex");
        if (!"HEAD".equals(request.getMethod())) {
            response.getOutputStream().write(body);
        }
    }
}
