# Contribuire a Doorknob

Grazie per l'interesse. Vanno bene codice, documentazione, segnalazioni e domande. Puoi scrivere in italiano o in inglese.

## Da dove iniziare

- Le issue [good first issue](https://github.com/fabiozagaria/project-galaxy/labels/good%20first%20issue) sono piccole e non richiedono di conoscere tutto il progetto.
- Se vuoi lavorare su una issue, scrivilo in un commento, così non la facciamo in due.
- Per una nuova trappola o un cambiamento grande, apri prima una issue: ne parliamo prima che tu scriva codice.

## Hai trovato una vulnerabilità?

**Non aprire una issue pubblica.** Usa la [segnalazione privata](https://github.com/fabiozagaria/project-galaxy/security/advisories/new).

## Preparare il progetto

Servono Java 17 o successivo e Maven.

```bash
git clone https://github.com/fabiozagaria/project-galaxy.git
cd project-galaxy
git switch develop
mvn verify
```

Se vuoi proporre una modifica, fai prima un fork e clona quello.

## Proporre una modifica

1. Crea un branch partendo da `develop`, per esempio `feature/git-config-trap` o `fix/log-format`.
2. Scrivi la modifica e i suoi test.
3. Esegui `mvn verify`.
4. Apri la pull request verso **`develop`**. GitHub propone `main`: va cambiato a mano.

Nella pull request spiega che cosa cambia, perché e come l'hai provato. Tieni una sola modifica per pull request.

I messaggi dei commit seguono i [Conventional Commits](https://www.conventionalcommits.org/), in inglese: `feat: add git config trap`.

## Regole del codice

- Codice, commenti e messaggi del log in inglese. Documentazione in italiano.
- Preferisci la soluzione più semplice. Una nuova dipendenza va prima discussa in una issue.
- Ogni comportamento nuovo ha un test che fallisce senza la modifica.

## Regole di sicurezza

Doorknob gira dentro applicazioni di altri. Queste regole valgono sempre:

1. **Mai scrivere o conservare una password provata al login.** Potrebbe essere quella di un utente vero, sbagliata di una lettera.
2. **Tutto ciò che arriva da fuori si ripulisce prima di finire nel log**, altrimenti chi attacca può inventare righe false.
3. **Solo dati inventati nelle trappole.** Niente chiavi, indirizzi o nomi reali, e niente che somigli alla chiave di un servizio esistente.
4. **Le richieste normali passano senza modifiche** e il login dell'applicazione non si tocca.
5. **Un'impostazione sbagliata non deve impedire all'applicazione di partire.**

## Licenza

Il progetto usa la licenza [MIT](LICENSE). Inviando una modifica accetti che sia distribuita con la stessa licenza.
