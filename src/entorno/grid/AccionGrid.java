package entorno.grid;

import entorno.Accion;

/** Movimientos propios de Grid y sus códigos oficiales. */
public enum AccionGrid implements Accion {
    NORTE("grid.move.north"),
    ESTE("grid.move.east"),
    SUR("grid.move.south"),
    OESTE("grid.move.west");

    private final String codigo;

    AccionGrid(String codigo) {
        this.codigo = codigo;
    }

    @Override
    public String getCodigo() {
        return codigo;
    }
}
