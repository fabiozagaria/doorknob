# Doorknob, tappa 3: quanto è sospetto un visitatore

Data: 31 dicembre 2026. Stato: da approvare. Nessun codice scritto.

## Che cosa aggiunge

Oggi ogni avviso sta per conto suo. Ma chi apre `/.env` e sparisce è quasi sempre un programma che prova migliaia di siti. Chi lo apre e poi insiste sul login è un'altra storia.

Doorknob ricorda per un po' chi è caduto in una trappola e gli assegna un **livello**. Quando il livello diventa preoccupante, scrive una riga in più:

```text
WARN [DOORKNOB] suspect ip=203.0.113.7 level=persistent trap_visits=2 failed_logins=5
WARN [DOORKNOB] suspect ip=198.51.100.20 level=attacker trap_visits=0 failed_logins=0 read_by=203.0.113.7
```

La seconda riga dice anche chi aveva letto quella password. Oggi bisogna cercarlo a mano nel log, confrontando i codici `bait`.

## I livelli

| Livello | Quando | Riga in più nel log |
|---|---|---|
| `scanner` | Ha aperto una trappola | No, c'è già l'avviso della trappola |
| `persistent` | Dopo una trappola ha sbagliato la password 5 volte | Sì |
| `attacker` | Ha usato una password finta, anche senza aver mai aperto la trappola | Sì |

Il livello può solo salire, e ogni passaggio si scrive **una volta sola**. Gli avvisi delle tappe 1 e 2 restano uguali.

## Livelli invece di un punteggio

Il piano iniziale parlava di un punteggio. Propongo i livelli: con tre segnali, i punti sarebbero numeri scelti a caso. "Punteggio 65" non dice che cosa è successo, `persistent` sì. Se un giorno i segnali saranno molti, si potrà cambiare.

## Come funziona

Un solo componente nuovo, in memoria, riceve tre segnali:

| Segnale | Da dove arriva |
|---|---|
| Visita a una trappola | `TrapFilter` |
| Password finta usata | `BaitLoginListener` |
| Password sbagliata qualsiasi | `BaitLoginListener` |

Per ogni indirizzo IP conserva il livello, i due conteggi, il codice `bait` e il momento dell'ultimo segnale.

### Regole

1. **Gli utenti normali non si registrano.** Una password sbagliata conta solo se quell'indirizzo ha già aperto una trappola o usato una password finta. Altrimenti si ignora subito.
2. **Contano solo nome utente e password.** Spring Security pubblica lo stesso evento anche per un token di accesso scaduto. Se lo contassimo, un'app che riprova con un vecchio token diventerebbe `persistent` in pochi secondi. Non contano nemmeno account bloccati o guasti del server.
3. **Si dimentica dopo 24 ore** senza nuovi segnali.
4. **Al massimo 10.000 indirizzi.** Oltre, esce quello fermo da più tempo. Senza un limite, chi attacca potrebbe riempire la memoria dell'applicazione cambiando indirizzo.
5. **Password e nomi utente non si conservano mai.**

I numeri (5 tentativi, 24 ore, 10.000 indirizzi) sono scelte ragionevoli, non misurate. Per ora restano fissi: diventeranno impostazioni se qualcuno ne avrà bisogno.

## Approcci considerati

**Come valutare**

| Approccio | A favore | Contro |
|---|---|---|
| Punteggio numerico | Flessibile con molti segnali | Pesi arbitrari, difficile da spiegare |
| **Livelli (proposto)** | Si capisce che cosa è successo | Da rivedere se i segnali aumentano molto |

**Dove ricordare**

| Approccio | A favore | Contro |
|---|---|---|
| **In memoria (proposto)** | Nessuna dipendenza | Si perde al riavvio, e ogni copia dell'app ha la propria |
| Redis o database | Condiviso e duraturo | Obbliga chi usa la libreria ad averne uno |

## Che cosa non fa

- Mandare notifiche o bloccare: è la tappa 4, che userà questi livelli.
- Riconoscere la stessa persona da indirizzi diversi, tranne quando usa una password finta.
- Segnalare i tentativi di login di chi non è mai caduto in una trappola.

## Finita quando

- [ ] Una trappola seguita da 5 password sbagliate produce una sola riga `persistent`. Con 4 non la produce.
- [ ] Altre password sbagliate dopo la quinta non producono altre righe.
- [ ] Cinque password sbagliate senza aver aperto trappole non producono nulla, e l'indirizzo non viene ricordato.
- [ ] Una password finta produce una sola riga `attacker`, con `read_by` se chi l'ha letta è ancora in memoria.
- [ ] Dopo `attacker`, altri segnali non fanno scendere il livello.
- [ ] Un token scaduto o un account bloccato non contano.
- [ ] Dopo 24 ore di silenzio si riparte da zero.
- [ ] Con 10.001 indirizzi ne restano 10.000 ed esce quello fermo da più tempo.
- [ ] Molti segnali nello stesso istante producono comunque una sola riga per livello.
- [ ] Senza Spring Security l'applicazione parte e le trappole funzionano.
- [ ] I test delle tappe 1 e 2 passano ancora.
- [ ] Prova a mano su un'app vera.

## Limiti noti

- **Indirizzi condivisi.** Dietro un proxy non configurato, tutti i visitatori hanno lo stesso IP: basta una scansione e 5 utenti distratti per avere un falso `persistent`. Lo stesso, più raramente, in un ufficio con un solo indirizzo. Per un avviso è accettabile, **per un blocco no**: la tappa 4 dovrà tenerne conto.
- Chi cambia indirizzo a ogni tentativo resta sotto la soglia. L'uso di una password finta si riconosce comunque.
- Chi ha molti indirizzi può farsi dimenticare riempiendo la memoria. Gli avvisi già scritti restano nel log.
- Con più copie dell'app i tentativi si dividono tra le copie, e `read_by` può mancare.

## Da decidere con Fabio

1. Livelli al posto del punteggio.
2. I tre numeri: 5 tentativi, 24 ore, 10.000 indirizzi.

## Lasciato a chi sviluppa

Nomi delle classi, struttura dati e come simulare il passare del tempo nei test.
