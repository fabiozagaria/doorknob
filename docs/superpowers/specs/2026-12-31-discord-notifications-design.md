# Doorknob, tappa 4a: notifiche su Discord

Data: 31 dicembre 2026. Stato: da approvare. Nessun codice scritto.

## Che cosa aggiunge

Oggi Doorknob scrive solo nel log, e quasi nessuno guarda il log mentre succede qualcosa. Con questa tappa manda un messaggio su Discord quando un visitatore diventa `persistent` o `attacker`:

```text
Doorknob · my-shop

attacker    198.51.100.20  used a fake password read by 203.0.113.7
persistent  203.0.113.7    trap visits: 2, failed logins: 5
```

Le semplici visite a una trappola (`scanner`) non mandano nulla: sarebbero decine al giorno.

## Come si attiva

Discord permette di creare un **webhook**: un indirizzo segreto che pubblica in un canale tutto ciò che riceve. Si crea dalle impostazioni del canale e si passa a Doorknob:

```text
DOORKNOB_DISCORD_WEBHOOKURL=https://discord.com/api/webhooks/...
```

La proprietà corrispondente è `doorknob.discord.webhook-url`. Se manca, non parte nessuna notifica e nessun dato esce dall'applicazione.

## Come funziona

1. `Suspects` segnala che un livello è salito, come oggi. Il log si scrive comunque e per primo.
2. L'avviso passa a un componente nuovo, che lo mette da parte e torna subito.
3. Un solo thread in sottofondo prepara il messaggio e lo invia.

### Regole

1. **Il login non aspetta mai Discord.** Se Discord è lento o spento, gli utenti non se ne accorgono.
2. **Al massimo un messaggio al minuto.** Il primo avviso parte subito. Quelli che arrivano nel minuto dopo si raggruppano in un solo messaggio. Senza questa regola, chi attacca da mille indirizzi riempirebbe il canale di mille messaggi.
3. **Al massimo 10 visitatori per messaggio**, prima gli `attacker`. Degli altri si scrive solo il numero: `and 37 more, see the log`. Così la memoria usata resta limitata.
4. **Se l'invio fallisce** per un problema temporaneo (rete, errore di Discord, troppe richieste) si riprova, al massimo 3 volte, rispettando l'attesa chiesta da Discord. Se il webhook non esiste più si rinuncia subito. In entrambi i casi lo dice una riga nel log.
5. **Un errore nelle notifiche non ferma mai l'applicazione**, né all'avvio né dopo.

## Sicurezza

- **L'indirizzo del webhook è un segreto**: chi lo conosce può scrivere nel canale. Non compare mai nel log, nemmeno quando è sbagliato o quando l'invio fallisce.
- **Solo HTTPS**, senza seguire reindirizzamenti. Un indirizzo non valido spegne le notifiche, con un avviso nel log.
- **Nel messaggio non finiscono** password, nomi utente, codici `bait` o user agent.
- **Il testo si ripulisce.** Con certe configurazioni di proxy anche l'indirizzo IP può essere scritto da chi attacca. Le menzioni come `@everyone` vengono disattivate con `allowed_mentions`, come consiglia la documentazione di Discord.
- **Gli indirizzi IP escono verso Discord**, un servizio esterno. Possono essere dati personali: il README deve dirlo chiaramente. Per questo la funzione è spenta finché non la si configura.

## Approcci considerati

**Quale canale**

| Approccio | A favore | Contro |
|---|---|---|
| **Solo Discord (proposto)** | Una sola impostazione, nessuna dipendenza | Serve un server Discord |
| Solo email | Ce l'hanno tutti | Servono un server di posta, più impostazioni e una dipendenza |
| Entrambi subito | Più scelta | Il doppio del lavoro prima di sapere se serve |

**Come inviare**

| Approccio | A favore | Contro |
|---|---|---|
| Durante la richiesta | Semplicissimo | Discord lento significa login lento |
| Un messaggio per avviso, in sottofondo | Semplice | Il canale si riempie durante un attacco |
| **Raggruppare, in sottofondo (proposto)** | Canale leggibile, memoria limitata | Un avviso può arrivare con un minuto di ritardo |

Per l'invio si usa `HttpClient`, già compreso in Java.

## Che cosa non fa

- Email, Slack o altri canali: si aggiungono quando qualcuno li chiede.
- Bloccare: è la tappa 4b.
- Garantire la consegna. Se l'applicazione si spegne, gli avvisi in attesa si perdono. Restano nel log.

## Finita quando

- [ ] `persistent` e `attacker` mandano un messaggio, una visita semplice no.
- [ ] Senza webhook non parte nessuna richiesta e non nasce nessun thread.
- [ ] Con Discord che non risponde, il login dura quanto prima.
- [ ] Cento avvisi insieme producono due messaggi al massimo, con gli `attacker` per primi e il conteggio degli altri.
- [ ] Dopo un "troppe richieste" si aspetta il tempo indicato, poi si riprova. Dopo 3 tentativi si rinuncia.
- [ ] Con un webhook cancellato si rinuncia subito, senza riprovare.
- [ ] L'indirizzo del webhook non compare mai nel log, in nessuno dei casi di errore.
- [ ] Un indirizzo non valido o senza HTTPS: l'app parte, le notifiche restano spente e il log lo dice.
- [ ] Virgolette, a capo e `@everyone` nel testo non rompono il messaggio e non avvisano nessuno.
- [ ] Allo spegnimento dell'applicazione il thread si ferma.
- [ ] I test delle tappe precedenti passano ancora.
- [ ] Prova con un canale Discord vero, fatta da Fabio.

I test automatici usano un finto server locale: non scrivono mai su Discord.

## Limiti noti

- Con più copie dell'applicazione, ognuna manda i propri messaggi.
- Un falso `persistent`, possibile dietro un proxy configurato male, manda una notifica di troppo.
- Chi attacca può far partire notifiche apposta. Il limite di una al minuto contiene il disturbo.

## Da decidere con Fabio

1. Solo Discord per ora, email più avanti.
2. Un messaggio al minuto, con al massimo 10 visitatori.

## Lasciato a chi sviluppa

Nomi delle classi, testo esatto dei messaggi e tempi massimi di attesa della connessione.
