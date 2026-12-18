# Pac-Man - MIT App Inventor Extension

Estensione Pac-Man nativa per MIT App Inventor. Il componente visuale gestisce la griglia, Pac-Man, il fantasma, il movimento e il punteggio.

## Blocchi

| Blocco | Descrizione |
|---|---|
| `StartGame()` | Avvia o riavvia una partita. |
| `TogglePause()` | Mette in pausa o riprende la partita. |
| `SetDirection(direction)` | Imposta la direzione: 0=Su, 1=Destra, 2=Giu, 3=Sinistra. |
| `SetGameSpeed(milliseconds)` | Imposta la velocità in millisecondi per movimento (80–1000). |
| `GetScore()` | Restituisce il punteggio corrente. |
| `IsRunning()` | Indica se la partita è attiva e non in pausa. |
| Evento `ScoreChanged` | Comunica il nuovo punteggio. |
| Evento `GameOver` | Si attiva quando Pac-Man viene catturato. |
| Evento `Victory` | Si attiva quando tutti i puntini sono raccolti. |

## Utilizzo

1. Importare `PacmanGame.aix` in App Inventor.
2. Aggiungere il componente PacmanGame alla schermata.
3. Dimensionare il componente nel Designer.
4. Chiamare `StartGame()` per avviare la partita.
5. Usare swipe sul componente per cambiare direzione oppure chiamare `SetDirection` dai blocchi.

## Build

La compilazione usa Rush CLI 2 tramite GitHub Actions.

- La build parte quando vengono modificati i file del progetto.
- È possibile avviarla da **Actions → Build → Run workflow**.
- Scaricare l'artifact **Pacman-AIX** dall'esecuzione completata.

Una build riuscita verifica la compilazione. Importare poi l'AIX in App Inventor e provarlo su Companion/dispositivo per verificare layout e controlli touch.

## Licenza

MIT. Vedi `LICENSE`.
