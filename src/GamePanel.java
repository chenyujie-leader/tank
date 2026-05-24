import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

class GamePanel extends JPanel implements Runnable, KeyListener {
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;

    private Tank myTank;
    private final List<Tank> enemies = new ArrayList<>();
    private final List<Bullet> bullets = new ArrayList<>();
    private final List<Explode> explodes = new ArrayList<>();
    private final List<Wall> walls = new ArrayList<>();

    private int score = 0;
    private int lives = 3;
    private int level = 1;
    private int respawnTimer = 0; // ticks until player respawn

    private Thread gameThread;
    private volatile boolean running = false;

    GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.DARK_GRAY);
        setFocusable(true);
        addKeyListener(this);

        myTank = new Tank(WIDTH / 2 - 20, HEIGHT / 2 - 20, Direction.UP, Color.GREEN);
        myTank.isEnemy = false;

        // create some walls
        walls.add(new Wall(200, 150, 120, 20));
        walls.add(new Wall(400, 300, 20, 120));
        walls.add(new Wall(600, 100, 120, 20));

        // spawn enemies for level
        spawnEnemies(level + 2);
    }

    private void spawnEnemies(int n) {
        enemies.clear();
        for (int i = 0; i < n; i++) {
            int ex = 50 + i * 100 % (WIDTH - 100);
            int ey = 50 + (i * 70) % (HEIGHT / 2);
            Tank e = new Tank(ex, ey, Direction.DOWN, Color.RED);
            e.isEnemy = true;
            e.health = 2 + level / 2;
            enemies.add(e);
        }
    }

    void startGame() {
        if (gameThread == null) {
            running = true;
            gameThread = new Thread(this, "GameThread");
            gameThread.start();
        }
    }

    void stopGame() {
        running = false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        // enable better rendering
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // draw walls
        synchronized (walls) {
            for (Wall w : walls) w.draw(g2);
        }

        // draw tanks
        if (myTank != null) myTank.draw(g2);
        synchronized (enemies) {
            for (Tank e : enemies) e.draw(g2);
        }

        synchronized (bullets) {
            for (Bullet b : bullets) b.draw(g2);
        }

        synchronized (explodes) {
            for (Explode e : explodes) {
                e.draw(g2);
            }
        }

        // HUD
        g2.setColor(Color.WHITE);
        g2.drawString("子弹: " + bullets.size(), 10, 20);
        g2.drawString("得分: " + score, 10, 36);
        g2.drawString("生命: " + lives, 10, 52);
        g2.drawString("关卡: " + level, 10, 68);

        if (lives <= 0) {
            g2.setFont(g2.getFont().deriveFont(36f));
            g2.setColor(Color.YELLOW);
            g2.drawString("游戏结束 - 按 R 重玩", WIDTH / 2 - 180, HEIGHT / 2);
        }
    }

    @Override
    public void run() {
        final int FPS = 60;
        final long frameTime = 1000 / FPS;

        while (running) {
            long start = System.currentTimeMillis();

            // update
            if (myTank != null && myTank.alive) {
                myTank.update();
            }

            // update enemies (simple AI)
            for (Tank e : new ArrayList<>(enemies)) {
                if (!e.alive) continue;
                e.aiCounter++;
                if (e.aiCounter % 60 == 0) {
                    int r = (int) (Math.random() * 4);
                    e.dir = Direction.values()[r];
                    e.moving = true;
                }
                if (e.aiCounter % 30 == 0 && Math.random() < 0.2) {
                    Bullet b = e.fire();
                    synchronized (bullets) { bullets.add(b); }
                }
                if (e.moving && Math.random() < 0.02) e.moving = false;
                e.update();
            }

            synchronized (bullets) {
                Iterator<Bullet> it = bullets.iterator();
                while (it.hasNext()) {
                    Bullet b = it.next();
                    b.update();

                    // bullet vs walls
                    boolean removed = false;
                    synchronized (walls) {
                        for (Wall w : walls) {
                            if (w.getBounds().intersects(b.getBounds())) {
                                b.alive = false;
                                removed = true;
                                break;
                            }
                        }
                    }
                    if (removed) { it.remove(); continue; }

                    // bullet vs player
                    if (b.owner != null && b.owner != myTank && myTank != null && myTank.alive) {
                        if (myTank.getBounds().intersects(b.getBounds())) {
                            myTank.takeDamage(1);
                            b.alive = false;
                            explodes.add(new Explode(myTank.x + myTank.w/2, myTank.y + myTank.h/2));
                            if (!myTank.alive) {
                                lives--;
                                respawnTimer = 120;
                            }
                        }
                    }

                    // bullet vs enemies
                    if (b.owner == myTank) {
                        for (Tank e : new ArrayList<>(enemies)) {
                            if (!e.alive) continue;
                            if (e.getBounds().intersects(b.getBounds())) {
                                e.takeDamage(1);
                                b.alive = false;
                                explodes.add(new Explode(e.x + e.w/2, e.y + e.h/2));
                                if (!e.alive) {
                                    score += 100;
                                }
                                break;
                            }
                        }
                    }

                    if (!b.alive) {
                        it.remove();
                    }
                }
            }

            synchronized (explodes) {
                Iterator<Explode> it2 = explodes.iterator();
                while (it2.hasNext()) {
                    Explode e = it2.next();
                    e.update();
                    if (!e.alive) it2.remove();
                }
            }

            // check if all enemies dead -> next level
            boolean anyAlive = false;
            for (Tank e : enemies) if (e.alive) { anyAlive = true; break; }
            if (!anyAlive) {
                level++;
                spawnEnemies(level + 2);
                // reward a life every few levels
                if (level % 3 == 0) lives++;
            }

            // handle player respawn timer
            if ((myTank == null || !myTank.alive) && lives > 0) {
                if (respawnTimer > 0) respawnTimer--;
                else if (myTank == null || !myTank.alive) {
                    myTank = new Tank(WIDTH / 2 - 20, HEIGHT / 2 - 20, Direction.UP, Color.GREEN);
                    myTank.isEnemy = false;
                }
            }

            repaint();

            long used = System.currentTimeMillis() - start;
            long sleep = frameTime - used;
            if (sleep > 0) {
                try {
                    Thread.sleep(sleep);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    // KeyListener
    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (lives <= 0) {
            if (code == KeyEvent.VK_R) {
                // restart
                lives = 3; score = 0; level = 1; spawnEnemies(level + 2);
                myTank = new Tank(WIDTH / 2 - 20, HEIGHT / 2 - 20, Direction.UP, Color.GREEN);
            }
            return;
        }
        if (myTank == null) return;
        switch (code) {
            case KeyEvent.VK_UP, KeyEvent.VK_W -> {
                myTank.dir = Direction.UP;
                myTank.moving = true;
            }
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> {
                myTank.dir = Direction.RIGHT;
                myTank.moving = true;
            }
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> {
                myTank.dir = Direction.DOWN;
                myTank.moving = true;
            }
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> {
                myTank.dir = Direction.LEFT;
                myTank.moving = true;
            }
            case KeyEvent.VK_SPACE -> {
                if (myTank.alive) {
                    Bullet b = myTank.fire();
                    synchronized (bullets) { bullets.add(b); }
                }
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W
                || code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D
                || code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S
                || code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
            if (myTank != null) myTank.moving = false;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    // Called by other objects to add explosion
    void addExplode(Explode e) {
        synchronized (explodes) {
            explodes.add(e);
        }
    }
}

