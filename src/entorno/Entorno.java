package entorno;

import api.ClienteDbaLab;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import modelo.ControlRun;
import modelo.Percepcion;
import modelo.ResultadoAccion;
import modelo.Reto;
import com.google.gson.JsonObject;

/** Acceso al mundo y estado percibido. No elige acciones ni contiene lógica JADE. */
public abstract class Entorno {
    private final ClienteDbaLab cliente;
    private final List<Sensor> sensores;
    private final List<Accion> acciones;
    private volatile ControlRun ultimoControl;
    private boolean accionIncierta;
    private final String agentTypeId;

    protected Entorno(ClienteDbaLab cliente, Reto reto, String agentTypeId, Sensor[] sensoresConocidos, Accion... accionesConocidas) {
        this.cliente = cliente;
        List<Sensor> sensoresDisponibles = new ArrayList<>();
        for (Sensor sensor : sensoresConocidos) {
            if (reto.getSensores().contains(sensor.getCodigo())) {
                sensoresDisponibles.add(sensor);
            }
        }
        sensores = List.copyOf(sensoresDisponibles);

        List<Accion> accionesDisponibles = new ArrayList<>();
        for (Accion accion : accionesConocidas) {
            if (reto.getAcciones().contains(accion.getCodigo())) {
                accionesDisponibles.add(accion);
            }
        }
        acciones = List.copyOf(accionesDisponibles);
        
        this.agentTypeId = agentTypeId;
    }

    /** Consulta sensores y actualiza las lecturas. Es una operación de red síncrona. */
    public abstract void percibir() throws IOException, InterruptedException;

    protected abstract void actualizarEstado(Sensor sensor, Percepcion percepcion);

    public final synchronized void actualizar(Percepcion percepcion) {
        actualizarControl(percepcion.getControl());
        if (estaActivo()) {
            for (Sensor sensor : sensores) {
                if (sensor.getCodigo().equals(percepcion.getSensorId())) {
                    actualizarEstado(sensor, percepcion);
                    return;
                }
            }
            throw new IllegalArgumentException("El sensor no está disponible en este entorno: " + percepcion.getSensorId());
        }
    }

    public final synchronized void actualizarControl(ControlRun control) {
        control.validar();
        if (ultimoControl != null) {
            if (!ultimoControl.getRunId().equals(control.getRunId())) {
                throw new IllegalArgumentException("El control pertenece a otro run.");
            }
            if (!ultimoControl.estaActivo() && control.estaActivo()) {
                throw new IllegalStateException("Un run terminado no puede reactivarse.");
            }
        }
        ultimoControl = control;
    }

    protected final synchronized void leerSensor(Sensor sensor) throws IOException, InterruptedException {
        String runId = obtenerRunId();
        if (!estaActivo()) {
            return;
        }
        if (!tieneSensor(sensor)) {
            throw new IllegalArgumentException("El reto no anuncia el sensor: " + sensor.getCodigo());
        }
        Percepcion percepcion = cliente.leerSensor(runId, agentTypeId, sensor.getCodigo());
        if (!sensor.getCodigo().equals(percepcion.getSensorId())) {
            throw new IllegalStateException("El servidor devolvió otro sensor.");
        }
        actualizar(percepcion);
    }

    protected final synchronized ResultadoAccion ejecutar(Accion accion, JsonObject request)
            throws IOException, InterruptedException {
        String runId = obtenerRunId();
        if (!estaActivo()) {
            throw new IllegalStateException("El run ya ha terminado.");
        }
        if (!acciones.contains(accion)) {
            throw new IllegalArgumentException("La acción no está disponible en este entorno.");
        }
        if (accionIncierta) {
            throw new IllegalStateException("La acción anterior no tiene respuesta confirmada. No se enviarán más acciones.");
        }

        // Si falla la petición, no sabemos si llegó a aplicarse: no repetirla.
        accionIncierta = true;
        ResultadoAccion resultado = cliente.ejecutarAccion(runId, agentTypeId, accion.getCodigo(), null);   // La request es null porque eso es lo que usará rudolph
        actualizarControl(resultado.getControl());
        accionIncierta = false;
        return resultado;
    }
    
    protected final synchronized ResultadoAccion ejecutar(Accion accion)
         throws IOException, InterruptedException {
        return ejecutar(accion, null);
    }

    public final synchronized ControlRun consultarControl() throws IOException, InterruptedException {
        actualizarControl(cliente.consultarRun(obtenerRunId()));
        return ultimoControl;
    }

    public final synchronized ResultadoAccion consultarUltimaAccion() throws IOException, InterruptedException {
        ResultadoAccion resultado = cliente.consultarUltimaAccion(obtenerRunId());
        actualizarControl(resultado.getControl());
        return resultado;
    }

    /** Comprueba el estado antes de abandonar el intento. No cierra un éxito ya alcanzado. */
    public final synchronized void cerrar() throws IOException, InterruptedException {
        if (estaActivo()) {
            consultarControl();
            if (estaActivo()) {
                actualizarControl(cliente.cerrarRun(obtenerRunId()));
            }
        }
    }

    private String obtenerRunId() {
        if (ultimoControl == null) {
            throw new IllegalStateException("El entorno todavía no tiene un run.");
        }
        return ultimoControl.getRunId();
    }
    
    public final synchronized ControlRun crearRun(long runId) throws IOException, InterruptedException {
       cliente.iniciarRun(runId);
        return ultimoControl;
    } //Para Santa
    
    public final synchronized ControlRun unirseARun(String runId) throws IOException, InterruptedException {
        actualizarControl(cliente.consultarRun(runId));
        return ultimoControl;
    } //Para Rudolph y buscador
    
    

    protected final boolean tieneSensor(Sensor sensor) {
        return sensores.contains(sensor);
    }

    public final boolean estaActivo() {
        ControlRun control = ultimoControl;
        return control != null && control.estaActivo();
    }

    public final ControlRun getUltimoControl() {
        return ultimoControl;
    }

    public final List<Sensor> getSensores() {
        return sensores;
    }

    public final List<Accion> getAcciones() {
        return acciones;
    }
}
