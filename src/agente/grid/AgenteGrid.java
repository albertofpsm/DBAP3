/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package agente.grid;

import api.ClienteDbaLab;
import entorno.grid.EntornoGrid;
import jade.core.Agent;
import jade.core.behaviours.SequentialBehaviour;
import java.io.IOException;
import java.util.List;
import modelo.ControlRun;
import modelo.Reto;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 *
 * @author Usuario
 */
public class AgenteGrid extends Agent{
    private ClienteDbaLab cliente;
    private static final long PERIODO = 250;
    
    public ClienteDbaLab getCliente() {
        return cliente;
    }

    public void setCliente(ClienteDbaLab cliente) {
        this.cliente = cliente;
    }
    
    @Override
    protected void setup() {

        Object[] argumentos = getArguments();
        
        if(argumentos == null || argumentos.length <= 0){
            System.out.println("No hay argumentos o hay algún error con estos.");
            doDelete();
            return;
        }
        
        String token = argumentos[0].toString();
        
        if (token.isBlank()){
            System.out.println("El token está vacío.");
            doDelete();
            return;
        }
        
        // VISOR. Argumentos opcionales. [1] = id del reto, [2] = observador. Si no están, quedan en null.
        Long idReto = null;
        ObservadorGrid observador = null;
        if (argumentos.length > 1 && argumentos[1] instanceof Long) {
            idReto = (Long) argumentos[1];
        }
        if (argumentos.length > 2 && argumentos[2] instanceof ObservadorGrid) {
            observador = (ObservadorGrid) argumentos[2];
        }
        
        AtomicBoolean cancelar = null;
        if (argumentos.length > 3 && argumentos[3] instanceof AtomicBoolean) {
            cancelar = (AtomicBoolean) argumentos[3];
        }
        
        
        this.cliente = new ClienteDbaLab(token);
        
        try {
            Reto reto = cliente.obtenerReto(idReto);
            addBehaviour(new agente.grid.Ejecutar(this, PERIODO, token, reto, observador, cancelar));
        } catch (IOException e) {
            System.out.println("No se ha podido listar los retos.");
            doDelete();
            return;
        } catch (InterruptedException e) {
            //Con currentThread().interrupt() dejamos constancia de que ha habido una interrupción
            Thread.currentThread().interrupt();
            System.out.println("Conexión interrumpida. No se repetirá ninguna petición.");
            doDelete();
            return;
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
            doDelete();
            return;
        }
    }
    
    @Override
    protected void takeDown() {
        
    }
}