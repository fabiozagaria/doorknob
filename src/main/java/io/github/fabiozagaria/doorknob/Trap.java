package io.github.fabiozagaria.doorknob;

/**
 * An address nobody should open, and the fake content it answers with. Everything in it is made up.
 *
 * @param content may contain {@code {password}}, replaced with the visitor's bait password. The
 * password has only letters, digits, {@code -} and {@code _}, so it needs no escaping anywhere.
 */
record Trap(String path, String contentType, String content) {

    /** Reuses the password in two places, as people often do. */
    static final Trap ENV_FILE = new Trap("/.env", "text/plain;charset=UTF-8", """
            APP_ENV=production
            APP_DEBUG=false
            DB_HOST=127.0.0.1
            DB_PORT=5432
            DB_DATABASE=app
            DB_USERNAME=app_admin
            DB_PASSWORD={password}
            ADMIN_USERNAME=admin
            ADMIN_PASSWORD={password}
            """);

    /** The real page hides its values, unless someone configured it badly. */
    static final Trap ACTUATOR_ENV = new Trap("/actuator/env", "application/vnd.spring-boot.actuator.v3+json", """
            {"activeProfiles":["prod"],"defaultProfiles":["default"],"propertySources":[\
            {"name":"systemEnvironment","properties":{\
            "SPRING_SECURITY_USER_NAME":{"value":"admin"},\
            "SPRING_SECURITY_USER_PASSWORD":{"value":"{password}"}}}]}""");

    /** {@code .internal} is reserved for private networks, so the address belongs to nobody. */
    static final Trap GIT_CONFIG = new Trap("/.git/config", "text/plain;charset=UTF-8", """
            [core]
            \trepositoryformatversion = 0
            \tbare = false
            [remote "origin"]
            \turl = https://admin:{password}@git.internal/app.git
            \tfetch = +refs/heads/*:refs/remotes/origin/*
            """);

    /**
     * Names no brand, so that nobody takes it for phishing. Scanners look at the field names.
     * What is typed here is never read: only GET and HEAD are answered.
     */
    static final Trap WP_LOGIN = new Trap("/wp-login.php", "text/html;charset=UTF-8", """
            <!DOCTYPE html>
            <html lang="en">
            <head><meta charset="UTF-8"><title>Log In</title></head>
            <body>
            <form name="loginform" id="loginform" method="post">
            <p><label for="user_login">Username</label> <input type="text" name="log" id="user_login"></p>
            <p><label for="user_pass">Password</label> <input type="password" name="pwd" id="user_pass"></p>
            <p><input type="submit" name="wp-submit" id="wp-submit" value="Log In"></p>
            </form>
            </body>
            </html>
            """);

    String contentWith(String password) {
        return content.replace("{password}", password);
    }
}
