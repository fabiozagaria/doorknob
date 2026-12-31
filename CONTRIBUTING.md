# Contributing to Doorknob

Thanks for your interest. Code, documentation, bug reports and questions are all welcome. You can write in English or Italian.

## Where to start

- Issues labelled [good first issue](https://github.com/fabiozagaria/project-galaxy/labels/good%20first%20issue) are small and do not require knowing the whole project.
- If you want to work on an issue, say so in a comment, so that two people don't do the same work.
- For a new trap or a large change, open an issue first, so we can discuss it before you write code.

## Found a vulnerability?

**Do not open a public issue.** Use [private reporting](https://github.com/fabiozagaria/project-galaxy/security/advisories/new).

## Setting up the project

You need Java 17 or later, and Maven.

```bash
git clone https://github.com/fabiozagaria/project-galaxy.git
cd project-galaxy
git switch develop
mvn verify
```

To propose a change, fork the repository first and clone your fork.

## Proposing a change

1. Create a branch from `develop`, for example `feature/git-config-trap` or `fix/log-format`.
2. Write the change and its tests.
3. Run `mvn verify`.
4. Open the pull request against **`develop`**. GitHub suggests `main`, so you need to change it by hand.

In the pull request, explain what changes, why, and how you tested it. Keep each pull request to a single change.

Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/), in English: `feat: add git config trap`.

## Code rules

- Code, comments, log messages and documentation are in English. If you change `README.md`, you don't have to update the Italian version, `README.it.md`: just mention it in the pull request.
- Prefer the simplest solution. Discuss a new dependency in an issue first.
- Every new behaviour has a test that fails without the change.

## Security rules

Doorknob runs inside other people's applications. These rules always apply:

1. **Never log or store a password tried at login.** It could belong to a real user who mistyped one letter.
2. **Clean everything that comes from outside before it reaches the log**, otherwise an attacker can forge log lines.
3. **Traps contain only made-up data.** No real keys, addresses or names, and nothing that looks like a key for an existing service.
4. **Normal requests go through unchanged**, and the application's login is never modified.
5. **A wrong setting must not stop the application from starting.**

## License

The project uses the [MIT](LICENSE) license. By submitting a change, you agree to release it under the same license.
