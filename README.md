# 2048 - MIT App Inventor Extension

Estensione non-visibile per gestire la logica del gioco **2048** in MIT App Inventor.

> **Stato:** il repository include il sorgente Java e la build automatica con Rush 2. Ogni push che modifica il progetto avvia la compilazione e carica il file `.aix` come artefatto GitHub Actions. Il file compilato sarà disponibile dopo il completamento della prima build.

## Funzioni

| Blocco | Descrizione |
|---|---|
| `NewGame()` | Azzera la partita e genera due tessere iniziali. |
| `Move(direction)` | Esegue `LEFT`, `RIGHT`, `UP` o `DOWN`. |
| `GetGrid()` | Restituisce una lista di 16 numeri, in ordine riga per riga. |
| `GetScore()` | Restituisce il punteggio. |
| `IsGameOver()` | Indica se non ci sono più mosse disponibili. |
| `HasWon()` | Indica se è stata raggiunta una tessera di valore 2048 o superiore. |
| Evento `Updated` | Comunica celle, punteggio, game-over e vittoria dopo ogni aggiornamento. |

## Build

La compilazione usa [Rush 2](https://github.com/shreyashsaitwal/rush-cli), toolchain per estensioni MIT App Inventor.

- La build si avvia automaticamente dopo un push o una pull request.
- Per avviarla manualmente: aprire **Actions → Build → Run workflow**.
- Il file `.aix` è pubblicato nella sezione **Artifacts** della relativa esecuzione.
- Per importarlo: in App Inventor aprire **Extensions → Import extension** e selezionare il file `.aix`.

## Utilizzo previsto in App Inventor

1. Importare il file `.aix` generato in **Extensions**.
2. Aggiungere il componente non-visibile `Game2048` al progetto.
3. Chiamare `NewGame` per iniziare.
4. Collegare i pulsanti direzionali a `Move("LEFT")`, `Move("RIGHT")`, `Move("UP")` e `Move("DOWN")`.
5. Usare l'evento `Updated` per aggiornare la grafica della griglia.

## Nota

Questa estensione contiene la logica di gioco, non l'interfaccia grafica: la griglia e i pulsanti devono essere realizzati nel progetto App Inventor.

## Licenza

MIT. Vedi [LICENSE](LICENSE).
