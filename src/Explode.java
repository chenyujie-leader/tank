import java.awt.*;

class Explode {
    int x, y;
    int step = 0;
    int max = 20;
    boolean alive = true;

    Explode(int x, int y) {
        this.x = x;
        this.y = y;
    }

    void update() {
        step++;
        if (step > max) alive = false;
    }

    void draw(Graphics2D g) {
        if (!alive) return;
        int r = step * 3;
        int alpha = Math.max(0, 255 - step * 12);
        Color c = new Color(255, 160, 0, alpha);
        g.setColor(c);
        g.fillOval(x - r / 2, y - r / 2, r, r);
    }
}

