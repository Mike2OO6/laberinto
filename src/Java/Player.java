package Java;

import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import java.util.ArrayList;
import java.util.List;

public class Player {

    private int x, y;
    private final Rectangle avatar;
    private int salud = 100;
    private int vida = 3;
    private int pasos = 0;
    private int golpesDisponibles = 0;
    private final List<String> inventory = new ArrayList<>();

    public Player(int x, int y, int cellSize) {
        this.x = x;
        this.y = y;
        avatar = new Rectangle(cellSize, cellSize, Color.DEEPSKYBLUE);
    }

    public Rectangle getAvatar() { return avatar; }
    public int getX() { return x; }
    public int getY() { return y; }
    public void moveTo(int newX, int newY) { this.x = newX; this.y = newY; pasos++; }
    public int getHealth() { return salud; }
    public int getLives() { return vida; }
    public int getSteps() { return pasos; }

    public void takeDamage(int amount) {
        salud -= amount;
        if (salud <= 0) {
            vida--;
            if (vida > 0) salud = 100;
            else salud = 0;
        }
    }

    public void heal(int amount) {
        if (vida <= 0) return;
        salud = Math.min(salud + amount, 100);
    }

    public boolean usePotion(int amount) {
        String etiqueta = "Poción de " + amount;
        int idx = inventory.indexOf(etiqueta);
        if (idx >= 0) {
            inventory.remove(idx);
            heal(amount);
            return true;
        }
        return false;
    }

    public int getGolpes() { return golpesDisponibles; }
    public void usarGolpe() { if (golpesDisponibles > 0) golpesDisponibles--; }
    public void agregarGolpes(int cantidad) { golpesDisponibles += cantidad; }
    public void agregarPosion(String tipo) { inventory.add(tipo); }

    public void agregarItem(String item) { inventory.add(item); }
    public void removerItem(String item) { inventory.remove(item); }

    public List<String> getInventory() { return inventory; }
}