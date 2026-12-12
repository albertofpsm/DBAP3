package grid;

import java.util.Objects;

/** Coordenadas de una celda: x es la columna e y la fila. */
public final class Posicion {
    private int x;
    private int y;

    public Posicion(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
    
    public void setX(int x) {
        this.x = x;
    }
    
    public void setY(int y) {
        this.y = y;
    }

    @Override
    public boolean equals(Object objeto) {
        if (!(objeto instanceof Posicion)) {
            return false;
        }
        Posicion otra = (Posicion) objeto;
        return x == otra.x && y == otra.y;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}
