package entorno.agentes;

import entorno.Accion;

/** Movimientos propios de Grid y sus códigos oficiales. */
public enum AccionSanta implements Accion {
    VALIDAR_PETICION("grid.rescue.validate"),
    COMPROBAR_ENTREGA("grid.rescue.deliver");

    private final String codigo;

    AccionSanta(String codigo) {
        this.codigo = codigo;
    }

    @Override
    public String getCodigo() {
        return codigo;
    }
}
