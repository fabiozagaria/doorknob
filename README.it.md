# Doorknob

[English](README.md) | **Italiano**

Una libreria che aggiunge trappole a un'applicazione Spring Boot. Chi cerca un punto debole prova indirizzi che un utente normale non apre quasi mai: Doorknob risponde con contenuti finti e segnala la visita nel log. Serve quando l'applicazione è online, dove programmi automatici provano questi indirizzi su qualsiasi sito trovino.

**Stato:** quarta tappa, non ancora pubblicata su Maven Central. Il nome è provvisorio.

## Che cosa fa oggi

Prepara quattro trappole:

| Indirizzo | Chi lo cerca | Che cosa trova |
|---|---|---|
| `/.env` | Chi cerca password lasciate online | Un file di configurazione finto |
| `/actuator/env` | Chi attacca le applicazioni Spring Boot | Una pagina Actuator finta |
| `/.git/config` | Chi spera di scaricare il codice sorgente | Un file Git finto |
| `/wp-login.php` | I programmi che cercano siti WordPress | Una pagina di accesso finta |

Le prime tre contengono una password inventata. Se poi qualcuno prova a usarla per entrare, Doorknob lo riconosce:

```text
WARN [DOORKNOB] trap ip=203.0.113.7 method=GET path=/.env bait=K3f9aQxZ agent="curl/8.5.0"
WARN [DOORKNOB] bait used ip=198.51.100.20 bait=K3f9aQxZ user="admin"
```

Il codice `bait` collega le due righe: qui chi ha letto il file ha provato a entrare da un altro indirizzo.

Doorknob ricorda anche per 24 ore chi è caduto in una trappola, e scrive una riga in più quando quel visitatore diventa preoccupante:

```text
WARN [DOORKNOB] suspect ip=203.0.113.7 level=persistent trap_visits=2 failed_logins=5
WARN [DOORKNOB] suspect ip=198.51.100.20 level=attacker trap_visits=0 failed_logins=0 read_by=203.0.113.7
```

- `persistent`: dopo una trappola ha sbagliato la password 5 volte.
- `attacker`: ha usato una password finta. `read_by` è l'indirizzo che l'aveva letta.

Funziona anche se l'applicazione richiede il login. Tutte le altre richieste passano senza modifiche.

## Come si usa

Serve Spring Boot 4.2 con Spring MVC, e Java 17 o successivo.

1. Installa la libreria sul tuo computer:

   ```bash
   mvn install
   ```

2. Aggiungi la dipendenza alla tua applicazione:

   ```xml
   <dependency>
       <groupId>io.github.fabiozagaria</groupId>
       <artifactId>doorknob-spring-boot-starter</artifactId>
       <version>0.1.0-SNAPSHOT</version>
   </dependency>
   ```

3. Avvia l'applicazione e prova:

   ```bash
   curl -i http://localhost:8080/.env
   ```

### Impostazioni

| Proprietà | A cosa serve |
|---|---|
| `doorknob.enabled` | `false` spegne tutto |
| `doorknob.traps.env-file`<br>`doorknob.traps.actuator-env`<br>`doorknob.traps.git-config`<br>`doorknob.traps.wp-login` | `false` spegne una singola trappola |
| `doorknob.secret` | Almeno 32 caratteri casuali, usati solo qui. Senza, dopo un riavvio le password finte già distribuite non si riconoscono più |

Per creare un segreto: `openssl rand -hex 32`. Tienilo fuori dal repository, per esempio nella variabile d'ambiente `DOORKNOB_SECRET`.

## Che cosa sapere prima di usarla

- Osserva e segnala, non blocca nessuno. Non sostituisce aggiornamenti, autenticazione e firewall.
- Riconosce chi usa la password solo se il login passa da Spring Security. Non funziona con login esterni (Google, Keycloak) o con un `ProviderManager` creato a mano.
- Le password sbagliate degli utenti veri non finiscono mai nel log.
- Una password sbagliata conta solo per gli indirizzi già caduti in una trappola. Gli altri visitatori non vengono mai ricordati.
- I visitatori si ricordano in memoria, fino a 10.000 indirizzi: un riavvio li dimentica e ogni copia dell'applicazione ha il proprio elenco.
- Una trappola risponde al posto della tua applicazione. Se usi davvero uno di quegli indirizzi, spegnila. `/actuator/env` si spegne da sola quando l'applicazione pubblica la pagina vera.
- Un controllo di sicurezza automatico sul sito segnalerà queste pagine come problemi: sono finte, ma il programma non può saperlo.
- La pagina di accesso finta non legge mai ciò che viene scritto. Non cita marchi e chiede di non essere indicizzata, ma un motore di ricerca o un antivirus potrebbe comunque scambiarla per phishing. Se ti preoccupa, spegni `wp-login`.
- Un proxy che blocca questi indirizzi impedisce alle trappole di scattare.
- Dietro un proxy, l'IP registrato è quello del proxy, finché l'applicazione non è configurata per riconoscerlo (`server.forward-headers-strategy`).
- Fino ad allora tutti i visitatori hanno lo stesso indirizzo: una scansione seguita da qualche password sbagliata può produrre un falso `persistent`.
- Se l'applicazione sta sotto `/shop`, la trappola risponde a `/shop/.env`.
- Gli indirizzi IP e i codici `bait` nei log possono essere dati personali: decidi per quanto tempo conservarli.

## Come è fatta

| Classe | Compito |
|---|---|
| `DoorknobAutoConfiguration` | Attiva le trappole quando la libreria è presente |
| `Trap` | Un indirizzo e il suo contenuto finto. Le quattro trappole sono qui |
| `TrapFilter` | Riconosce quegli indirizzi e risponde prima di Spring Security |
| `TrapHit` | I dati di una visita |
| `Baits` | Crea e riconosce le password finte, senza salvarle |
| `BaitSecret` | Sceglie il segreto da cui nascono |
| `BaitLoginListener` | Ascolta i login falliti e riconosce chi usa una password finta |
| `Suspects` | Ricorda chi è caduto in una trappola e ne decide il livello |
| `Suspicion`, `SuspicionLevel` | Che cosa si sa di un visitatore quando il suo livello sale |
| `TrapLogger` | Scrive gli avvisi, ripulendo ciò che ha scritto chi attacca |

Le scelte sono spiegate nei design della [prima](docs/superpowers/specs/2026-12-31-first-trap-design.md), della [seconda](docs/superpowers/specs/2026-12-31-bait-password-design.md), della [terza](docs/superpowers/specs/2026-12-31-suspicion-levels-design.md) e della [quarta tappa](docs/superpowers/specs/2026-12-31-more-traps-design.md). Per eseguire i test: `mvn test`.

## Contribuire

La [guida per chi contribuisce](CONTRIBUTING.md), in inglese, spiega come preparare il progetto, da dove iniziare e come segnalare una vulnerabilità.

## Licenza

[MIT](LICENSE)
