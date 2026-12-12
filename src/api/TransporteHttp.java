package api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class TransporteHttp {
    private final URI api = URI.create("http://orca.ugr.es:8080/api/v1/");
    private final String token;
    private final HttpClient httpclient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public TransporteHttp(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("El token no puede estar vacío.");
        }
        this.token = token.trim();
    }

    /** Espera la respuesta y devuelve su cuerpo como texto. */
    public String get(String ruta) throws IOException, InterruptedException {
        HttpRequest peticion = prepararPeticion(ruta).GET().build();
        return enviar(peticion);
    }

    /** Un cuerpo null indica un POST sin cuerpo, no un JSON con el valor null. */
    public String post(String ruta, String cuerpo) throws IOException, InterruptedException {
        HttpRequest.Builder peticion = prepararPeticion(ruta);
        if (cuerpo == null) {
            peticion.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            peticion.header("Content-Type", "application/json");
            peticion.POST(HttpRequest.BodyPublishers.ofString(cuerpo));
        }
        return enviar(peticion.build());
    }

    private HttpRequest.Builder prepararPeticion(String ruta) {
        return HttpRequest.newBuilder(api.resolve(ruta))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(20));
    }

    private String enviar(HttpRequest peticion) throws IOException, InterruptedException {
        // No repetir automáticamente: un POST podría haberse aplicado ya.
        HttpResponse<String> respuesta = httpclient.send(peticion, HttpResponse.BodyHandlers.ofString());
        if (respuesta.statusCode() < 200 || respuesta.statusCode() >= 300) {
            throw new IllegalStateException("Petición fallida: HTTP " + respuesta.statusCode() + " | " + respuesta.body());
        }
        return respuesta.body();
    }
}
