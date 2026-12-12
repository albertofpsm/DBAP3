package modelo;

import com.google.gson.JsonObject;

/** Resultado de una acción. Aplicarla no implica que el run siga activo. */
public class ResultadoAccion {
    private String actionStatus;
    private String reasonCode;
    private ControlRun control;
    private long actionId;
    private JsonObject input;

    public String getEstado() {
        return actionStatus;
    }

    public String getMotivo() {
        return reasonCode;
    }

    public ControlRun getControl() {
        return control;
    }
    
    public long getActionId() {
        return actionId;
    }
    
    public JsonObject getInput() {
        return input;
    }
    
    public boolean seAplico() {
        return "APPLIED".equals(actionStatus);
    }

    public boolean estaEnCurso() {
        return "STARTED".equals(actionStatus);
    }
    
    public void validar() {
        if ((!"APPLIED".equals(actionStatus) && !"REJECTED".equals(actionStatus) && !"STARTED".equals(actionStatus)) || control == null) {
            throw new IllegalArgumentException("El resultado de la acción está incompleto o es desconocido.");
        }
        control.validar();
    }
}
