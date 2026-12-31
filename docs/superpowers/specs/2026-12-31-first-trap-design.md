# Doorknob, tappa 1: la prima trappola

Data: 31 dicembre 2026. Stato: approvato da Fabio il 31 dicembre 2026.

"Doorknob" (maniglia) è un nome provvisorio.

## Che cos'è

Una libreria open source che aggiunge trappole a un'applicazione Spring Boot. Chi cerca un punto debole prova indirizzi che un utente normale non apre quasi mai, come `/.env`, il file in cui molti progetti tengono le password. La libreria risponde con un file finto e segnala la visita.

## Perché

- È utile a chi ha un'app Spring Boot online e nessun team di sicurezza.
- Fabio vuole costruirla da zero, per specializzarsi in sicurezza e creare qualcosa che serve.
- Altri possono contribuire: ogni trappola nuova è un pezzo piccolo.

I progetti Spring Boot simili trovati finora sono applicazioni a sé, non librerie da aggiungere alla propria. OWASP AppSensor, il precedente più serio in Java, è fermo dal 2022.

## Che cosa fa la tappa 1

1. Lo sviluppatore aggiunge una dipendenza. Non scrive codice né configurazione.
2. Qualcuno apre `/.env`.
3. Riceve un file finto, con risposta `200`.
4. Nel log compare un avviso:

```text
WARN [TRAPPOLA] ip=203.0.113.7 metodo=GET percorso=/.env agente="curl/8.5.0"
```

Tutte le altre richieste passano senza modifiche.

## Che cosa non fa ancora

- Riconoscere chi usa la password finta: tappa 2.
- Dare un punteggio di sospetto: tappa 3.
- Mandare avvisi o bloccare: tappa 4.
- Uscire su Maven Central: tappa 5.
- Funzionare con WebFlux: solo applicazioni Spring MVC.

Non è un sostituto di aggiornamenti, autenticazione e firewall.

## Come funziona

Ogni richiesta attraversa una fila di filtri prima di arrivare ai controller. La trappola è un filtro messo **prima** di Spring Security.

```text
richiesta ──► filtro trappola ──► Spring Security ──► controller
                    │
                    └─ è /.env? risponde qui e scrive nel log
```

L'ordine conta. Se la trappola venisse dopo, un'app che chiede il login risponderebbe `401` o rimanderebbe al login, e la trappola non scatterebbe mai. In Spring Boot 4.2.1 il filtro di Spring Security ha ordine `-100`: un numero più basso passa prima.

### I pezzi

| Pezzo | Compito |
|---|---|
| Filtro | Riconosce `/.env`, risponde e segnala. Lascia passare il resto |
| Dati della visita | Un `record` con IP, metodo, percorso e user agent |
| Scrittura nel log | Trasforma quei dati nella riga di avviso, in modo sicuro |
| Auto-configurazione | Attiva tutto da sola quando la libreria è presente |

### Regole

1. La trappola scatta solo per `GET` e `HEAD` sul percorso esatto `/.env`. Con `HEAD` la risposta non ha corpo.
2. Il file finto non contiene nulla di vero: non legge file, variabili d'ambiente o configurazione dell'app.
3. Le password finte non imitano il formato di chiavi di servizi reali, per non far scattare gli strumenti che cercano segreti nei repository.
4. L'IP è quello che l'applicazione vede (`getRemoteAddr()`). La libreria non legge `X-Forwarded-For`, perché chiunque può falsificarlo.
5. Si spegne con `doorknob.enabled=false`.

### Il rischio di sicurezza da gestire subito

Lo user agent lo scrive chi attacca. Se finisse nel log così com'è, potrebbe contenere caratteri di a capo e creare **righe false**: si chiama log injection. Prima di scrivere si sostituiscono i caratteri di controllo, si neutralizzano le virgolette e si tronca il testo a 200 caratteri.

## Approcci considerati

| Approccio | A favore | Contro |
|---|---|---|
| **Filtro prima di Spring Security (proposto)** | Scatta anche se l'app richiede il login. Funziona anche senza Spring Security | Va gestito l'ordine dei filtri |
| Un controller su `/.env` | È il più semplice da scrivere | Spring Security lo ferma prima, se l'app è protetta |
| Un filtro dentro la catena di Spring Security | Accesso diretto all'utente autenticato | Obbliga ad avere Spring Security e può interferire con la configurazione di chi usa la libreria |

## Tecnica

- Spring Boot 4.2, Java 17 come minimo: una libreria deve funzionare anche per chi non ha l'ultima versione.
- Maven, un solo modulo: `doorknob-spring-boot-starter`. La documentazione di Spring chiede di non iniziare il nome con `spring-boot`.
- Spring Security serve solo nei test.
- Codice in inglese, documentazione in italiano. README anche in inglese prima della pubblicazione.

## Finita quando

- [ ] `GET /.env` restituisce `200` e il file finto, e scrive un solo avviso.
- [ ] `HEAD /.env` restituisce `200` senza corpo e scrive l'avviso.
- [ ] Funziona anche in un'app in cui Spring Security richiede il login ovunque. Il test fallisce se si sposta il filtro dopo Spring Security.
- [ ] Un indirizzo normale risponde come senza la libreria e non scrive avvisi.
- [ ] Uno user agent con un a capo produce comunque una sola riga di log.
- [ ] Con `doorknob.enabled=false` la trappola non esiste.
- [ ] Provata a mano con `curl` su una vera app Spring Boot.
- [ ] Fabio sa spiegare perché il filtro viene prima di Spring Security.

## Come si lavora

L'assistente scrive il codice, partendo ogni volta da un test, e spiega le scelte. Fabio lo rilegge, fa la review e scrive lui quando ha tempo e il PC a portata di mano. Pull request piccole; il merge lo decide Fabio.

## Limiti noti

- Se davanti all'app c'è un proxy che blocca `/.env`, la richiesta non arriva e la trappola non scatta.
- Se l'app sta sotto un percorso come `/shop`, la trappola risponde a `/shop/.env`, non a `/.env`.
- Dietro un proxy, senza la configurazione giusta dell'app, l'IP registrato è quello del proxy.
- Uno scanner di sicurezza usato dall'azienda stessa farà scattare la trappola.
- Un attaccante attento può riconoscere il file finto, perché il codice è pubblico.
- Gli indirizzi IP nei log possono essere dati personali: il README deve dirlo a chi usa la libreria.

## Approvato con il design

1. Il nome Doorknob, provvisorio. Va verificato che sia libero prima della tappa 5.
2. Spring Boot 4.2 come versione minima, senza supporto alla 3.
3. Licenza MIT.

## Lasciato a chi sviluppa

Nomi delle classi, package, testo del file finto, valore esatto dell'ordine del filtro.
