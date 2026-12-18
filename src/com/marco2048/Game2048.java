package com.marco2048;

import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;

import com.google.appinventor.components.annotations.Extension;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.runtime.AndroidNonvisibleComponent;
import com.google.appinventor.components.runtime.Canvas;
import com.google.appinventor.components.runtime.Component;
import com.google.appinventor.components.runtime.ComponentContainer;
import com.google.appinventor.components.runtime.EventDispatcher;
import com.google.appinventor.components.runtime.util.OnInitializeListener;
import com.google.appinventor.components.runtime.util.YailList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Game 2048 for MIT App Inventor.
 *
 * The extension owns the board rendering and swipe recognition. The Canvas
 * is supplied once with SetCanvas; board sizing is recalculated from the
 * Canvas bounds whenever its layout changes.
 */
@Extension(description = "Gioco 2048 completo: griglia responsive, disegno automatico, swipe, punteggio e stato.")
public class Game2048 extends AndroidNonvisibleComponent implements Component, OnInitializeListener {
  private static final int SIZE = 4;
  private int emptyCellColor = Color.rgb(205, 193, 180);
  private int boardColor = Color.rgb(187, 173, 160);
  private int darkTextColor = Color.rgb(119, 110, 101);
  private int lightTextColor = Color.rgb(249, 246, 242);
  private final int[] tileColors = {
      Color.rgb(238, 228, 218), Color.rgb(237, 224, 200),
      Color.rgb(242, 177, 121), Color.rgb(245, 149, 99),
      Color.rgb(246, 124, 95), Color.rgb(246, 94, 59),
      Color.rgb(237, 207, 114), Color.rgb(237, 204, 97),
      Color.rgb(237, 200, 80), Color.rgb(237, 197, 63),
      Color.rgb(60, 58, 50), Color.rgb(45, 80, 110),
      Color.rgb(35, 115, 125), Color.rgb(70, 55, 120)
  };
  private float cornerRadius = 0.075f;
  private float cellSpacing = 0.018f;
  private float boardPadding = 0.025f;
  private float fontSizeScale = 1.0f;

  // High-score window is rendered over the existing game Canvas. Persistence
  // remains entirely in the App Inventor blocks/TinyDB project.
  private boolean highScoresVisible = false;
  private final List<Integer> highScores = new ArrayList<>();
  private int highlightedHighScore = -1;
  private int highScorePanelColor = Color.rgb(250, 248, 239);
  private int highScoreOverlayColor = Color.argb(160, 0, 0, 0);
  private int highScoreTextColor = Color.rgb(119, 110, 101);
  private int highScoreTitleColor = Color.rgb(60, 58, 50);
  private int highScoreHighlightColor = Color.rgb(255, 209, 102);
  private float highScoreFontSize = 18f;

  private final int[][] grid = new int[SIZE][SIZE];
  private final Random random = new Random();
  private int score = 0;
  private boolean won = false;
  private boolean gameOver = false;

  private Canvas boardCanvas;
  private View.OnLayoutChangeListener layoutListener;
  private Canvas.ExtensionGestureDetector swipeDetector;
  private float downX;
  private float downY;
  private boolean swipeHandled;
  private boolean gestureActive;
  private float boardLeft;
  private float boardTop;
  private float boardSide;
  private float cellSide;
  private float density = 1f;

  public Game2048(ComponentContainer container) {
    super(container.$form());
    form.registerForOnInitialize(this);
  }

  @Override
  public void onInitialize() {
    NewGame();
  }

