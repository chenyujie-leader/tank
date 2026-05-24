import java.awt.*;

import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

class Tank {
    int x, y;
    Direction dir;
    Color color;
    int speed = 3;
    int w = 40, h = 40;
    boolean moving = false;
    boolean isEnemy = false;
    int health = 3;
    boolean alive = true;
    int aiCounter = 0; // for simple AI timing

    Tank(int x, int y, Direction dir, Color color) {
        this.x = x;
        this.y = y;
        this.dir = dir;
        this.color = color;
    }

    Rectangle getBounds() {
        return new Rectangle(x, y, w, h);
    }

    void update() {
        if (!alive) return;
        if (moving) move();
        // bounds
        if (x < 0) x = 0;
        if (y < 0) y = 0;
        if (x > 800 - w) x = 800 - w;
        if (y > 600 - h) y = 600 - h;
        if (isEnemy) {
            // simple jitter so enemies don't get stuck
            if (ThreadLocalRandom.current().nextInt(0, 200) == 0) {
                moving = !moving;
            }
        }
    }

    void move() {
        switch (dir) {
            case UP -> y -= speed;
            case RIGHT -> x += speed;
            case DOWN -> y += speed;
            case LEFT -> x -= speed;
        }
    }

    void draw(Graphics2D g) {
        if (!alive) return;
        g.setColor(color);
        g.fillRect(x, y, w, h);
        // barrel
        g.setColor(Color.BLACK);
        int cx = x + w / 2;
        int cy = y + h / 2;
        int len = 20;
        switch (dir) {
            case UP -> g.drawLine(cx, cy, cx, cy - len);
            case RIGHT -> g.drawLine(cx, cy, cx + len, cy);
            case DOWN -> g.drawLine(cx, cy, cx, cy + len);
            case LEFT -> g.drawLine(cx, cy, cx - len, cy);
        }

        // health bar
        g.setColor(Color.RED);
        g.fillRect(x, y - 8, w, 5);
        g.setColor(Color.GREEN);
        int hw = (int) ((w) * (Math.max(0, health) / 3.0));
        g.fillRect(x, y - 8, hw, 5);
    }

    Bullet fire() {
        int bx = x + w / 2 - 4;
        int by = y + h / 2 - 4;
        return new Bullet(bx, by, dir, this);
    }

    void takeDamage(int d) {
        health -= d;
        if (health <= 0) {
            alive = false;
        }
    }
}

