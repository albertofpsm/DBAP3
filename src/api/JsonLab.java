package api;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.List;
import modelo.ControlRun;
import modelo.Percepcion;
import modelo.ResultadoAccion;
import modelo.Reto;
import java.util.Map;
import java.util.HashMap;

/** Prepara cuerpos JSON y convierte las respuestas del laboratorio en objetos Java. */
public class JsonLab {
    private final Gson gson = new Gson();

    public String escribirInicio(long idReto) {
        if (idReto <= 0) {
            throw new IllegalArgumentException("El identificador del reto debe ser positivo.");
        }
        JsonObject cuerpo = new JsonObject();
        cuerpo.addProperty("challengeId", idReto);
        return gson.toJson(cuerpo);
    }
    
    // Construye el cuerpo de una acción en Json
    public String escribirAccion(String codigoAccion, JsonObject request) {
        if (codigoAccion == null || codigoAccion.isBlank()) {
            throw new IllegalArgumentException("El código de acción no puede estar vacío.");
        }
        
        // Se construye el cuerpo del Json con la request si es necesario
        JsonObject cuerpo = new JsonObject();
        cuerpo.addProperty("actionCode", codigoAccion);
        
        // Si la request no es es null, se añade. En verdad la request solo la va a usar Rudolph que con una misma
        // acción puede hacer dos cosas distintas, y por eso la necesita
        if (request != null) {
            cuerpo.add("request", request);
        }
        
        return gson.toJson(cuerpo);     // El cuerpo se pasa a Json
    }

    /** Inicio, consulta y cierre devuelven un objeto control dentro de la respuesta. */
    public ControlRun leerControl(String respuesta) {
        try {
            JsonObject json = leerObjeto(respuesta);
            JsonElement envuelto = json.get("control");
            JsonObject datosControl = (envuelto != null && envuelto.isJsonObject())
                    ? envuelto.getAsJsonObject()
                    : json;

            ControlRun control = gson.fromJson(datosControl, ControlRun.class);
            control.validar();

            return control;
        } catch (JsonParseException | IllegalArgumentException e) {
            throw new IllegalStateException("Respuesta de control inválida: " + e.getMessage()
                    + " | cuerpo: " + respuesta, e);
        }
    }

    public Percepcion leerPercepcion(String respuesta) {
        try {
            JsonObject json = leerObjeto(respuesta);
            JsonElement valor = json.get("value");

            if (valor != null && !valor.isJsonNull() && !valor.isJsonObject()) {
                throw new IllegalArgumentException("El valor del sensor debe ser un objeto.");
            }

            Percepcion percepcion = gson.fromJson(json, Percepcion.class);
            percepcion.validar();

            return percepcion;
        } catch (JsonParseException | IllegalArgumentException e) {
            throw new IllegalStateException("Respuesta de percepción inválida.");
        }
    }

    public ResultadoAccion leerAccion(String respuesta) {
        try {
            JsonObject json = leerObjeto(respuesta);

            ResultadoAccion resultado = gson.fromJson(json, ResultadoAccion.class);
            resultado.validar();

            return resultado;
        } catch (JsonParseException | IllegalArgumentException e) {
            throw new IllegalStateException("Respuesta de acción inválida.");
        }
    }

    public List<Reto> leerRetos(String respuesta) {
        try {
            JsonObject json = leerObjeto(respuesta);
            JsonElement datosRetos = json.get("challenges");

            if (datosRetos == null || !datosRetos.isJsonArray()) {
                throw new IllegalArgumentException("Falta el array challenges.");
            }

            Reto[] retos = gson.fromJson(datosRetos, Reto[].class);
            for (Reto reto : retos) {
                if (reto == null) {
                    throw new IllegalArgumentException("Hay un reto nulo.");
                }
                reto.validar();
            }

            return List.of(retos);
        } catch (JsonParseException | IllegalArgumentException e) {
            throw new IllegalStateException("Respuesta de retos inválida: se esperaba JSON con retos completos.");
        }
    }
    
    // Sirve para convertir un String en un objeto Json
    private JsonObject leerObjeto(String respuesta) {
        JsonObject json = gson.fromJson(respuesta, JsonObject.class);
        if (json == null) {
            throw new IllegalArgumentException("La respuesta debe contener un objeto JSON.");
        }
        return json;
    }
    
    // Se usa para saber qué agentTypeId poner en la ruta de cada participante
    public Map<String, String> leerRoles(String respuesta) {
        JsonObject json = leerObjeto(respuesta);
        JsonElement agentes = json.get("agents");       // Se obtiene el campo agents, que es un array con una entrada por participante
        
        if (agentes == null || !agentes.isJsonArray()) {
            throw new IllegalStateException("El detalle del reto no incluye agents.");
        }
        
        Map<String, String> roles = new HashMap<>();
        JsonArray lista = agentes.getAsJsonArray();
        for (int i = 0; i < lista.size(); i++) {
            JsonObject object = lista.get(i).getAsJsonObject();
            roles.put(object.get("roleCode").getAsString(), object.get("agentTypeId").getAsString());   // Guarda la pareja rol e identificador de tipo de agente.
        }
        return roles;
    }
    
    private JsonObject obtenerObjeto(JsonObject json, String campo) {
        JsonElement valor = json.get(campo);
        if (valor == null || !valor.isJsonObject()) {
            throw new IllegalArgumentException("Falta el objeto " + campo + ".");
        }
        return valor.getAsJsonObject();
    }
}
