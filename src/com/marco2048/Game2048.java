package com.marco2048;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.runtime.AndroidNonvisibleComponent;
import com.google.appinventor.components.runtime.Component;
import com.google.appinventor.components.runtime.EventDispatcher;
import com.google.appinventor.components.runtime.Form;
import com.google.appinventor.components.runtime.util.YailList;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Game logic for 2048. The grid is returned as 16 row-major values.
 */
@DesignerComponent(
    version = 1,
    description = "Logica del gioco 2048: nuova partita, mosse, punteggio e stato.",
    category = ComponentCategory.EXTENSION,
    nonVisible = true,
    iconName = "images/extension.png")
@SimpleObject(external = true)
public class Game2048 extends AndroidNonvisibleComponent implements Component {
  private static final int SIZE = 4;
  private final int[][] grid = new int[SIZE][SIZE];
  private final Random random = new Random();
  private int score = 0;
  private boolean won = false;
  private boolean gameOver = false;

  public Game2048(Form form) {
    super(form);
    NewGame();
  }

  @SimpleFunction(description = "Avvia una nuova partita e genera due tessere.")
  public void NewGame() {
    for (int r = 0; r < SIZE; r++) {
      for (int c = 0; c < SIZE; c++) grid[r][c] = 0;
    }
    score = 0;
    won = false;
    gameOver = false;
    addRandomTile();
    addRandomTile();
    updateState();
  }

  @SimpleFunction(description = "Esegue una mossa: LEFT, RIGHT, UP oppure DOWN.")
  public void Move(String direction) {
    if (gameOver || direction == null) return;
    String dir = direction.trim().toUpperCase();
    if (!dir.equals("LEFT") && !dir.equals("RIGHT")
        && !dir.equals("UP") && !dir.equals("DOWN")) return;

    int[][] before = copyGrid();
    for (int line = 0; line < SIZE; line++) {
      int[] values = new int[SIZE];
      for (int i = 0; i < SIZE; i++) {
        int r = (dir.equals("UP") || dir.equals("DOWN")) ? i : line;
        int c = (dir.equals("UP") || dir.equals("DOWN")) ? line : i;
        if (dir.equals("RIGHT") || dir.equals("DOWN")) {
          r = (dir.equals("DOWN")) ? SIZE - 1 - i : line;
          c = (dir.equals("RIGHT")) ? SIZE - 1 - i : line;
        }
        values[i] = grid[r][c];
      }

      int[] merged = mergeLine(values);
      for (int i = 0; i < SIZE; i++) {
        int r = (dir.equals("UP") || dir.equals("DOWN")) ? i : line;
        int c = (dir.equals("UP") || dir.equals("DOWN")) ? line : i;
        if (dir.equals("RIGHT") || dir.equals("DOWN")) {
          r = (dir.equals("DOWN")) ? SIZE - 1 - i : line;
          c = (dir.equals("RIGHT")) ? SIZE - 1 - i : line;
        }
        grid[r][c] = merged[i];
      }
    }

    if (!sameGrid(before, grid)) addRandomTile();
    updateState();
  }

  @SimpleFunction(description = "Restituisce le 16 celle in ordine riga per riga.")
  public YailList GetGrid() {
    List<Integer> values = new ArrayList<>();
    for (int r = 0; r < SIZE; r++)
      for (int c = 0; c < SIZE; c++) values.add(grid[r][c]);
    return YailList.makeList(values);
  }

  @SimpleFunction(description = "Restituisce il punteggio corrente.")
  public int GetScore() { return score; }

  @SimpleFunction(description = "Indica se non sono più disponibili mosse.")
  public boolean IsGameOver() { return gameOver; }

  @SimpleFunction(description = "Indica se è stata creata la tessera 2048.")
  public boolean HasWon() { return won; }

  @SimpleEvent(description = "Evento generato dopo l'inizializzazione o una mossa.")
  public void Updated(YailList cells, int currentScore, boolean ended, boolean victory) {
    EventDispatcher.dispatchEvent(this, "Updated", cells, currentScore, ended, victory);
  }

  private int[] mergeLine(int[] input) {
    int[] compact = new int[SIZE];
    int count = 0;
    for (int value : input) if (value != 0) compact[count++] = value;
    int[] output = new int[SIZE];
    int out = 0;
    for (int i = 0; i < count; i++) {
      if (i + 1 < count && compact[i] == compact[i + 1]) {
        output[out++] = compact[i] * 2;
        score += output[out - 1];
        i++;
      } else {
        output[out++] = compact[i];
      }
    }
    return output;
  }

  private void addRandomTile() {
    List<Integer> empty = new ArrayList<>();
    for (int r = 0; r < SIZE; r++)
      for (int c = 0; c < SIZE; c++)
        if (grid[r][c] == 0) empty.add(r * SIZE + c);
    if (empty.isEmpty()) return;
    int cell = empty.get(random.nextInt(empty.size()));
    grid[cell / SIZE][cell % SIZE] = random.nextInt(10) == 0 ? 4 : 2;
  }

  private void updateState() {
    for (int[] row : grid)
      for (int value : row) if (value >= 2048) won = true;
    gameOver = true;
    for (int r = 0; r < SIZE; r++) {
      for (int c = 0; c < SIZE; c++) {
        if (grid[r][c] == 0) gameOver = false;
        if (r + 1 < SIZE && grid[r][c] == grid[r + 1][c]) gameOver = false;
        if (c + 1 < SIZE && grid[r][c] == grid[r][c + 1]) gameOver = false;
      }
    }
    Updated(GetGrid(), score, gameOver, won);
  }

  private int[][] copyGrid() {
    int[][] copy = new int[SIZE][SIZE];
    for (int r = 0; r < SIZE; r++)
      System.arraycopy(grid[r], 0, copy[r], 0, SIZE);
    return copy;
  }

  private boolean sameGrid(int[][] a, int[][] b) {
    for (int r = 0; r < SIZE; r++)
      for (int c = 0; c < SIZE; c++)
        if (a[r][c] != b[r][c]) return false;
    return true;
  }
}
