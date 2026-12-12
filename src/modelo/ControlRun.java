package modelo;

import java.util.List;

/** Estado oficial de un intento, comunicado por el laboratorio. */
public class ControlRun {
    private String runId;
    private String runStatus;
    private String reasonCode;
    private Integer remainingObjectives;
    
    
    public String getRunId() {
        return runId;
    }

    public String getEstado() {
        return runStatus;
    }

    /** Puede ser null si el servidor no ha indicado un motivo. */
    public String getMotivo() {
        return reasonCode;
    }
    
    public Integer getRemainingObjectives() {
        return remainingObjectives;
    }
    
    public boolean estaActivo() {
        return "ACTIVE".equals(runStatus);
    }

    public void validar() {
        if (runId == null || runId.isBlank() || runStatus == null
                || !List.of("ACTIVE", "SUCCEEDED", "FAILED", "EXPIRED", "INTERRUPTED").contains(runStatus)) {
            throw new IllegalArgumentException("El control del run está incompleto o tiene un estado desconocido.");
        }
    }
}
