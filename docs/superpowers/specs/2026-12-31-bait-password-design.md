# Doorknob, tappa 2: la password finta

Data: 31 dicembre 2026. Stato: approvato da Fabio il 31 dicembre 2026.

## Che cosa aggiunge

Nella tappa 1 sappiamo chi ha **letto** `/.env`. Ora vogliamo sapere chi **usa** la password che ci ha trovato.

Aprire `/.env` può essere solo curiosità automatica. Provare a entrare con quella password è un'altra cosa: non esiste da nessun'altra parte, quindi chi la usa l'ha presa dalla trappola. È un segnale quasi senza falsi allarmi.

```text
WARN [DOORKNOB] trap ip=203.0.113.7 method=GET path=/.env bait=K3f9aQxZ agent="curl/8.5.0"
WARN [DOORKNOB] bait used ip=198.51.100.20 bait=K3f9aQxZ user="admin"
```

Il codice `bait` è lo stesso nelle due righe: chi ha letto il file da un indirizzo ha provato a entrare da un altro. Senza quel codice sembrerebbero due visitatori diversi.

## Il problema della password attuale

Oggi la password è `winter-lantern-42`, uguale per tutti e scritta nel codice pubblico. Chi conosce Doorknob la riconosce subito. Ogni applicazione deve avere la propria.

## Come funziona

### 1. La password si calcola, non si salva

Si parte da un segreto che conosce solo l'applicazione e si usa HMAC-SHA256, una funzione che produce un'impronta impossibile da rifare senza il segreto.

```text
codice   = HMAC(segreto, "id:"  + IP)      primi 6 byte
firma    = HMAC(segreto, "sig:" + codice)  primi 8 byte
password = codice + firma                  19 caratteri in Base64 URL
```

- Chi torna dallo stesso IP trova **sempre la stessa password**. Se cambiasse a ogni visita, basterebbe aprire il file due volte per scoprire la trappola.
- Per riconoscerla si ricalcola la firma. Non serve un database e funziona anche con più copie dell'applicazione.
- Il codice nel log non basta per ricostruire la password.

### 2. Da dove viene il segreto

- Si imposta con `doorknob.secret`, almeno 32 caratteri casuali, usati solo per questo.
- Se manca, se ne genera uno a ogni avvio. Tutto funziona, ma dopo un riavvio le password già distribuite non si riconoscono più. Un messaggio all'avvio lo dice.
- Se è troppo corto si usa quello casuale, con un avviso. Una libreria di osservazione non deve impedire all'applicazione di partire.

### 3. Il file finto

Contiene anche un accesso da amministratore, perché la password di un database locale non invoglia a provare il login:

```text
ADMIN_USERNAME=admin
ADMIN_PASSWORD=<password finta>
DB_PASSWORD=<la stessa>
```

La stessa password in due punti è credibile: succede spesso anche nei file veri.

### 4. Riconoscere chi la usa

Spring Security pubblica un evento a ogni login fallito. Doorknob lo ascolta, guarda se la password è una delle sue e in quel caso avvisa. Non modifica il login e la risposta resta identica: chi attacca non si accorge di nulla.

Provato con Spring Boot 4.2.1:

| Tipo di login | L'evento arriva |
|---|---|
| Pagina di login di Spring | Sì |
| HTTP Basic | Sì |
| Controller che usa l'`AuthenticationManager` di Spring | Sì |
| `ProviderManager` creato a mano, senza configurarne gli eventi | **No** |

## Regola di sicurezza più importante

L'evento contiene **le password sbagliate degli utenti veri**, spesso quasi uguali a quella giusta. Quindi:

1. La password provata non si scrive mai nel log, né si conserva.
2. Se non è una di Doorknob, si dimentica subito e non si segnala nulla.
3. Il confronto della firma richiede sempre lo stesso tempo (`MessageDigest.isEqual`).
4. Il nome utente si scrive solo quando la password è di Doorknob, ripulito come lo user agent.

## Approcci considerati

**Quale password**

| Approccio | A favore | Contro |
|---|---|---|
| Una per applicazione | È il più semplice | Non dice chi ha letto il file |
| Una nuova a ogni visita | Collega ogni singola visita | Due visite di fila svelano la trappola |
| **Una per indirizzo IP (proposto)** | Collega lettura e uso, senza database | Confrontando due IP diversi la trappola si scopre |

**Come accorgersi dell'uso**

| Approccio | A favore | Contro |
|---|---|---|
| **Ascoltare i login falliti (proposto)** | Non tocca il login | Serve Spring Security |
| Leggere il contenuto di ogni richiesta | Funziona con qualunque login | Leggerebbe tutti i dati degli utenti. Invasivo e fragile |
| Aggiungere un controllo al login | Molto preciso | Modifica la sicurezza dell'app che ci ospita |

## Che cosa non fa

- Bloccare, dare un punteggio o mandare notifiche: tappe 3 e 4.
- Riconoscere la password usata fuori dall'applicazione, per esempio direttamente sul database.
- Funzionare con login esterni come Google o Keycloak: lì la password non passa dall'applicazione.

Senza Spring Security la libreria continua a funzionare come nella tappa 1.

## Finita quando

- [x] La password presa da `/.env` e usata nella pagina di login produce l'avviso, con lo stesso `bait` della visita. Lo stesso con HTTP Basic e con un controller che usa l'`AuthenticationManager` di Spring.
- [x] Una password sbagliata qualsiasi non produce avvisi e non compare mai nel log.
- [x] Una password con un carattere modificato non viene riconosciuta.
- [x] Stesso IP, stessa password. IP diversi o segreti diversi, password diverse.
- [x] Con lo stesso `doorknob.secret` una password resta valida dopo un riavvio.
- [x] Segreto assente o troppo corto: l'app parte e lo segnala. Il segreto non compare mai nel log.
- [x] La risposta a un login con la password finta è uguale a quella di un login sbagliato qualsiasi.
- [x] Un nome utente con un a capo produce una sola riga di log.
- [x] Senza Spring Security l'applicazione parte e la prima trappola funziona.
- [x] Prova a mano su un'app vera.

## Limiti noti

- Dietro un proxy non configurato tutti sembrano avere lo stesso IP, quindi ricevono la stessa password. L'uso si riconosce comunque, ma non si sa chi ha letto il file.
- Con IPv6 lo stesso visitatore può cambiare spesso indirizzo, e quindi ricevere password diverse.
- Il codice `bait` è legato a un indirizzo IP: nei log va trattato come un dato personale, come l'IP.
- Se l'app limita i tentativi di login prima di controllare la password, alcuni usi possono sfuggire.
- Chi conosce il codice può riconoscere il file dalla struttura, anche se la password è diversa. Variare la struttura è un miglioramento per dopo.

## Deciso con Fabio

1. **Messaggi del log in inglese**, come negli esempi, perché la libreria è pensata per essere pubblica.
2. Una password per indirizzo IP, come descritto sopra.

## Lasciato a chi sviluppa

Nomi delle classi, testo esatto dei messaggi all'avvio, come condividere la pulizia dei dati con `TrapLogger`.
