package entorno.grid;

import entorno.Sensor;

/** Sensores propios de Grid y sus códigos oficiales. */
public enum SensorGrid implements Sensor {
    POSICION("grid.position"),
    OBSTACULOS("grid.bumpers"),
    OBJETIVO("grid.target"),
    ENERGIA("grid.energy");

    private final String codigo;

    SensorGrid(String codigo) {
        this.codigo = codigo;
    }

    @Override
    public String getCodigo() {
        return codigo;
    }
}
