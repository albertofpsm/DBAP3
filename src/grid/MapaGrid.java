package grid;

import java.util.HashMap;
import java.util.Map;

/** Solo conserva celdas observadas; no presupone las dimensiones del mundo. */
public class MapaGrid {
    public enum EstadoCasilla {
        DESCONOCIDA, LIBRE, BLOQUEADA
    }

    private final Map<Posicion, EstadoCasilla> casillas = new HashMap<>();

    public void registrar(Posicion posicion, boolean bloqueada) {
        EstadoCasilla estado = bloqueada ? EstadoCasilla.BLOQUEADA : EstadoCasilla.LIBRE;
        casillas.put(posicion, estado);
    }

    public EstadoCasilla getEstado(Posicion posicion) {
        return casillas.getOrDefault(posicion, EstadoCasilla.DESCONOCIDA);
    }
}
