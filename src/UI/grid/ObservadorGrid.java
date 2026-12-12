package agente.grid;

/** Recibe una foto del estado del agente tras cada tick. Se llama desde el hilo del agente. */
public interface ObservadorGrid {
    void actualizar(InstantaneaGrid instantanea);
}