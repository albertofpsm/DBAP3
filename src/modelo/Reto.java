package modelo;

import java.util.Collections;
import java.util.List;

/** Datos de un reto anunciado por el laboratorio. No contiene decisiones. */
public class Reto {
    // Los nombres coinciden con los campos JSON del servidor.
    private long id;
    private String name;
    private String environmentType;
    private String agentTypeCode;
    private List<String> sensorCodes;
    private List<String> actionCodes;

    // Gson utiliza este constructor y completa los campos desde el JSON.
    private Reto() {
    }

    public long getId() {
        return id;
    }

    public String getNombre() {
        return name;
    }

    public String getTipoEntorno() {
        return environmentType;
    }

    public String getTipoAgente() {
        return agentTypeCode;
    }

    public List<String> getSensores() {
        return Collections.unmodifiableList(sensorCodes);
    }

    public List<String> getAcciones() {
        return Collections.unmodifiableList(actionCodes);
    }

    /** Comprueba los campos necesarios antes de entregar el objeto al agente. */
    public void validar() {
        if (id <= 0 || name == null || name.isBlank()
                || environmentType == null || environmentType.isBlank()
                || agentTypeCode == null || agentTypeCode.isBlank()
                || sensorCodes == null || actionCodes == null
                || sensorCodes.stream().anyMatch(c -> c == null || c.isBlank())
                || actionCodes.stream().anyMatch(c -> c == null || c.isBlank())) {
            throw new IllegalArgumentException("El reto contiene campos ausentes o inválidos.");
        }
    }
}
