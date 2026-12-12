package modelo;

import java.util.Map;

/** Lectura de un sensor y estado del run en el momento de la lectura. */
public class Percepcion {
    private String sensorId;
    private Map<String, Object> value;
    private ControlRun control;

    public String getSensorId() {
        return sensorId;
    }

    public ControlRun getControl() {
        return control;
    }

    public double getNumero(String campo) {
        Object valor = value == null ? null : value.get(campo);
        if (!(valor instanceof Number)) {
            throw new IllegalStateException("El sensor no contiene el campo numérico " + campo);
        }
        return ((Number) valor).doubleValue();
    }

    public boolean getBooleano(String campo) {
        Object valor = value == null ? null : value.get(campo);
        if (!(valor instanceof Boolean)) {
            throw new IllegalStateException("El sensor no contiene el campo booleano " + campo);
        }
        return (Boolean) valor;
    }

    public String getTexto(String campo) {
        Object valor = value == null ? null : value.get(campo);
        if (!(valor instanceof String)) {
            throw new IllegalStateException("El sensor no contiene el campo de texto " + campo);
        }
        return (String) valor;
    }

    public void validar() {
        if (sensorId == null || sensorId.isBlank() || control == null) {
            throw new IllegalArgumentException("La percepción está incompleta.");
        }
        control.validar();
        // Si el run ha terminado, lo importante es entregar su control al agente.
        if (value == null && control.estaActivo()) {
            throw new IllegalArgumentException("Falta el valor del sensor.");
        }
    }
}
