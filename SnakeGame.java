import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.swing.*;
import javax.swing.Timer;

public class SnakeGame extends JFrame {

    public SnakeGame() {
        super("Snake Game");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setResizable(false);
        GamePanel panel = new GamePanel();
        setContentPane(panel);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        panel.start();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SnakeGame::new);
    }

    static class GamePanel extends JPanel implements ActionListener, KeyListener {
        private static final int TILE_SIZE = 20;
        private static final int COLS = 30;
        private static final int ROWS = 30;
        private static final int WIDTH = COLS * TILE_SIZE;
        private static final int HEIGHT = ROWS * TILE_SIZE;

        private static final int START_DELAY_MS = 120;
        private static final int MIN_DELAY_MS = 40;
        private static final int SPEEDUP_EVERY = 5;
        private static final int SPEEDUP_STEP = 10;

        private final Random rng = new Random();
        private final Deque<Point> snake = new ArrayDeque<>();
        private Point food;

        private Direction dir = Direction.RIGHT;
        private Direction nextDir = Direction.RIGHT;
        private boolean paused = false;
        private boolean gameOver = false;
        private int score = 0;
        private int foodsEaten = 0;

        private Timer timer;

        enum Direction {
            UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);
            final int dx, dy;
            Direction(int dx, int dy) { this.dx = dx; this.dy = dy; }
            boolean isOpposite(Direction other) {
                return (dx + other.dx == 0) && (dy + other.dy == 0);
            }
        }

        GamePanel() {
            setPreferredSize(new Dimension(WIDTH, HEIGHT));
            setBackground(new Color(18, 18, 18));
            setFocusable(true);
            addKeyListener(this);
        }

        void start() {
            requestFocusInWindow();
            initGame();
            if (timer == null) {
                timer = new Timer(START_DELAY_MS, this);
            } else {
                timer.setDelay(START_DELAY_MS);
            }
            timer.start();
        }

        private void initGame() {
            snake.clear();
            int cx = COLS / 2;
            int cy = ROWS / 2;
            snake.addFirst(new Point(cx, cy));
            snake.addLast(new Point(cx - 1, cy));
            snake.addLast(new Point(cx - 2, cy));
            dir = Direction.RIGHT;
            nextDir = Direction.RIGHT;
            score = 0;
            foodsEaten = 0;
            paused = false;
            gameOver = false;
            spawnFood();
            repaint();
        }

        private void spawnFood() {
            while (true) {
                Point p = new Point(rng.nextInt(COLS), rng.nextInt(ROWS));
                if (!snake.contains(p)) {
                    food = p;
                    return;
                }
            }
        }

        private void move() {
            if (paused || gameOver) return;
            if (!nextDir.isOpposite(dir)) dir = nextDir;

            Point head = snake.peekFirst();
            int nx = head.x + dir.dx;
            int ny = head.y + dir.dy;

            if (nx < 0 || nx >= COLS || ny < 0 || ny >= ROWS) {
                gameOver();
                return;
            }

            Point newHead = new Point(nx, ny);
            if (snake.contains(newHead)) {
                gameOver();
                return;
            }

            snake.addFirst(newHead);

            if (newHead.equals(food)) {
                score += 10;
                foodsEaten++;
                if (foodsEaten % SPEEDUP_EVERY == 0) {
                    int newDelay = Math.max(MIN_DELAY_MS, timer.getDelay() - SPEEDUP_STEP);
                    timer.setDelay(newDelay);
                }
                spawnFood();
            } else {
                snake.removeLast();
            }
        }

        private void gameOver() {
            gameOver = true;
            timer.stop();
            repaint();
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            move();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(40, 40, 40));
            for (int x = 0; x <= WIDTH; x += TILE_SIZE) g2.drawLine(x, 0, x, HEIGHT);
            for (int y = 0; y <= HEIGHT; y += TILE_SIZE) g2.drawLine(0, y, WIDTH, y);

            drawFood(g2);
            drawSnake(g2);
            drawHUD(g2);

            if (paused) drawCenteredBanner(g2, "PAUSED - Press P or Space");
            if (gameOver) drawCenteredBanner(g2, "GAME OVER - Press R to Restart");

            g2.dispose();
        }

        private void drawFood(Graphics2D g2) {
            int x = food.x * TILE_SIZE;
            int y = food.y * TILE_SIZE;
            int pad = TILE_SIZE / 6;
            g2.setColor(new Color(220, 60, 60));
            g2.fillOval(x + pad, y + pad, TILE_SIZE - 2 * pad, TILE_SIZE - 2 * pad);
        }

        private void drawSnake(Graphics2D g2) {
            Iterator<Point> it = snake.iterator();
            boolean isHead = true;
            while (it.hasNext()) {
                Point p = it.next();
                int x = p.x * TILE_SIZE;
                int y = p.y * TILE_SIZE;
                g2.setColor(isHead ? new Color(0, 210, 150) : new Color(0, 180, 120));
                isHead = false;
                int pad = 2;
                g2.fillRoundRect(x + pad, y + pad, TILE_SIZE - 2 * pad, TILE_SIZE - 2 * pad, 8, 8);
            }
        }

        private void drawHUD(Graphics2D g2) {
            String text = "Score: " + score + "   Speed: " + (1000 / timer.getDelay()) + " tps";
            g2.setFont(getFont().deriveFont(Font.BOLD, 14f));
            FontMetrics fm = g2.getFontMetrics();
            int pad = 8;
            int w = fm.stringWidth(text) + 16;
            int h = fm.getHeight() + 6;
            g2.setColor(new Color(0, 0, 0, 140));
            g2.fillRoundRect(pad - 4, pad - 4, w, h, 10, 10);
            g2.setColor(Color.WHITE);
            g2.drawString(text, pad + 4, pad + fm.getAscent());
        }

        private void drawCenteredBanner(Graphics2D g2, String msg) {
            g2.setFont(getFont().deriveFont(Font.BOLD, 24f));
            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(msg) + 40;
            int h = fm.getHeight() + 20;
            int x = (WIDTH - w) / 2;
            int y = (HEIGHT - h) / 2;
            g2.setColor(new Color(0, 0, 0, 170));
            g2.fillRoundRect(x, y, w, h, 16, 16);
            g2.setColor(Color.WHITE);
            g2.drawString(msg, (WIDTH - fm.stringWidth(msg)) / 2, y + (h + fm.getAscent()) / 2 - 6);
        }

        @Override
        public void keyPressed(KeyEvent e) {
            switch (e.getKeyCode()) {
                case KeyEvent.VK_UP:
                case KeyEvent.VK_W:
                    if (!dir.isOpposite(Direction.UP)) nextDir = Direction.UP;
                    break;
                case KeyEvent.VK_DOWN:
                case KeyEvent.VK_S:
                    if (!dir.isOpposite(Direction.DOWN)) nextDir = Direction.DOWN;
                    break;
                case KeyEvent.VK_LEFT:
                case KeyEvent.VK_A:
                    if (!dir.isOpposite(Direction.LEFT)) nextDir = Direction.LEFT;
                    break;
                case KeyEvent.VK_RIGHT:
                case KeyEvent.VK_D:
                    if (!dir.isOpposite(Direction.RIGHT)) nextDir = Direction.RIGHT;
                    break;
                case KeyEvent.VK_P:
                case KeyEvent.VK_SPACE:
                    if (!gameOver) {
                        paused = !paused;
                        if (paused) timer.stop(); else timer.start();
                        repaint();
                    }
                    break;
                case KeyEvent.VK_R:
                    initGame();
                    if (!timer.isRunning()) timer.start();
                    break;
            }
        }

        @Override public void keyReleased(KeyEvent e) {}
        @Override public void keyTyped(KeyEvent e) {}
    }
}
