import java.awt.*;

class Wall {
    int x, y, w, h;

    Wall(int x, int y, int w, int h) {
        this.x = x; this.y = y; this.w = w; this.h = h;
    }

    Rectangle getBounds() {
        return new Rectangle(x, y, w, h);
    }

    void draw(Graphics2D g) {
        g.setColor(new Color(120, 120, 120));
        g.fillRect(x, y, w, h);
        g.setColor(Color.DARK_GRAY);
        g.drawRect(x, y, w, h);
    }
}

