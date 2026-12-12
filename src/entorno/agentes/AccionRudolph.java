package entorno.agentes;

import entorno.Accion;

/** Movimientos propios de Grid y sus códigos oficiales. */
public enum AccionRudolph implements Accion {
    SIGUIENTE_OBJETIVO("grid.rescue.next-objective");

    private final String codigo;

    AccionRudolph(String codigo) {
        this.codigo = codigo;
    }

    @Override
    public String getCodigo() {
        return codigo;
    }
}
