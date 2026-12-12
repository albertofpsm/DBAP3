package agente.grid;

import entorno.grid.EntornoGrid;
import grid.MapaGrid;
import grid.Posicion;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import modelo.ControlRun;

/**
 * Copia inmutable de lo que el agente sabe en un instante. Se crea en el hilo del agente
 * (que es el que escribe en el MapaGrid) para que la ventana nunca lea el mapa original.
 */
public final class InstantaneaGrid {
    private final Map<Posicion, MapaGrid.EstadoCasilla> casillas;
    private final List<Posicion> recorrido;
    private final List<Posicion> plan;
    private final Posicion posicion;
    private final Posicion objetivo;
    private final Double energia;
    private final String estado;
    private final String mensaje;

    private InstantaneaGrid(Map<Posicion, MapaGrid.EstadoCasilla> casillas, List<Posicion> recorrido,
            List<Posicion> plan, Posicion posicion, Posicion objetivo, Double energia,
            String estado, String mensaje) {
        this.casillas = Collections.unmodifiableMap(casillas);
        this.recorrido = Collections.unmodifiableList(recorrido);
        this.plan = Collections.unmodifiableList(plan);
        this.posicion = posicion;
        this.objetivo = objetivo;
        this.energia = energia;
        this.estado = estado;
        this.mensaje = mensaje;
    }

    /**
     * MapaGrid no lista sus celdas, así que se copia el rectángulo que rodea lo recorrido
     * (+1 de margen, porque los bumpers solo revelan las vecinas inmediatas).
     */
    public static InstantaneaGrid crear(EntornoGrid entorno, List<Posicion> recorrido,
            List<Posicion> plan, String mensaje) {
        Map<Posicion, MapaGrid.EstadoCasilla> casillas = new HashMap<>();
        MapaGrid mapa = entorno.getMapa();
        Posicion pos = entorno.getPosicion();

        List<Posicion> visitadas = new ArrayList<>(recorrido);
        if (pos != null && !visitadas.contains(pos)) {
            visitadas.add(pos);
        }

        if (!visitadas.isEmpty()) {
            int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
            int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
            for (Posicion p : visitadas) {
                minX = Math.min(minX, p.getX());
                maxX = Math.max(maxX, p.getX());
                minY = Math.min(minY, p.getY());
                maxY = Math.max(maxY, p.getY());
            }
            for (int x = minX - 1; x <= maxX + 1; x++) {
                for (int y = minY - 1; y <= maxY + 1; y++) {
                    Posicion p = new Posicion(x, y);
                    MapaGrid.EstadoCasilla estado = mapa.getEstado(p);
                    if (estado != MapaGrid.EstadoCasilla.DESCONOCIDA) {
                        casillas.put(p, estado);
                    }
                }
            }
        }

        ControlRun control = entorno.getUltimoControl();
        String estadoRun = control == null ? "?" : control.getEstado();

        return new InstantaneaGrid(casillas, new ArrayList<>(recorrido), new ArrayList<>(plan),
                pos, entorno.getObjetivo(), entorno.getEnergia(), estadoRun, mensaje);
    }

    public Map<Posicion, MapaGrid.EstadoCasilla> getCasillas() { return casillas; }
    public List<Posicion> getRecorrido() { return recorrido; }
    public List<Posicion> getPlan() { return plan; }
    public Posicion getPosicion() { return posicion; }
    public Posicion getObjetivo() { return objetivo; }
    public Double getEnergia() { return energia; }
    public String getEstado() { return estado; }
    public String getMensaje() { return mensaje; }
}