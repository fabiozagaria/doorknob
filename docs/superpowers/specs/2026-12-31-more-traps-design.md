# Doorknob, tappa 4: tre nuove trappole

Data: 31 dicembre 2026. Stato: da approvare. Nessun codice scritto.

## Che cosa aggiunge

Oggi c'è una sola trappola, `/.env`: chi prova altri indirizzi non viene visto. Ne aggiungiamo tre:

| Indirizzo | Chi lo cerca | Che cosa trova |
|---|---|---|
| `/actuator/env` | Chi attacca le applicazioni Spring Boot | Una configurazione finta, con la password finta |
| `/.git/config` | Chi spera di scaricare il codice sorgente | Un file Git finto, con la password finta |
| `/wp-login.php` | I programmi che cercano siti WordPress | Una pagina di accesso finta, senza password |

Le notifiche su Discord, previste prima in questa tappa, sono state scartate: per ora Doorknob non si collega a servizi esterni.

## Che cosa resta uguale

- Rispondono solo a `GET` e `HEAD`, prima di Spring Security. Tutto il resto passa.
- Ogni visita scrive la stessa riga di oggi, con il percorso giusto, e conta per i livelli della tappa 3.
- Lo stesso visitatore trova **la stessa password** in tutte le trappole. È credibile, e basta un codice `bait` per riconoscerlo.

## I contenuti

**`/actuator/env`**: JSON con la forma e il tipo di contenuto della pagina vera (`application/vnd.spring-boot.actuator.v3+json`), ma pochissime voci:

```json
{"activeProfiles":["prod"],"defaultProfiles":["default"],"propertySources":[
  {"name":"systemEnvironment","properties":{
    "SPRING_SECURITY_USER_NAME":{"value":"admin"},
    "SPRING_SECURITY_USER_PASSWORD":{"value":"<password finta>"}}}]}
```

La pagina vera nasconde i valori con `******`, a meno che qualcuno la configuri male. La trappola imita proprio quell'errore.

**`/.git/config`**:

```text
[core]
	repositoryformatversion = 0
	bare = false
[remote "origin"]
	url = https://admin:<password finta>@git.internal/app.git
	fetch = +refs/heads/*:refs/remotes/origin/*
```

`.internal` è riservato alle reti private: l'indirizzo non porta al server di nessuno.

**`/wp-login.php`**: una pagina minima con due campi e un pulsante. Niente logo né testi di WordPress: ai programmi automatici basta riconoscere i nomi dei campi, e non vogliamo copiare il lavoro di altri.

## Il rischio principale: coprire una pagina vera

Una trappola risponde al posto dell'applicazione. Se quell'indirizzo esiste davvero, lo rende irraggiungibile.

**Per `/actuator/env` decide Doorknob.** Se l'applicazione pubblica davvero quella pagina, la trappola non si attiva. Il segnale è un componente che Spring Boot crea solo in quel caso (`environmentEndpointWebExtension`). Provato con Spring Boot 4.2.1:

| Configurazione | Il componente c'è | La trappola |
|---|---|---|
| Actuator presente, pagina non pubblicata (è il default) | No | Attiva |
| Pagina pubblicata | Sì | Spenta |
| Pubblicata su un'altra porta | Sì | Spenta, per prudenza |
| Pubblicata sotto un altro indirizzo | Sì | Spenta, per prudenza |
| Disponibile solo via JMX, non sul web | No | Attiva |

**Per tutte c'è un interruttore:**

```properties
doorknob.traps.env-file=false
doorknob.traps.actuator-env=false
doorknob.traps.git-config=false
doorknob.traps.wp-login=false
```

Serve, per esempio, se l'applicazione fa da gateway verso un vero sito WordPress. Sono tutte accese di default, come oggi `/.env`.

## Sicurezza

- **La pagina di accesso finta non raccoglie nulla.** Doorknob non legge ciò che viene inviato: il `POST` passa all'applicazione, che di norma lo rifiuta. Una password scritta lì non finisce nel log di Doorknob.
- **La pagina finta non deve sembrare una truffa.** Sta sul dominio di chi usa la libreria: un motore di ricerca o un antivirus potrebbe scambiarla per phishing. Per questo non cita marchi e chiede di non essere indicizzata (`X-Robots-Tag: noindex`), come tutte le trappole. Il rischio si riduce ma non sparisce.
- **Nessun dato vero** nei contenuti: la trappola Actuator non legge mai la configurazione dell'applicazione.

## Approcci considerati

**Come evitare di coprire `/actuator/env`**

| Approccio | A favore | Contro |
|---|---|---|
| Spegnerla se Actuator è presente | Semplice | Molte applicazioni hanno Actuator senza pubblicare quella pagina: sarebbe quasi sempre spenta |
| **Spegnerla se la pagina è pubblicata (proposto)** | Attiva quando serve | Dipende dal nome di un componente di Spring Boot: un test lo controlla |
| Rispondere solo quando l'applicazione dà 404 | Non copre mai nulla | Con Spring Security arriva prima il rifiuto del login, e la trappola non scatterebbe |

**Come organizzare il codice**

| Approccio | A favore | Contro |
|---|---|---|
| Un filtro per trappola | Molto separati | Quattro copie quasi uguali |
| **Un filtro, un elenco di trappole (proposto)** | Aggiungerne una è facile, anche per chi contribuisce | `TrapFilter` va riorganizzato |
| Trappole scritte da chi usa la libreria | Flessibile | Troppo presto: diventerebbe un impegno da mantenere |

## Finita quando

- [ ] Ogni trappola risponde a `GET` e `HEAD` con il contenuto e il tipo giusti, e scrive una riga con il proprio percorso.
- [ ] La password trovata in `/actuator/env` e in `/.git/config`, usata al login, fa scattare `attacker`.
- [ ] Lo stesso visitatore trova la stessa password in tutte e tre le trappole che ne hanno una.
- [ ] Il JSON finto è valido.
- [ ] Con la pagina vera di Actuator pubblicata, risponde quella vera e non c'è nessun avviso. Con Actuator presente ma pagina non pubblicata, risponde la trappola.
- [ ] Ogni interruttore spegne solo la propria trappola.
- [ ] Senza Actuator tra le dipendenze l'applicazione parte.
- [ ] Un `POST` a `/wp-login.php` passa all'applicazione e non produce avvisi.
- [ ] Ogni risposta contiene `X-Robots-Tag: noindex`.
- [ ] Indirizzi vicini, come `/actuator` e `/.git/HEAD`, passano senza modifiche.
- [ ] I test delle tappe precedenti passano ancora.
- [ ] Prova a mano su un'app vera.

## Limiti noti

- Chi manda direttamente `POST` a `/wp-login.php`, senza aprire la pagina, non viene visto. Contarlo è possibile, ma migliaia di tentativi riempirebbero il log: prima servirebbe un limite alle righe.
- Un attaccante esperto può riconoscere le trappole: chi vede insieme una pagina WordPress e una di Spring Boot si insospettisce.
- Un controllo di sicurezza automatico sul sito segnalerà queste pagine come problemi. Il README deve dirlo.

## Da decidere con Fabio

1. Le trappole nuove accese di default.
2. La issue #8 (`/.git/config`) chiusa, perché la facciamo noi.

## Lasciato a chi sviluppa

Nomi delle classi, testo esatto della pagina di accesso e forma dell'elenco delle trappole.
