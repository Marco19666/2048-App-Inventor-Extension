package it.pacman;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

import com.google.appinventor.components.annotations.Extension;
import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.runtime.AndroidViewComponent;
import com.google.appinventor.components.runtime.ComponentContainer;
import com.google.appinventor.components.runtime.EventDispatcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Extension(description = "Pac-Man nativo con controlli touch, punteggio e fantasma.")
@DesignerComponent(
    version = 2,
    description = "Gioco Pac-Man nativo su Canvas Android, con comandi touch e fantasma corretto.",
    category = ComponentCategory.EXTENSION,
    nonVisible = false,
    iconName = ""
)
@SimpleObject(external = true)
public class PacmanGame extends AndroidViewComponent {
    private final PacmanView view;

    public PacmanGame(ComponentContainer container) {
        super(container);
        view = new PacmanView(container.$context());
        container.$add(this);
    }

    @Override
    public View getView() {
        return view;
    }

    @SimpleFunction(description = "Avvia una nuova partita da zero.")
    public void StartGame() {
        view.resetGame();
        view.startLoop();
    }

    @SimpleFunction(description = "Avvia il livello successivo dopo l'evento LevelCompleted.")
    public void StartNextLevel() {
        view.startNextLevel();
    }

    @SimpleFunction(description = "Mette in pausa o riprende la partita.")
    public void TogglePause() {
        view.togglePause();
    }

    @SimpleFunction(description = "Imposta la direzione: 0=Su, 1=Destra, 2=Giu, 3=Sinistra.")
    public void SetDirection(int direction) {
        view.setDirection(direction);
    }

    @SimpleFunction(description = "Imposta la velocita in millisecondi per movimento (da 80 a 1000).")
    public void SetGameSpeed(int milliseconds) {
        view.setGameSpeed(milliseconds);
    }

    @SimpleFunction(description = "Restituisce il punteggio corrente.")
    public int GetScore() {
        return view.getScore();
    }

    @SimpleFunction(description = "Restituisce le vite rimaste.")
    public int GetLives() { return view.getLives(); }

    @SimpleFunction(description = "Restituisce il livello corrente.")
    public int GetLevel() { return view.getLevel(); }

    @SimpleFunction(description = "Restituisce true se la partita e attiva e non in pausa.")
    public boolean IsRunning() {
        return view.isRunning();
    }

    @SimpleEvent(description = "Si attiva quando il punteggio cambia.")
    public void ScoreChanged(int score) {
        EventDispatcher.dispatchEvent(this, "ScoreChanged", score);
    }

    @SimpleEvent(description = "Si attiva quando il giocatore perde.")
    public void GameOver(int finalScore) {
        EventDispatcher.dispatchEvent(this, "GameOver", finalScore);
    }

    @SimpleEvent(description = "Si attiva quando tutti i puntini del livello sono stati raccolti. Usa StartNextLevel per continuare.")
    public void LevelCompleted(int completedLevel) {
        EventDispatcher.dispatchEvent(this, "LevelCompleted", completedLevel);
    }

    @SimpleEvent(description = "Si attiva quando tutti i puntini del livello sono stati raccolti (evento compatibile).")
    public void Victory(int finalScore) {
        EventDispatcher.dispatchEvent(this, "Victory", finalScore);
    }

    @SimpleEvent(description = "Si attiva quando cambiano le vite.")
    public void LivesChanged(int lives) {
        EventDispatcher.dispatchEvent(this, "LivesChanged", lives);
    }

    @SimpleEvent(description = "Si attiva quando inizia un nuovo livello.")
    public void LevelChanged(int level) {
        EventDispatcher.dispatchEvent(this, "LevelChanged", level);
    }

    @SimpleEvent(description = "Si attiva quando viene raccolto il cuore bonus.")
    public void BonusCollected(int lives) {
        EventDispatcher.dispatchEvent(this, "BonusCollected", lives);
    }

    private class PacmanView extends View {
        // 1 = muro, 2 = puntino, 0 = vuoto.
        private final int[][] initialMap = {
            {1,1,1,1,1,1,1,1,1,1,1},
            {1,2,2,2,2,1,2,2,2,2,1},
            {1,2,1,1,2,1,2,1,1,2,1},
            {1,2,2,2,2,2,2,2,2,2,1},
            {1,2,1,2,1,1,1,2,1,2,1},
            {1,2,2,2,2,0,2,2,2,2,1},
            {1,2,1,2,1,1,1,2,1,2,1},
            {1,2,2,2,2,2,2,2,2,2,1},
            {1,2,1,1,2,1,2,1,1,2,1},
            {1,2,2,2,2,1,2,2,2,2,1},
            {1,1,1,1,1,1,1,1,1,1,1}
        };

        private final int rows = initialMap.length;
        private final int cols = initialMap[0].length;
        private final int[][] map = new int[rows][cols];
        private int pacR = 5, pacC = 5;
        private int pacDir = 1, nextDir = 1;
        private int ghostR = 1, ghostC = 1, ghostDir = 1;
        private int score = 0, pelletsLeft = 0, tickMillis = 260;
        private int lives = 3, level = 1;
        private int heartR = -1, heartC = -1;
        private boolean running = false, paused = false, mouthOpen = true, awaitingNextLevel = false;
        private float downX, downY;

