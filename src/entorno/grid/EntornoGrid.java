package entorno.grid;

import api.ClienteDbaLab;
import entorno.Entorno;
import entorno.Sensor;
import grid.MapaGrid;
import grid.Posicion;
import java.io.IOException;
import modelo.Percepcion;
import modelo.ResultadoAccion;
import modelo.Reto;

/** Estado percibido y mapa descubierto. Los datos sin leer son null. */
public class EntornoGrid extends Entorno {
    private final MapaGrid mapa = new MapaGrid();
    private Posicion posicion;
    private Posicion objetivo;
    private Boolean norteBloqueado;
    private Boolean esteBloqueado;
    private Boolean surBloqueado;
    private Boolean oesteBloqueado;
    private String modoEnergia;
    private Double energia;

    public EntornoGrid(ClienteDbaLab cliente, Reto reto) {
        super(cliente, reto, null, SensorGrid.values(), AccionGrid.values());
    }

    @Override
    public void percibir() throws IOException, InterruptedException {
        leerSensor(SensorGrid.POSICION);
        leerSensor(SensorGrid.OBSTACULOS);
        if (tieneSensor(SensorGrid.ENERGIA)) {
            leerSensor(SensorGrid.ENERGIA);
        }
    }

    public ResultadoAccion mover(AccionGrid direccion) throws IOException, InterruptedException {
        return ejecutar(direccion);
    }

    @Override
    protected void actualizarEstado(Sensor sensor, Percepcion percepcion) {
        if (!(sensor instanceof SensorGrid)) {
            throw new IllegalArgumentException("Sensor ajeno a Grid: " + sensor.getCodigo());
        }
        SensorGrid sensorGrid = (SensorGrid) sensor;
        switch (sensorGrid) {
            case POSICION:
                actualizarPosicion(percepcion);
                break;
            case OBJETIVO:
                objetivo = leerPosicion(percepcion);
                break;
            case OBSTACULOS:
                actualizarObstaculos(percepcion);
                break;
            case ENERGIA:
                String modo = percepcion.getTexto("mode");
                double restante = percepcion.getNumero("remaining");
                modoEnergia = modo;
                energia = restante;
                break;
            default:
                throw new IllegalArgumentException("Sensor ajeno a Grid: " + percepcion.getSensorId());
        }
    }

    private void actualizarPosicion(Percepcion percepcion) {
        Posicion nueva = leerPosicion(percepcion);
        if (!nueva.equals(posicion)) {
            // Los obstáculos de la posición anterior no describen la nueva.
            norteBloqueado = null;
            esteBloqueado = null;
            surBloqueado = null;
            oesteBloqueado = null;
        }
        posicion = nueva;
        mapa.registrar(posicion, false);
    }

    private void actualizarObstaculos(Percepcion percepcion) {
        if (posicion == null) {
            throw new IllegalStateException("Lee grid.position antes de grid.bumpers.");
        }

        boolean norte = percepcion.getBooleano("north");
        boolean este = percepcion.getBooleano("east");
        boolean sur = percepcion.getBooleano("south");
        boolean oeste = percepcion.getBooleano("west");
        norteBloqueado = norte;
        esteBloqueado = este;
        surBloqueado = sur;
        oesteBloqueado = oeste;

        int x = posicion.getX();
        int y = posicion.getY();
        mapa.registrar(new Posicion(x, y - 1), norte);
        mapa.registrar(new Posicion(x + 1, y), este);
        mapa.registrar(new Posicion(x, y + 1), sur);
        mapa.registrar(new Posicion(x - 1, y), oeste);
    }

    private Posicion leerPosicion(Percepcion percepcion) {
        int x = leerCoordenada(percepcion, "x");
        int y = leerCoordenada(percepcion, "y");
        return new Posicion(x, y);
    }

    private int leerCoordenada(Percepcion percepcion, String campo) {
        double valor = percepcion.getNumero(campo);
        if (!Double.isFinite(valor) || valor != Math.rint(valor)
                || valor < Integer.MIN_VALUE || valor > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("La coordenada " + campo + " debe ser entera.");
        }
        return (int) valor;
    }

    public Posicion getPosicion() {
        return posicion;
    }

    public Posicion getObjetivo() {
        return objetivo;
    }

    public Boolean getNorteBloqueado() {
        return norteBloqueado;
    }

    public Boolean getEsteBloqueado() {
        return esteBloqueado;
    }

    public Boolean getSurBloqueado() {
        return surBloqueado;
    }

    public Boolean getOesteBloqueado() {
        return oesteBloqueado;
    }

    public String getModoEnergia() {
        return modoEnergia;
    }

    public Double getEnergia() {
        return energia;
    }

    public MapaGrid getMapa() {
        return mapa;
    }
}
