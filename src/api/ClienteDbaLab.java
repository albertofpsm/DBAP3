package api;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import modelo.ControlRun;
import modelo.Percepcion;
import modelo.ResultadoAccion;
import modelo.Reto;

/** Operaciones síncronas del laboratorio: cada llamada espera la respuesta del servidor. */
public class ClienteDbaLab {
    private final TransporteHttp transporte;
    private final JsonLab jsonlab = new JsonLab();

    public ClienteDbaLab(String token) {
        transporte = new TransporteHttp(token);
    }

    public Reto obtenerReto(long id) throws IOException, InterruptedException {
        String respuesta = transporte.get("challenges");
        List <Reto> lista = jsonlab.leerRetos(respuesta);
        
        Reto reto = null;
        
        for (int i = 0; i < lista.size(); i++) {
            if (id == lista.get(i).getId()) {
                reto = lista.get(i);
            }
        }
        
        return reto;
    }
    
    public ControlRun iniciarRun(long idReto) throws IOException, InterruptedException {
        String cuerpo = jsonlab.escribirInicio(idReto);
        String respuesta = transporte.post("runs", cuerpo);
        return jsonlab.leerControl(respuesta);
    }
    
    // Hace un POST sin cuerpo a .../perceptions/{sensorId}
    public Percepcion leerSensor(String runId, String sensorId) throws IOException, InterruptedException {
        String ruta = rutaRun(runId) + "/perceptions/" + codificar(sensorId);
        String respuesta = transporte.post(ruta, null);
        return jsonlab.leerPercepcion(respuesta);
    }
    
    // Hace un POST sin cuerpo a .../perceptions/{sensorId}. Para el reno y el santa se usa versión con agentTypeId
    public Percepcion leerSensor(String runId, String agentTypeId, String sensorId) throws IOException, InterruptedException {
        String ruta = rutaParticipante(runId, agentTypeId) + "/perceptions/" + codificar(sensorId);
        String respuesta = transporte.post(ruta, null);
        return jsonlab.leerPercepcion(respuesta);
    }
    
    
    // Construye el cuerpo json con escribirAccion, lo envía por POST y convierte la respuesta en ResultadoAccion
    public ResultadoAccion ejecutarAccion(String runId, String agentTypeId, String codigoAccion, JsonObject request) throws IOException, InterruptedException {
        String cuerpo = jsonlab.escribirAccion(codigoAccion, request);
        String respuesta = transporte.post(rutaRun(runId) + "/actions", cuerpo);
        return jsonlab.leerAccion(respuesta);
    }

    public ControlRun consultarRun(String runId) throws IOException, InterruptedException {
        String respuesta = transporte.get(rutaRun(runId));
        return jsonlab.leerControl(respuesta);
    }

    /** Abandona el intento; no significa haber resuelto el reto. */
    public ControlRun cerrarRun(String runId) throws IOException, InterruptedException {
        String respuesta = transporte.post(rutaRun(runId) + "/close", null);
        return jsonlab.leerControl(respuesta);
    }

    // Genera runs/{runId}
    private String rutaRun(String runId) {
        return "runs/" + codificar(runId);
    }
    
    // Genera runs/{runId}/agents/{agentTypeId}. Los demás métodos tienen esta ruta como base
    private String rutaParticipante(String runId, String agentTypeId) {
        if (agentTypeId == null) {
            return rutaRun(runId);
        }
        
        return rutaRun(runId) + "/agents/" + codificar(agentTypeId);
    }
    
    // Hace GET challenges/{idReto} para obtener el map rol y agentTypeId
    public Map<String, String> obtenerRoles(long idReto) throws IOException, InterruptedException {
        return jsonlab.leerRoles(transporte.get("challenges/" + idReto));
    }
    
    public ResultadoAccion consultarUltimaAccion(String runId) throws IOException, InterruptedException {
        String respuesta = transporte.get(rutaRun(runId) + "/actions/last");
        return jsonlab.leerAccion(respuesta);
    }
    
    private String codificar(String texto) {
        if (texto == null || texto.isBlank() || texto.equals(".") || texto.equals("..")) {
            throw new IllegalArgumentException("El identificador o código no puede estar vacío ni ser un punto de ruta.");
        }
        return URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