        private final Paint paintWall = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paintPellet = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paintPac = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paintGhost = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paintEye = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paintPupil = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF pacOval = new RectF();
        private final Random random = new Random();
        private final Handler handler = new Handler(Looper.getMainLooper());

        private final Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (!running || paused) return;
                updateGame();
                invalidate();
                if (running && !paused) handler.postDelayed(this, tickMillis);
            }
        };

        PacmanView(Context context) {
            super(context);
            setFocusable(true);
            paintWall.setColor(Color.rgb(25, 45, 220));
            paintPellet.setColor(Color.rgb(255, 220, 180));
            paintPac.setColor(Color.YELLOW);
            paintGhost.setColor(Color.RED);
            paintEye.setColor(Color.WHITE);
            paintPupil.setColor(Color.BLUE);
            resetGame();
        }

        void resetGame() {
            handler.removeCallbacks(tick);
            score = 0;
            lives = 3;
            level = 1;
            tickMillis = 260;
            heartR = -1; heartC = -1;
            pelletsLeft = 0;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    map[r][c] = initialMap[r][c];
                    if (map[r][c] == 2) pelletsLeft++;
                }
            }
            pacR = 5; pacC = 5; pacDir = 1; nextDir = 1;
            ghostR = 1; ghostC = 1; ghostDir = 1;
            placeBonusHeart();
            mouthOpen = true; paused = false; running = false; awaitingNextLevel = false;
            LivesChanged(lives);
            LevelChanged(level);
            invalidate();
        }

        void startLoop() {
            handler.removeCallbacks(tick);
            running = true;
            paused = false;
            handler.post(tick);
        }

        void togglePause() {
            if (!running) return;
            paused = !paused;
            handler.removeCallbacks(tick);
            if (!paused) handler.post(tick);
            invalidate();
        }

        void setDirection(int direction) {
            if (direction >= 0 && direction <= 3) nextDir = direction;
        }

        void setGameSpeed(int milliseconds) {
            tickMillis = Math.max(80, Math.min(1000, milliseconds));
            if (running && !paused) {
                handler.removeCallbacks(tick);
                handler.postDelayed(tick, tickMillis);
            }
        }

        int getScore() { return score; }
        int getLives() { return lives; }
        int getLevel() { return level; }
        boolean isRunning() { return running && !paused; }

        private void placeBonusHeart() {
            heartR = 3; heartC = 5;
            if (map[heartR][heartC] == 2) { map[heartR][heartC] = 0; pelletsLeft--; }
            if (map[heartR][heartC] == 1) { heartR = -1; heartC = -1; }
        }

        private void loseLife() {
            lives--;
            LivesChanged(lives);
            if (lives <= 0) { finishGame(false); return; }
            pacR = 5; pacC = 5; pacDir = 1; nextDir = 1;
            ghostR = 1; ghostC = 1; ghostDir = 1;
        }

        private void completeLevel() {
            if (awaitingNextLevel || !running) return;
            running = false;
            paused = false;
            awaitingNextLevel = true;
            handler.removeCallbacks(tick);
            LevelCompleted(level);
            Victory(score);
            invalidate();
        }

        void startNextLevel() {
            if (!awaitingNextLevel) return;
            level++;
            tickMillis = Math.max(90, tickMillis - 18);
            pelletsLeft = 0;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    map[r][c] = initialMap[r][c];
                    if (map[r][c] == 2) pelletsLeft++;
                }
            }
            pacR = 5; pacC = 5; pacDir = 1; nextDir = 1;
            ghostR = 1; ghostC = 1; ghostDir = 1;
            placeBonusHeart();
            awaitingNextLevel = false;
            LevelChanged(level);
            running = true;
            paused = false;
            handler.removeCallbacks(tick);
            handler.post(tick);
            invalidate();
        }

        private int[] delta(int direction) {
            switch (direction) {
                case 0: return new int[]{-1, 0};
                case 1: return new int[]{0, 1};
                case 2: return new int[]{1, 0};
                case 3: return new int[]{0, -1};
                default: return new int[]{0, 0};
            }
        }

        private boolean canMove(int r, int c) {
            return r >= 0 && r < rows && c >= 0 && c < cols && map[r][c] != 1;
        }

        private void finishGame(boolean won) {
            if (!running) return;
            running = false;
            paused = false;
            handler.removeCallbacks(tick);
            if (won) Victory(score); else GameOver(score);
            invalidate();
        }

        private void updateGame() {
            mouthOpen = !mouthOpen;
            int[] requested = delta(nextDir);
            if (canMove(pacR + requested[0], pacC + requested[1])) pacDir = nextDir;

            int[] playerStep = delta(pacDir);
            if (canMove(pacR + playerStep[0], pacC + playerStep[1])) {
                pacR += playerStep[0];
                pacC += playerStep[1];
            }

            // Una collisione non puo essere trasformata in vittoria raccogliendo l'ultimo pellet.
            if (pacR == ghostR && pacC == ghostC) {
                loseLife();
                if (lives <= 0) return;
            }

            if (pacR == heartR && pacC == heartC) {
                heartR = -1; heartC = -1;
                if (lives < 3) lives++;
                LivesChanged(lives);
                BonusCollected(lives);
            }

            if (map[pacR][pacC] == 2) {
                map[pacR][pacC] = 0;
                score += 10;
                pelletsLeft--;
                ScoreChanged(score);
                if (pelletsLeft <= 0) {
                    completeLevel();
                }
            }

            moveGhost();
            if (pacR == ghostR && pacC == ghostC) loseLife();
        }

        private void moveGhost() {
            List<Integer> possible = new ArrayList<Integer>();
            for (int d = 0; d < 4; d++) {
                int[] step = delta(d);
                if (canMove(ghostR + step[0], ghostC + step[1])) possible.add(d);
            }
            if (possible.isEmpty()) return;

            List<Integer> preferred = new ArrayList<Integer>();
            int reverse = (ghostDir + 2) % 4;
            for (Integer d : possible) if (d != reverse) preferred.add(d);
            List<Integer> choices = preferred.isEmpty() ? possible : preferred;

            if (!choices.contains(ghostDir) || random.nextInt(4) == 0) {
                ghostDir = choices.get(random.nextInt(choices.size()));
            }
            int[] step = delta(ghostDir);
            if (canMove(ghostR + step[0], ghostC + step[1])) {
                ghostR += step[0];
                ghostC += step[1];
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getX(); downY = event.getY();
                    return true;
                case MotionEvent.ACTION_UP:
                    float dx = event.getX() - downX;
                    float dy = event.getY() - downY;
                    if (Math.max(Math.abs(dx), Math.abs(dy)) > 24f) {
                        if (Math.abs(dx) > Math.abs(dy)) setDirection(dx > 0 ? 1 : 3);
                        else setDirection(dy > 0 ? 2 : 0);
                    }
                    performClick();
                    return true;
                default:
                    return true;
            }
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawColor(Color.BLACK);
            if (getWidth() <= 0 || getHeight() <= 0) return;

            float cell = Math.min(getWidth() / (float) cols, getHeight() / (float) rows);
            float offsetX = (getWidth() - cell * cols) / 2f;
            float offsetY = (getHeight() - cell * rows) / 2f;

            // HUD: livello, punteggio e vite.
            paintEye.setTextSize(Math.max(14f, cell * 0.48f));
            paintEye.setTextAlign(Paint.Align.LEFT);
            canvas.drawText("Livello " + level + "   Punti " + score + "   Vite " + lives,
                offsetX + cell * 0.15f, Math.max(cell * 0.6f, offsetY - cell * 0.12f), paintEye);

            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    float left = offsetX + c * cell;
                    float top = offsetY + r * cell;
                    if (map[r][c] == 1) {
                        canvas.drawRect(left + 1, top + 1, left + cell - 1, top + cell - 1, paintWall);
                    } else if (map[r][c] == 2) {
                        canvas.drawCircle(left + cell / 2f, top + cell / 2f, cell * 0.14f, paintPellet);
                    }
                    if (r == heartR && c == heartC) {
                        paintPac.setColor(Color.MAGENTA);
                        canvas.drawCircle(left + cell / 2f, top + cell / 2f, cell * 0.27f, paintPac);
                        paintPac.setColor(Color.YELLOW);
                    }
                }
            }

            float pLeft = offsetX + pacC * cell + cell * 0.1f;
            float pTop = offsetY + pacR * cell + cell * 0.1f;
            pacOval.set(pLeft, pTop, pLeft + cell * 0.8f, pTop + cell * 0.8f);
            float startAngle;
            switch (pacDir) {
                case 0: startAngle = 270f; break;
                case 1: startAngle = 0f; break;
                case 2: startAngle = 90f; break;
                case 3: startAngle = 180f; break;
                default: startAngle = 0f; break;
            }
            if (mouthOpen) canvas.drawArc(pacOval, startAngle + 35f, 290f, true, paintPac);
            else canvas.drawOval(pacOval, paintPac);

            float ghostCx = offsetX + ghostC * cell + cell / 2f;
            float ghostCy = offsetY + ghostR * cell + cell / 2f;
            canvas.drawCircle(ghostCx, ghostCy, cell * 0.36f, paintGhost);
            canvas.drawCircle(ghostCx - cell * 0.12f, ghostCy - cell * 0.05f, cell * 0.09f, paintEye);
            canvas.drawCircle(ghostCx + cell * 0.12f, ghostCy - cell * 0.05f, cell * 0.09f, paintEye);
            canvas.drawCircle(ghostCx - cell * 0.12f, ghostCy - cell * 0.04f, cell * 0.04f, paintPupil);
            canvas.drawCircle(ghostCx + cell * 0.12f, ghostCy - cell * 0.04f, cell * 0.04f, paintPupil);
        }

        @Override
        protected void onDetachedFromWindow() {
            handler.removeCallbacks(tick);
            running = false;
            super.onDetachedFromWindow();
        }
    }
}