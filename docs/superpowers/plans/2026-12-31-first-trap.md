# First Trap Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** una dipendenza che, aggiunta a un'app Spring Boot, serve un `/.env` finto e segnala nel log chi lo apre.

**Architecture:** un filtro servlet registrato prima di Spring Security da un'auto-configurazione. La scrittura nel log è separata, perché ripulisce dati scritti da chi attacca.

**Tech Stack:** Java 17, Spring Boot 4.2.1, Maven, JUnit.

**Spec:** `docs/superpowers/specs/2026-12-31-first-trap-design.md`

## Global Constraints

- Artefatto `io.github.fabiozagaria:doorknob-spring-boot-starter`, package `io.github.fabiozagaria.doorknob`.
- Spring Security solo nei test.
- Nessuna lettura di file, ambiente, configurazione dell'app o `X-Forwarded-For`.
- User agent nel log: al massimo 200 caratteri, senza caratteri di controllo né virgolette.

## Review Focus

- `/%2eenv`: è lo stesso percorso, la trappola scatta (Task 2).
- App sotto `/shop`: scatta `/shop/.env` (Task 2).
- User agent assente: una riga valida, con `agente="-"` (Task 1).
- `POST /.env`: passa oltre senza avvisi (Task 2).
- IP falsificato tramite un proxy configurato male: non crea campi o righe falsi (Task 1).

### Task 1: Scrittura sicura nel log

**Files:** `pom.xml`, `TrapHit.java`, `TrapLogger.java`, test `TrapLoggerTest.java`

**Interfaces:** produce `record TrapHit(String ip, String method, String path, String userAgent)` e `void TrapLogger.log(TrapHit hit)`.

- [x] Test: riga esatta della spec; a capo e separatori Unicode sostituiti con `_`; virgolette sostituite con `'`; taglio a 200; user agent assente; IP con spazi.
- [x] `mvn test` fallisce, implementazione, `mvn test` passa, commit.

### Task 2: Filtro e auto-configurazione

**Files:** `TrapFilter.java`, `DoorknobAutoConfiguration.java`, `AutoConfiguration.imports`, metadati di `doorknob.enabled`, test `FirstTrapTest`, `SecuredApplicationTest`, `DoorknobAutoConfigurationTest`

**Interfaces:** consuma `TrapLogger`; produce `TrapFilter(TrapLogger)` che estende `HttpFilter`, registrato con ordine `-200` per il solo dispatch `REQUEST`.

- [x] Test su un server vero, porta casuale: `GET` e `HEAD`, percorso codificato, context path, `POST`, indirizzo normale, app con login obbligatorio, `doorknob.enabled=false`.
- [x] `mvn test` fallisce, implementazione, `mvn test` passa.
- [x] Prova inversa: con ordine `0` il test dell'app protetta deve fallire. Ripristinare `-200`. Commit.

### Task 3: Prova reale e documentazione

**Files:** `README.md`, `LICENSE`, `.gitignore`

- [x] App Spring Boot separata, che usa la libreria installata: provare con `curl`.
- [x] README con uso, spegnimento e limiti. Commit.
