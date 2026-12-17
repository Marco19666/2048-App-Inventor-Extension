# 2048 - MIT App Inventor Extension

Estensione non-visibile per il gioco **2048** in MIT App Inventor. La logica di gioco, il disegno della griglia e il riconoscimento degli swipe sono gestiti dall'estensione.

> **Stato:** il sorgente comprende motore 2048, disegno su Canvas e rilevamento swipe. La build Rush verifica la compilazione, ma non sostituisce il test di importazione e di esecuzione su MIT App Inventor/Android.

## Blocchi

| Blocco | Descrizione |
|---|---|
| `SetCanvas(Canvas)` | Collega il Canvas visibile. Abilita il ridisegno al cambio dimensioni e gli swipe. |
| `NewGame()` | Azzera la partita, genera due tessere e aggiorna la grafica. |
| `DrawBoard()` | Disegna la griglia 4×4 adattandola automaticamente al Canvas. |
| `UpdateBoard()` | Ridisegna la griglia e tutte le tessere. |
| `Move(direction)` | Esegue `LEFT`, `RIGHT`, `UP` o `DOWN`. |
| `GetGrid()` | Restituisce 16 numeri in ordine riga per riga. |
| `GetScore()` | Restituisce il punteggio corrente. |
| `IsGameOver()` | Indica se non ci sono più mosse disponibili. |
| `HasWon()` | Indica se è stata creata una tessera di valore 2048 o superiore. |
| Evento `Updated` | Comunica celle, punteggio, game-over e vittoria dopo un aggiornamento. |

## Configurazione minima in App Inventor

1. Inserire un componente **Canvas** nella schermata e dimensionarlo secondo il layout desiderato.
2. Importare e aggiungere l'estensione **Game2048**.
3. In `Screen.Initialize`, chiamare nell'ordine:
   - `Game2048.SetCanvas(Canvas1)`
   - `Game2048.NewGame()`
   - `Game2048.DrawBoard()`
4. Usare l'evento `Game2048.Updated` per visualizzare il punteggio e, se necessario, mostrare i messaggi di vittoria o fine partita.

Non servono pulsanti direzionali: le mosse si effettuano trascinando il dito sul Canvas. È comunque possibile chiamare `Move` da blocchi per controlli alternativi.

## Comportamento previsto

- Griglia 4×4 centrata e adattata alle dimensioni del Canvas.
- Caselle e numeri colorati secondo i valori del 2048.
- Swipe orizzontali e verticali riconosciuti automaticamente.
- Una nuova tessera viene aggiunta dopo ogni mossa che modifica la griglia.
- Le fusioni aumentano il punteggio; una tessera appena ottenuta non si fonde due volte nella stessa mossa.

## Build

La compilazione usa [Rush 2](https://github.com/shreyashsaitwal/rush-cli).

- Ogni push o pull request che modifica il progetto avvia la build GitHub Actions.
- È possibile avviarla da **Actions → Build → Run workflow**.
- Il file `.aix` è pubblicato negli **Artifacts** dell'esecuzione completata.
- Per importarlo: **Extensions → Import extension**.

**Nota di collaudo:** una build riuscita conferma soltanto la compilazione. Prima di considerare l'estensione pronta occorre importarla in App Inventor e verificare su dispositivo o emulatore collegamento Canvas, disegno, swipe, fusioni e punteggio.

## Licenza

MIT. Vedi [LICENSE](LICENSE).