  // Appearance properties are exposed in the App Inventor Designer.
  @SimpleProperty(description = "Valore corrente di BoardColor.")
  public int BoardColor() { return boardColor; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFBBADA0")
  @SimpleProperty(description = "Colore di fondo della griglia.")
  public void BoardColor(int color) { boardColor = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di EmptyCellColor.")
  public int EmptyCellColor() { return emptyCellColor; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFCDC1B4")
  @SimpleProperty(description = "Colore delle celle vuote.")
  public void EmptyCellColor(int color) { emptyCellColor = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di DarkTextColor.")
  public int DarkTextColor() { return darkTextColor; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFF776E65")
  @SimpleProperty(description = "Colore del testo sulle tessere chiare.")
  public void DarkTextColor(int color) { darkTextColor = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di LightTextColor.")
  public int LightTextColor() { return lightTextColor; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFF9F6F2")
  @SimpleProperty(description = "Colore del testo sulle tessere scure.")
  public void LightTextColor(int color) { lightTextColor = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile2Color.")
  public int Tile2Color() { return tileColors[0]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFEEE4DA")
  @SimpleProperty(description = "Colore della tessera 2.")
  public void Tile2Color(int color) { tileColors[0] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile4Color.")
  public int Tile4Color() { return tileColors[1]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFEDE0C8")
  @SimpleProperty(description = "Colore della tessera 4.")
  public void Tile4Color(int color) { tileColors[1] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile8Color.")
  public int Tile8Color() { return tileColors[2]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFF2B179")
  @SimpleProperty(description = "Colore della tessera 8.")
  public void Tile8Color(int color) { tileColors[2] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile16Color.")
  public int Tile16Color() { return tileColors[3]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFF59563")
  @SimpleProperty(description = "Colore della tessera 16.")
  public void Tile16Color(int color) { tileColors[3] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile32Color.")
  public int Tile32Color() { return tileColors[4]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFF67C5F")
  @SimpleProperty(description = "Colore della tessera 32.")
  public void Tile32Color(int color) { tileColors[4] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile64Color.")
  public int Tile64Color() { return tileColors[5]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFF65E3B")
  @SimpleProperty(description = "Colore della tessera 64.")
  public void Tile64Color(int color) { tileColors[5] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile128Color.")
  public int Tile128Color() { return tileColors[6]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFEDCF72")
  @SimpleProperty(description = "Colore della tessera 128.")
  public void Tile128Color(int color) { tileColors[6] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile256Color.")
  public int Tile256Color() { return tileColors[7]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFEDCC61")
  @SimpleProperty(description = "Colore della tessera 256.")
  public void Tile256Color(int color) { tileColors[7] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile512Color.")
  public int Tile512Color() { return tileColors[8]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFEDC850")
  @SimpleProperty(description = "Colore della tessera 512.")
  public void Tile512Color(int color) { tileColors[8] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile1024Color.")
  public int Tile1024Color() { return tileColors[9]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFEDC53F")
  @SimpleProperty(description = "Colore della tessera 1024.")
  public void Tile1024Color(int color) { tileColors[9] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile2048Color.")
  public int Tile2048Color() { return tileColors[10]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFF3C3A32")
  @SimpleProperty(description = "Colore delle tessere 2048 e superiori.")
  public void Tile2048Color(int color) { tileColors[10] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile4096Color.")
  public int Tile4096Color() { return tileColors[11]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFF2D506E")
  @SimpleProperty(description = "Colore della tessera 4096.")
  public void Tile4096Color(int color) { tileColors[11] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile8192Color.")
  public int Tile8192Color() { return tileColors[12]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFF23737D")
  @SimpleProperty(description = "Colore della tessera 8192.")
  public void Tile8192Color(int color) { tileColors[12] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di Tile16384Color.")
  public int Tile16384Color() { return tileColors[13]; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFF463778")
  @SimpleProperty(description = "Colore della tessera 16384.")
  public void Tile16384Color(int color) { tileColors[13] = color; drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di CornerRadius.")
  public float CornerRadius() { return cornerRadius; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "0.075")
  @SimpleProperty(description = "Raggio degli angoli delle celle, espresso come frazione del lato della cella.")
  public void CornerRadius(float value) { cornerRadius = clamp(value, 0f, 0.45f); drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di CellSpacing.")
  public float CellSpacing() { return cellSpacing; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "0.018")
  @SimpleProperty(description = "Spazio tra le celle, espresso come frazione del lato della griglia.")
  public void CellSpacing(float value) { cellSpacing = clamp(value, 0f, 0.08f); drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di BoardPadding.")
  public float BoardPadding() { return boardPadding; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "0.025")
  @SimpleProperty(description = "Margine esterno della griglia, espresso come frazione del Canvas.")
  public void BoardPadding(float value) { boardPadding = clamp(value, 0f, 0.20f); drawBoardInternal(); }

  @SimpleProperty(description = "Valore corrente di FontSizeScale.")
  public float FontSizeScale() { return fontSizeScale; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "1.0")
  @SimpleProperty(description = "Moltiplicatore della dimensione dei numeri.")
  public void FontSizeScale(float value) { fontSizeScale = clamp(value, 0.5f, 1.8f); drawBoardInternal(); }

  @SimpleFunction(description = "Ridisegna la griglia applicando tutte le proprietà grafiche correnti.")
  public void RefreshStyle() { drawBoardInternal(); }

  private float clamp(float value, float min, float max) {
    return Math.max(min, Math.min(max, value));
  }

  /** Connects the visible App Inventor Canvas. Call this once before DrawBoard. */
  @SimpleFunction(description = "Collega il Canvas del Designer. Abilita disegno responsive e swipe automatici.")
  public void SetCanvas(Canvas target) {
    if (boardCanvas != null && layoutListener != null) {
      boardCanvas.getView().removeOnLayoutChangeListener(layoutListener);
    }
    if (boardCanvas != null && swipeDetector != null) {
      boardCanvas.removeCustomGestureDetector(swipeDetector);
    }

    boardCanvas = target;
    layoutListener = null;
    swipeDetector = null;
    if (boardCanvas == null) return;

    density = form.deviceDensity();
    swipeDetector = new Canvas.ExtensionGestureDetector() {
      @Override
      public boolean onTouchEvent(MotionEvent event) {
        if (event == null) return false;
        float x = event.getX() / density;
        float y = event.getY() / density;

        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
          // A gesture starts with one pointer. Coordinates and cellSide are in dp.
          downX = x;
          downY = y;
          swipeHandled = false;
          gestureActive = true;
          return false;
        }

        // A second finger makes the gesture ambiguous; do not turn it into a move.
        if (action == MotionEvent.ACTION_POINTER_DOWN
            || action == MotionEvent.ACTION_POINTER_UP
            || action == MotionEvent.ACTION_CANCEL) {
          gestureActive = false;
          swipeHandled = true;
          return false;
        }

        if (action == MotionEvent.ACTION_UP) {
          if (!gestureActive || swipeHandled) {
            gestureActive = false;
            return false;
          }

          float dx = x - downX;
          float dy = y - downY;
          // Scale the threshold with the rendered cell size, but keep it usable
          // on both small and large canvases.
          float threshold = Math.max(12f, Math.min(32f, cellSide * 0.18f));
          float absX = Math.abs(dx);
          float absY = Math.abs(dy);
          gestureActive = false;
          swipeHandled = true;

          if (Math.max(absX, absY) < threshold) return false;

          // Resolve diagonal drags by their dominant axis. Move remains the
          // single game-engine entry point for both blocks and touch gestures.
          if (absX >= absY) {
            Move(dx > 0 ? "RIGHT" : "LEFT");
          } else {
            Move(dy > 0 ? "DOWN" : "UP");
          }
          return true;
        }
        return false;
      }
    };
    boardCanvas.registerCustomGestureDetector(swipeDetector);

    layoutListener = new View.OnLayoutChangeListener() {
      @Override
      public void onLayoutChange(View v, int left, int top, int right, int bottom,
          int oldLeft, int oldTop, int oldRight, int oldBottom) {
        if (right != oldRight || bottom != oldBottom || left != oldLeft || top != oldTop) {
          density = form.deviceDensity();
          drawBoardInternal();
        }
      }
    };
    boardCanvas.getView().addOnLayoutChangeListener(layoutListener);
    boardCanvas.getView().post(new Runnable() {
      @Override
      public void run() {
        drawBoardInternal();
      }
    });
  }

  /** Draws the 4x4 board. Responsiveness is automatic; no setting is required. */
  @SimpleFunction(description = "Disegna la griglia 4x4 responsive, centrata e adattata automaticamente al Canvas.")
  public void DrawBoard() {
    drawBoardInternal();
  }

  /** Redraws all tiles and values after a move. */
  @SimpleFunction(description = "Aggiorna automaticamente caselle, numeri e colori sul Canvas.")
  public void UpdateBoard() {
    drawBoardInternal();
  }

  @SimpleFunction(description = "Avvia una nuova partita e genera due tessere.")
  public void NewGame() {
    for (int r = 0; r < SIZE; r++) {
      Arrays.fill(grid[r], 0);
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
          r = dir.equals("DOWN") ? SIZE - 1 - i : line;
          c = dir.equals("RIGHT") ? SIZE - 1 - i : line;
        }
        values[i] = grid[r][c];
      }
      int[] merged = mergeLine(values);
      for (int i = 0; i < SIZE; i++) {
        int r = (dir.equals("UP") || dir.equals("DOWN")) ? i : line;
        int c = (dir.equals("UP") || dir.equals("DOWN")) ? line : i;
        if (dir.equals("RIGHT") || dir.equals("DOWN")) {
          r = dir.equals("DOWN") ? SIZE - 1 - i : line;
          c = dir.equals("RIGHT") ? SIZE - 1 - i : line;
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

  /**
   * Displays the leaderboard supplied by the blocks. The list is expected
   * to be sorted in descending order by the caller.
   */
  @SimpleFunction(description = "Mostra sul Canvas la finestra High Score usando la lista fornita dai blocchi (ordinata dal punteggio più alto). Evidenzia la prima riga uguale al punteggio indicato; usa -1 per non evidenziare.")
  public void ShowHighScores(YailList scores, int highlightedScore) {
    highScores.clear();
    if (scores != null) {
      for (int i = 0; i < scores.size(); i++) {
        Object value = scores.getObject(i);
        try {
          int parsed = value instanceof Number
              ? ((Number) value).intValue() : Integer.parseInt(String.valueOf(value));
          if (parsed >= 0) highScores.add(parsed);
        } catch (NumberFormatException ignored) {
          // Ignore invalid values while keeping valid score entries.
        }
      }
    }
    // Always normalize the leaderboard, regardless of the order supplied by blocks.
    Collections.sort(highScores, Collections.reverseOrder());
    highlightedHighScore = highlightedScore;
    highScoresVisible = true;
    drawBoardInternal();
  }

  /** Hides the leaderboard window and redraws the current game board. */
  @SimpleFunction(description = "Nasconde la finestra High Score e ridisegna la partita.")
  public void HideHighScores() {
    highScoresVisible = false;
    drawBoardInternal();
  }

  @SimpleProperty(description = "Colore del pannello della finestra High Score.")
  public int HighScorePanelColor() { return highScorePanelColor; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFFAF8EF")
  @SimpleProperty(description = "Colore del pannello High Score.")
  public void HighScorePanelColor(int color) { highScorePanelColor = color; drawBoardInternal(); }

  @SimpleProperty(description = "Colore della sovrapposizione dietro la finestra High Score.")
  public int HighScoreOverlayColor() { return highScoreOverlayColor; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HA0000000")
  @SimpleProperty(description = "Colore di sfondo semitrasparente della finestra High Score.")
  public void HighScoreOverlayColor(int color) { highScoreOverlayColor = color; drawBoardInternal(); }

  @SimpleProperty(description = "Colore del testo delle righe High Score.")
  public int HighScoreTextColor() { return highScoreTextColor; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFF776E65")
  @SimpleProperty(description = "Colore del testo della classifica.")
  public void HighScoreTextColor(int color) { highScoreTextColor = color; drawBoardInternal(); }

  @SimpleProperty(description = "Dimensione corrente del carattere delle righe High Score.")
  public float HighScoreFontSize() { return highScoreFontSize; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "18")
  @SimpleProperty(description = "Dimensione base in dp del carattere dei punteggi nella classifica; viene adattata automaticamente se lo spazio è ridotto.")
  public void HighScoreFontSize(float value) {
    highScoreFontSize = Math.max(8f, Math.min(36f, value));
    drawBoardInternal();
  }

  @SimpleProperty(description = "Colore del titolo High Score.")
  public int HighScoreTitleColor() { return highScoreTitleColor; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFF3C3A32")
  @SimpleProperty(description = "Colore del titolo della finestra High Score.")
  public void HighScoreTitleColor(int color) { highScoreTitleColor = color; drawBoardInternal(); }

  @SimpleProperty(description = "Colore di evidenziazione del nuovo record.")
  public int HighScoreHighlightColor() { return highScoreHighlightColor; }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR, defaultValue = "&HFFFFD166")
  @SimpleProperty(description = "Colore della riga del nuovo record.")
  public void HighScoreHighlightColor(int color) { highScoreHighlightColor = color; drawBoardInternal(); }

  private void drawBoardInternal() {
    if (boardCanvas == null) return;
    View view = boardCanvas.getView();
    if (view == null || view.getWidth() <= 0 || view.getHeight() <= 0) return;

    float w = view.getWidth() / density;
    float h = view.getHeight() / density;
    float side = Math.min(w, h);
    float outerPad = Math.max(0f, side * boardPadding);
    boardSide = side - outerPad * 2f;
    if (boardSide <= 0) return;

    boardLeft = (w - boardSide) / 2f;
    boardTop = (h - boardSide) / 2f;
    float gap = boardSide * cellSpacing;
    cellSide = (boardSide - gap * 5f) / 4f;
    if (cellSide <= 0) return;

    boardCanvas.Clear();
    drawRect(boardLeft, boardTop, boardLeft + boardSide, boardTop + boardSide, boardColor);
    for (int r = 0; r < SIZE; r++) {
      for (int c = 0; c < SIZE; c++) {
        float x1 = boardLeft + gap + c * (cellSide + gap);
        float y1 = boardTop + gap + r * (cellSide + gap);
        float x2 = x1 + cellSide;
        float y2 = y1 + cellSide;
        int value = grid[r][c];
        drawRoundedRect(x1, y1, x2, y2, cellSide * cornerRadius, tileColor(value));
        if (value != 0) {
          int digits = String.valueOf(value).length();
          float fontSize = cellSide * (digits >= 5 ? 0.27f : digits == 4 ? 0.32f : digits == 3 ? 0.39f : 0.46f) * fontSizeScale;
          boardCanvas.FontSize(fontSize);
          boardCanvas.TextAlignment(Component.ALIGNMENT_CENTER);
          boardCanvas.PaintColor(value <= 4 ? darkTextColor : lightTextColor);
          float baseline = y1 + cellSide * 0.5f + fontSize * 0.34f;
          boardCanvas.DrawText(String.valueOf(value), Math.round(x1 + cellSide / 2f), Math.round(baseline));
        }
      }
    }
    if (highScoresVisible) drawHighScoresOverlay(w, h);
  }

  /** Draws the leaderboard window above the board, adapting to Canvas dimensions. */
  private void drawHighScoresOverlay(float canvasWidth, float canvasHeight) {
    drawRect(0f, 0f, canvasWidth, canvasHeight, highScoreOverlayColor);

    float panelWidth = Math.min(canvasWidth * 0.90f, 420f);
    float panelMaxHeight = canvasHeight * 0.94f;
    float horizontalPadding = Math.max(10f, panelWidth * 0.07f);
    float titleSize = Math.max(14f, Math.min(28f, canvasHeight * 0.05f));
    // Give the configured font size room to affect the visible row height.
    float preferredRowHeight = Math.max(22f,
        Math.min(Math.max(40f, highScoreFontSize * 1.35f), canvasHeight * 0.08f));
    float headerHeight = Math.max(42f, titleSize * 1.9f);
    float footerPadding = 8f;

    // Fit the complete supplied list into the available panel height.
    // The previous fixed minimum row height could silently omit valid scores
    // on short Canvas layouts (for example, the third score in a 3-item list).
    int rowsToShow = highScores.size();
    float availableRowsHeight = Math.max(0f,
        panelMaxHeight - headerHeight - footerPadding);
    float rowHeight = rowsToShow == 0 ? preferredRowHeight
        : Math.min(preferredRowHeight, availableRowsHeight / rowsToShow);
    float panelHeight = Math.min(panelMaxHeight,
        headerHeight + rowsToShow * rowHeight + footerPadding);
    panelHeight = Math.max(Math.min(panelMaxHeight, headerHeight + footerPadding), panelHeight);

    float left = (canvasWidth - panelWidth) / 2f;
    float top = (canvasHeight - panelHeight) / 2f;
    drawRoundedRect(left, top, left + panelWidth, top + panelHeight,
        Math.min(18f, panelWidth * 0.05f), highScorePanelColor);

    boardCanvas.TextAlignment(Component.ALIGNMENT_CENTER);
    boardCanvas.FontSize(titleSize);
    boardCanvas.PaintColor(highScoreTitleColor);
    boardCanvas.DrawText("HIGH SCORES", Math.round(canvasWidth / 2f),
        Math.round(top + titleSize + 10f));

    // Respect the Designer font size whenever the available row height permits it.
    // On compact canvases or very long lists, scale down only as much as needed.
    float textSize = Math.max(8f, Math.min(highScoreFontSize, rowHeight * 0.78f));
    float textLeft = left + horizontalPadding;
    float textRight = left + panelWidth - horizontalPadding;
    boolean highlightPending = highlightedHighScore >= 0;
    for (int i = 0; i < rowsToShow; i++) {
      float rowTop = top + headerHeight + i * rowHeight;
      int value = highScores.get(i);
      if (highlightPending && value == highlightedHighScore) {
        drawRoundedRect(textLeft - 5f, rowTop + 1f, textRight + 5f,
            rowTop + rowHeight - 2f, 7f, highScoreHighlightColor);
        highlightPending = false; // Highlight only the first matching entry.
      }
      boardCanvas.FontSize(textSize);
      boardCanvas.PaintColor(highScoreTextColor);
      boardCanvas.TextAlignment(Component.ALIGNMENT_NORMAL);
      boardCanvas.DrawText((i + 1) + ".", Math.round(textLeft),
          Math.round(rowTop + rowHeight * 0.68f));
      boardCanvas.TextAlignment(Component.ALIGNMENT_OPPOSITE);
      boardCanvas.DrawText(String.valueOf(value), Math.round(textRight),
          Math.round(rowTop + rowHeight * 0.68f));
    }
    boardCanvas.TextAlignment(Component.ALIGNMENT_CENTER);
  }

  /** Draws a rounded rectangle using Canvas primitives supported by App Inventor. */
  private void drawRoundedRect(float left, float top, float right, float bottom, float radius, int color) {
    float r = Math.max(0f, Math.min(radius, Math.min((right - left) / 2f, (bottom - top) / 2f)));
    if (r <= 0f) {
      drawRect(left, top, right, bottom, color);
      return;
    }
    // Two rectangles form the central cross; four circles create the rounded corners.
    drawRect(left + r, top, right - r, bottom, color);
    drawRect(left, top + r, right, bottom - r, color);
    boardCanvas.PaintColor(color);
    boardCanvas.DrawCircle(Math.round(left + r), Math.round(top + r), r, true);
    boardCanvas.DrawCircle(Math.round(right - r), Math.round(top + r), r, true);
    boardCanvas.DrawCircle(Math.round(left + r), Math.round(bottom - r), r, true);
    boardCanvas.DrawCircle(Math.round(right - r), Math.round(bottom - r), r, true);
  }

  private void drawRect(float left, float top, float right, float bottom, int color) {
    boardCanvas.PaintColor(color);
    YailList points = YailList.makeList(Arrays.asList(
        YailList.makeList(new Object[]{left, top}),
        YailList.makeList(new Object[]{right, top}),
        YailList.makeList(new Object[]{right, bottom}),
        YailList.makeList(new Object[]{left, bottom})
    ));
    boardCanvas.DrawShape(points, true);
  }

  private int tileColor(int value) {
    if (value == 0) return emptyCellColor;
    int index = 0;
    int n = value;
    while (n > 2 && index < tileColors.length - 1) {
      n >>= 1;
      index++;
    }
    return tileColors[Math.min(index, tileColors.length - 1)];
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
    drawBoardInternal();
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
