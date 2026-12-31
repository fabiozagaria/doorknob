# Doorknob

**English** | [Italiano](README.it.md)

A library that adds traps to a Spring Boot application. People looking for a way in try addresses that a normal user almost never opens: Doorknob answers with fake content and reports the visit in the log.

**Status:** third milestone, not yet published on Maven Central. The name is provisional.

## What it does today

When someone opens `/.env`, they get a file with a made-up password. If someone then tries to log in with it, Doorknob recognises it:

```text
WARN [DOORKNOB] trap ip=203.0.113.7 method=GET path=/.env bait=K3f9aQxZ agent="curl/8.5.0"
WARN [DOORKNOB] bait used ip=198.51.100.20 bait=K3f9aQxZ user="admin"
```

The `bait` code links the two lines: here, whoever read the file tried to log in from another address.

Doorknob also remembers for 24 hours who fell into a trap, and writes one more line when that visitor becomes worrying:

```text
WARN [DOORKNOB] suspect ip=203.0.113.7 level=persistent trap_visits=2 failed_logins=5
WARN [DOORKNOB] suspect ip=198.51.100.20 level=attacker trap_visits=0 failed_logins=0 read_by=203.0.113.7
```

- `persistent`: after a trap, they got the password wrong 5 times.
- `attacker`: they used a fake password. `read_by` is the address that had read it.

It also works when the application requires a login. All other requests go through unchanged.

## How to use it

You need Spring Boot 4.2 with Spring MVC, and Java 17 or later.

1. Install the library on your computer:

   ```bash
   mvn install
   ```

2. Add the dependency to your application:

   ```xml
   <dependency>
       <groupId>io.github.fabiozagaria</groupId>
       <artifactId>doorknob-spring-boot-starter</artifactId>
       <version>0.1.0-SNAPSHOT</version>
   </dependency>
   ```

3. Start the application and try it:

   ```bash
   curl -i http://localhost:8080/.env
   ```

### Settings

| Property | What it is for |
|---|---|
| `doorknob.enabled` | `false` turns everything off |
| `doorknob.secret` | At least 32 random characters, used only here. Without it, fake passwords already handed out are no longer recognised after a restart |

To create a secret: `openssl rand -hex 32`. Keep it out of your repository, for example in the `DOORKNOB_SECRET` environment variable.

## Before you use it

- It watches and reports, it does not block anyone. It does not replace updates, authentication or a firewall.
- It recognises who uses the password only if the login goes through Spring Security. It does not work with external logins (Google, Keycloak) or with a `ProviderManager` created by hand.
- Passwords mistyped by real users never end up in the log.
- A wrong password counts only for addresses that already fell into a trap. Other visitors are never remembered.
- Visitors are remembered in memory, up to 10,000 addresses: a restart forgets them, and each copy of the application has its own list.
- A proxy that blocks `/.env` keeps the trap from going off.
- Behind a proxy, the logged IP is the proxy's, until the application is configured to recognise the real one (`server.forward-headers-strategy`).
- Until then all visitors share one address, so a scan followed by a few mistyped passwords can produce a false `persistent`.
- If the application lives under `/shop`, the trap answers at `/shop/.env`.
- IP addresses and `bait` codes in the log may be personal data: decide how long to keep them.

## How it is built

| Class | Job |
|---|---|
| `DoorknobAutoConfiguration` | Turns the trap on when the library is present |
| `TrapFilter` | Recognises `/.env` and answers with the fake file, before Spring Security |
| `TrapHit` | The details of a visit |
| `Baits` | Creates and recognises the fake passwords, without storing them |
| `BaitSecret` | Chooses the secret they are derived from |
| `BaitLoginListener` | Listens to failed logins and recognises who uses a fake password |
| `Suspects` | Remembers who fell into a trap and decides their level |
| `Suspicion`, `SuspicionLevel` | What is known about a visitor when their level rises |
| `TrapLogger` | Writes the warnings, cleaning up whatever the attacker wrote |

The design choices are explained, in Italian, in the documents for the [first](docs/superpowers/specs/2026-12-31-first-trap-design.md), [second](docs/superpowers/specs/2026-12-31-bait-password-design.md) and [third milestone](docs/superpowers/specs/2026-12-31-suspicion-levels-design.md). To run the tests: `mvn test`.

## Contributing

The [contributing guide](CONTRIBUTING.md) explains how to set up the project, where to start and how to report a vulnerability.

## License

[MIT](LICENSE)
