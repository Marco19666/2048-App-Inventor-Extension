# 2048 - MIT App Inventor Extension

Estensione non-visibile per gestire la logica del gioco **2048** in MIT App Inventor.

> **Stato:** è presente il sorgente Java. Non è ancora pubblicato un file compilato `.aix`. Il sorgente da solo non può essere importato in App Inventor: occorre compilarlo con la toolchain per le estensioni App Inventor.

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

## Sorgente

Il file principale si trova in:

`src/com/marco2048/Game2048.java`

## Utilizzo previsto in App Inventor

1. Compilare il sorgente con una toolchain compatibile con le estensioni MIT App Inventor.
2. Importare il file `.aix` generato in **Extensions**.
3. Aggiungere il componente non-visibile `Game2048) al progetto.
4. Chiamare `NewGame` per iniziare.
5. Collegare i pulsanti direzionali a `Move("LEFT")`, `Move("RIGHT")`, `Move("UP")` e `Move("DOWN")`.
6. Usare l'evento `Updated` per aggiornare la grafica della griglia.

## Nota

Questa estensione contiene la logica di gioco, non l'interfaccia grafica: la griglia e i pulsanti devono essere realizzati nel progetto App Inventor.

## Licenza

MIT. Vedi [LICENSE](LICENSE).
