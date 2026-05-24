import java.awt.*;

class Bullet {
    int x, y;
    Direction dir;
    int speed = 8;
    int size = 8;
    boolean alive = true;
    Tank owner; // reference to shooter

    Bullet(int x, int y, Direction dir, Tank owner) {
        this.x = x;
        this.y = y;
        this.dir = dir;
        this.owner = owner;
    }

    void update() {
        switch (dir) {
            case UP -> y -= speed;
            case RIGHT -> x += speed;
            case DOWN -> y += speed;
            case LEFT -> x -= speed;
        }
        if (x < -size || y < -size || x > 800 + size || y > 600 + size) alive = false;
    }

    void draw(Graphics2D g) {
        if (!alive) return;
        g.setColor(Color.YELLOW);
        g.fillOval(x, y, size, size);
    }

    Rectangle getBounds() {
        return new Rectangle(x, y, size, size);
    }
}

