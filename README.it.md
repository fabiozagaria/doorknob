# Doorknob

[English](README.md) | **Italiano**

Una libreria che aggiunge trappole a un'applicazione Spring Boot. Chi cerca un punto debole prova indirizzi che un utente normale non apre quasi mai: Doorknob risponde con contenuti finti e segnala la visita nel log.

**Stato:** seconda tappa, non ancora pubblicata su Maven Central. Il nome è provvisorio.

## Che cosa fa oggi

Quando qualcuno apre `/.env`, riceve un file con una password inventata. Se poi qualcuno prova a usarla per entrare, Doorknob lo riconosce:

```text
WARN [DOORKNOB] trap ip=203.0.113.7 method=GET path=/.env bait=K3f9aQxZ agent="curl/8.5.0"
WARN [DOORKNOB] bait used ip=198.51.100.20 bait=K3f9aQxZ user="admin"
```

Il codice `bait` collega le due righe: qui chi ha letto il file ha provato a entrare da un altro indirizzo.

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
| `doorknob.secret` | Almeno 32 caratteri casuali, usati solo qui. Senza, dopo un riavvio le password finte già distribuite non si riconoscono più |

Per creare un segreto: `openssl rand -hex 32`. Tienilo fuori dal repository, per esempio nella variabile d'ambiente `DOORKNOB_SECRET`.

## Che cosa sapere prima di usarla

- Osserva e segnala, non blocca nessuno. Non sostituisce aggiornamenti, autenticazione e firewall.
- Riconosce chi usa la password solo se il login passa da Spring Security. Non funziona con login esterni (Google, Keycloak) o con un `ProviderManager` creato a mano.
- Le password sbagliate degli utenti veri non finiscono mai nel log.
- Un proxy che blocca `/.env` impedisce alla trappola di scattare.
- Dietro un proxy, l'IP registrato è quello del proxy, finché l'applicazione non è configurata per riconoscerlo (`server.forward-headers-strategy`).
- Se l'applicazione sta sotto `/shop`, la trappola risponde a `/shop/.env`.
- Gli indirizzi IP e i codici `bait` nei log possono essere dati personali: decidi per quanto tempo conservarli.

## Come è fatta

| Classe | Compito |
|---|---|
| `DoorknobAutoConfiguration` | Attiva la trappola quando la libreria è presente |
| `TrapFilter` | Riconosce `/.env` e risponde con il file finto, prima di Spring Security |
| `TrapHit` | I dati di una visita |
| `Baits` | Crea e riconosce le password finte, senza salvarle |
| `BaitSecret` | Sceglie il segreto da cui nascono |
| `BaitLoginListener` | Ascolta i login falliti e riconosce chi usa una password finta |
| `TrapLogger` | Scrive gli avvisi, ripulendo ciò che ha scritto chi attacca |

Le scelte sono spiegate nei design della [prima](docs/superpowers/specs/2026-12-31-first-trap-design.md) e della [seconda tappa](docs/superpowers/specs/2026-12-31-bait-password-design.md). Per eseguire i test: `mvn test`.

## Contribuire

La [guida per chi contribuisce](CONTRIBUTING.md), in inglese, spiega come preparare il progetto, da dove iniziare e come segnalare una vulnerabilità.

## Licenza

[MIT](LICENSE)
