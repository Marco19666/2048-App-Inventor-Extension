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
            {1,2,2,2,2,0,3,2,2,2,1},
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
        private final int[] ghostR = {1, 1, 9};
        private final int[] ghostC = {1, 9, 1};
        private final int[] ghostDir = {1, 3, 0};
        private final int[] ghostColors = {Color.RED, Color.rgb(255, 120, 190), Color.CYAN};
        private long frightenedUntil = 0L;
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
            ghostR[0] = 1; ghostC[0] = 1; ghostDir[0] = 1;
            ghostR[1] = 1; ghostC[1] = 9; ghostDir[1] = 3;
            ghostR[2] = 9; ghostC[2] = 1; ghostDir[2] = 0;
            frightenedUntil = 0L;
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
            resetGhosts();
        }

        private void resetGhosts() {
            ghostR[0] = 1; ghostC[0] = 1; ghostDir[0] = 1;
            ghostR[1] = 1; ghostC[1] = 9; ghostDir[1] = 3;
            ghostR[2] = 9; ghostC[2] = 1; ghostDir[2] = 0;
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
            resetGhosts();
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
            if (checkGhostCollisions()) {
                if (lives <= 0) return;
            }

            if (pacR == heartR && pacC == heartC) {
                heartR = -1; heartC = -1;
                if (lives < 3) lives++;
                LivesChanged(lives);
                BonusCollected(lives);
            }

            if (map[pacR][pacC] == 3) {
                map[pacR][pacC] = 0;
                frightenedUntil = System.currentTimeMillis() + 8000L;
                score += 50;
                ScoreChanged(score);
            } else if (map[pacR][pacC] == 2) {
                map[pacR][pacC] = 0;
                score += 10;
                pelletsLeft--;
                ScoreChanged(score);
                if (pelletsLeft <= 0) {
                    completeLevel();
                    return;
                }
            }

            for (int i = 0; i < 3; i++) moveGhost(i);
            checkGhostCollisions();
        }

        private boolean isFrightened() {
            return System.currentTimeMillis() < frightenedUntil;
        }

        private boolean checkGhostCollisions() {
            for (int i = 0; i < 3; i++) {
                if (pacR == ghostR[i] && pacC == ghostC[i]) {
                    if (isFrightened()) {
                        score += 200;
                        ScoreChanged(score);
                        ghostR[i] = (i == 1 ? 1 : 9);
                        ghostC[i] = (i == 0 ? 1 : 9);
                    } else {
                        loseLife();
                        return true;
                    }
                }
            }
            return false;
        }

        private void moveGhost(int index) {
            List<Integer> possible = new ArrayList<Integer>();
            for (int d = 0; d < 4; d++) {
                int[] step = delta(d);
                if (canMove(ghostR[index] + step[0], ghostC[index] + step[1])) possible.add(d);
            }
            if (possible.isEmpty()) return;
            List<Integer> preferred = new ArrayList<Integer>();
            int reverse = (ghostDir[index] + 2) % 4;
            for (Integer d : possible) if (d != reverse) preferred.add(d);
            List<Integer> choices = preferred.isEmpty() ? possible : preferred;
            if (!choices.contains(ghostDir[index]) || random.nextInt(4) == 0) {
                ghostDir[index] = choices.get(random.nextInt(choices.size()));
            }
            int[] step = delta(ghostDir[index]);
            if (canMove(ghostR[index] + step[0], ghostC[index] + step[1])) {
                ghostR[index] += step[0];
                ghostC[index] += step[1];
            }
        }

        private void drawHeart(Canvas canvas, float cx, float cy, float size) {
            Paint heart = new Paint(Paint.ANTI_ALIAS_FLAG);
            heart.setColor(Color.rgb(245, 25, 65));
            heart.setShadowLayer(size * 0.22f, 0, size * 0.08f, Color.RED);
            canvas.drawCircle(cx - size * 0.28f, cy - size * 0.16f, size * 0.34f, heart);
            canvas.drawCircle(cx + size * 0.28f, cy - size * 0.16f, size * 0.34f, heart);
            android.graphics.Path tip = new android.graphics.Path();
            tip.moveTo(cx - size * 0.58f, cy - size * 0.02f);
            tip.lineTo(cx + size * 0.58f, cy - size * 0.02f);
            tip.lineTo(cx, cy + size * 0.68f);
            tip.close();
            canvas.drawPath(tip, heart);
            heart.clearShadowLayer();
        }

        private void drawGhost(Canvas canvas, float cx, float cy, float radius, int index) {
            boolean frightened = isFrightened();
            int bodyColor = frightened ? Color.rgb(35, 75, 255) : ghostColors[index];
            if (frightened && frightenedUntil - System.currentTimeMillis() < 2000L
                    && (System.currentTimeMillis() / 180L) % 2 == 0) bodyColor = Color.WHITE;
            Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
            body.setColor(bodyColor);
            body.setShadowLayer(radius * 0.18f, 0, radius * 0.08f, bodyColor);
            RectF dome = new RectF(cx - radius, cy - radius, cx + radius, cy + radius * 0.78f);
            canvas.drawRoundRect(dome, radius, radius, body);
            canvas.drawRect(cx - radius, cy, cx + radius, cy + radius * 0.62f, body);
            float foot = radius * 0.34f;
            for (int k = 0; k < 3; k++) {
                float fx = cx - radius + foot * (0.5f + k);
                canvas.drawCircle(fx, cy + radius * 0.62f, foot * 0.52f, body);
            }
            body.clearShadowLayer();
            if (frightened) {
                Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
                face.setColor(Color.WHITE);
                canvas.drawCircle(cx - radius * 0.32f, cy - radius * 0.02f, radius * 0.09f, face);
                canvas.drawCircle(cx + radius * 0.32f, cy - radius * 0.02f, radius * 0.09f, face);
                face.setColor(Color.WHITE);
                canvas.drawCircle(cx - radius * 0.25f, cy + radius * 0.30f, radius * 0.07f, face);
                canvas.drawCircle(cx, cy + radius * 0.30f, radius * 0.07f, face);
                canvas.drawCircle(cx + radius * 0.25f, cy + radius * 0.30f, radius * 0.07f, face);
            } else {
                Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
                white.setColor(Color.WHITE);
                canvas.drawOval(new RectF(cx - radius * 0.56f, cy - radius * 0.28f, cx - radius * 0.05f, cy + radius * 0.28f), white);
                canvas.drawOval(new RectF(cx + radius * 0.05f, cy - radius * 0.28f, cx + radius * 0.56f, cy + radius * 0.28f), white);
                Paint pupil = new Paint(Paint.ANTI_ALIAS_FLAG);
                pupil.setColor(Color.rgb(20, 45, 170));
                canvas.drawCircle(cx - radius * 0.25f, cy, radius * 0.12f, pupil);
                canvas.drawCircle(cx + radius * 0.25f, cy, radius * 0.12f, pupil);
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

            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    float left = offsetX + c * cell;
                    float top = offsetY + r * cell;
                    if (map[r][c] == 1) {
                        canvas.drawRect(left + 1, top + 1, left + cell - 1, top + cell - 1, paintWall);
                    } else if (map[r][c] == 2) {
                        canvas.drawCircle(left + cell / 2f, top + cell / 2f, cell * 0.12f, paintPellet);
                    } else if (map[r][c] == 3) {
                        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
                        glow.setColor(Color.WHITE);
                        glow.setShadowLayer(cell * 0.24f, 0, 0, Color.rgb(120, 210, 255));
                        canvas.drawCircle(left + cell / 2f, top + cell / 2f, cell * 0.24f, glow);
                        glow.clearShadowLayer();
                    }
                    if (r == heartR && c == heartC) {
                        drawHeart(canvas, left + cell / 2f, top + cell / 2f, cell * 0.34f);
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

            for (int i = 0; i < 3; i++) {
                float ghostCx = offsetX + ghostC[i] * cell + cell / 2f;
                float ghostCy = offsetY + ghostR[i] * cell + cell / 2f;
                drawGhost(canvas, ghostCx, ghostCy, cell * 0.42f, i);
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            handler.removeCallbacks(tick);
            running = false;
            super.onDetachedFromWindow();
        }
    }
}