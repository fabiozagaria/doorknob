# Doorknob

Una libreria che aggiunge trappole a un'applicazione Spring Boot. Chi cerca un punto debole prova indirizzi che un utente normale non apre quasi mai: Doorknob risponde con contenuti finti e segnala la visita nel log.

**Stato:** prima tappa, non ancora pubblicata su Maven Central. Il nome è provvisorio.

## Che cosa fa oggi

Quando qualcuno apre `/.env`, riceve un file con password inventate e nel log compare:

```text
WARN [TRAPPOLA] ip=203.0.113.7 metodo=GET percorso=/.env agente="curl/8.5.0"
```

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

Per spegnerla: `doorknob.enabled=false`.

## Che cosa sapere prima di usarla

- Osserva e segnala, non blocca nessuno. Non sostituisce aggiornamenti, autenticazione e firewall.
- Un proxy che blocca `/.env` impedisce alla trappola di scattare.
- Dietro un proxy, l'IP registrato è quello del proxy, finché l'applicazione non è configurata per riconoscerlo (`server.forward-headers-strategy`).
- Se l'applicazione sta sotto `/shop`, la trappola risponde a `/shop/.env`.
- Gli indirizzi IP nei log possono essere dati personali: decidi per quanto tempo conservarli.

## Come è fatta

| Classe | Compito |
|---|---|
| `DoorknobAutoConfiguration` | Attiva la trappola quando la libreria è presente |
| `TrapFilter` | Riconosce `/.env` e risponde con il file finto, prima di Spring Security |
| `TrapHit` | I dati di una visita |
| `TrapLogger` | Scrive l'avviso, ripulendo ciò che ha scritto chi attacca |

Le scelte sono spiegate nel [design della prima tappa](docs/superpowers/specs/2026-12-31-first-trap-design.md). Per eseguire i test: `mvn test`.

## Licenza

[MIT](LICENSE)
