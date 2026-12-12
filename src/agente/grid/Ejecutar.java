/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package agente.grid;

import api.ClienteDbaLab;
import entorno.grid.AccionGrid;
import entorno.grid.EntornoGrid;
import grid.MapaGrid;
import grid.Posicion;
import jade.core.Agent;
import jade.core.behaviours.TickerBehaviour;
import java.io.IOException;
import static java.lang.Math.abs;
import java.util.ArrayList;
import modelo.ControlRun;
import modelo.Reto;
import java.util.Queue;
import java.util.AbstractMap.SimpleEntry;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 *
 * @author Usuario
 */
public class Ejecutar extends TickerBehaviour{
    private final Reto retoGrid;
    private final String token;
    private ClienteDbaLab cliente;
    private EntornoGrid entorno;
    
    // VISOR
    private ObservadorGrid observador;
    private final List<Posicion> recorrido = new ArrayList<>();
    private AtomicBoolean cancelar;
    
    // Algoritmo de Búsqueda
    private ArrayList<Posicion> mejorPlan;
    
    public static class Nodo implements Comparable<Nodo> {
        final Nodo padre;
        final Posicion pos;
        final int g;
        final int h;
        
        Nodo(Nodo padre, Posicion pos, int g, int h) {
            this.padre = padre;
            this.pos = pos;
            this.g = g;
            this.h = h;
        }
        
        int f() {
            return g + h;
        }
        
        // Los nodos se comparan y gana el que tenga la menor f. Si por
        // lo que fuera hubiera empate, se comparan y gana el que tenga menor h
        @Override
        public int compareTo(Nodo otro) {
            if (this.f() != otro.f()) {
                return Integer.compare(this.f(), otro.f());
            }
            return Integer.compare(this.h, otro.h);
        }
    }
    
    
    Ejecutar(Agent agente, long periodo, String token, Reto retoGrid, ObservadorGrid observador, AtomicBoolean cancelar){
        super(agente, periodo);
        this.retoGrid = retoGrid;
        this.token = token;
        
        // VISOR
        this.observador = observador;
        this.cancelar = cancelar;
        
        this.mejorPlan = new ArrayList<>();
    }
    
    @Override
    public void onStart() {
        try {
            this.cliente = new ClienteDbaLab(this.token);
            
            if (retoGrid == null) {
                System.out.println("No se pudo encontrar el reto.");
                myAgent.doDelete();
                return;
            }

            EntornoGrid entornoLocal = new EntornoGrid(this.cliente, retoGrid);
            
            /* 
            Estado del run. Primero se inicia el run y luego se le pasa al método del entorno
            que sirve para ir actualizándolo
            */
            ControlRun controlRun = this.cliente.iniciarRun(retoGrid.getId());

            entornoLocal.actualizarControl(controlRun);

            if (!controlRun.estaActivo()) {
                System.out.println("El run se creó pero no está activo.");
                myAgent.doDelete();
                return;
            } else {
                this.entorno = entornoLocal;
            }
        } catch (IOException e) {
            System.out.println("No se sabe si el run se creó, no se reintenta.");
            myAgent.doDelete();
        } catch (InterruptedException e) {
            //Con currentThread().interrupt() dejamos constancia de que ha habido una interrupción
            Thread.currentThread().interrupt();
            System.out.println("Conexión interrumpida. No se repetirá ninguna petición.");
            myAgent.doDelete();
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
            myAgent.doDelete();
        }
    }
    
    @Override
    protected void onTick() {
        // VISOR: Para cerrar
        if (cancelar != null && cancelar.get()) {
            System.out.println("Cierre pedido por el usuario.");
            publicar("Cancelado por el usuario");
            stop();
            return;
        }
        
        if (this.entorno == null){
            System.out.println("Conectar falló.");
            stop();
            return;
        }
            
        // Se leen posición, obstáculos, objetivo y en caso de que se esté en modo energía, también la energía
        try {
            entorno.percibir();
        } catch (IOException e) {
            System.out.println("Fallo de lectura, reintento en el siguiente tick.");
            return;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            stop();
            return;
        } catch (IllegalStateException e) {
            System.out.println("Lectura inválida: " + e.getMessage());
            stop();
            return;
        }

        MapaGrid mapa = entorno.getMapa();      // Pillamos el mapa actualizado de entorno tras el percibir

        System.out.println("Estado del agente: " + this.entorno.getUltimoControl().getEstado());

        // El agente realiza una acción cada 500 ms. Si el estado no está activo, para.
        if (!this.entorno.estaActivo()) {
            publicar("Run terminado");                  // VISOR
            stop();
            return;
        }

        Posicion posicionActual = entorno.getPosicion();

        if (posicionActual == null) {
            System.out.println("La posición actual no es válida. Se salta esta vuelta");
            return;
        }

        // VISOR
        if (recorrido.isEmpty() || !recorrido.get(recorrido.size() - 1).equals(posicionActual)) {
            recorrido.add(posicionActual);
        }

        // Se realiza la decisión. La idea es que el algoritmo se haga un plan
        // y lo siga hasta que llegue al objetivo o hasta que no pueda avanzar más. La obtención
        // del plan se consigue mediante A* con el mapa conocido hasta ahora y una heurística (Manhattan en este caso).
        // Si no puede seguirlo más, lo que hará es recalcular un nuevo plan.

        // Se crea un plan en caso de que el plan esté vacío o de que la siguiente casilla esté bloqueada. Además, la primera
        // posición del plan debe ser la actual
        boolean condCrearPlan = mejorPlan.size() >= 2 && mejorPlan.get(0).equals(posicionActual) && mapa.getEstado(mejorPlan.get(1)) != MapaGrid.EstadoCasilla.BLOQUEADA;
        
        if (!condCrearPlan) {
            crearPlan(posicionActual);
        }
        
        // Ahora se realiza la acción que toca del plan
        Posicion objetivoInmediato = null;
        AccionGrid direccion = null;

        if (mejorPlan.size() >= 2) {
            objetivoInmediato = mejorPlan.get(1);
        }
        if (objetivoInmediato != null && mapa.getEstado(objetivoInmediato) != MapaGrid.EstadoCasilla.BLOQUEADA) {
            direccion = getMovimiento(posicionActual, objetivoInmediato); 
        }

        publicar("Plan: " + mejorPlan.size() + " casillas");   // VISOR

        if (direccion != null) {
            try {
                entorno.mover(direccion);
                mejorPlan.remove(0);
            } catch (IOException | IllegalStateException e) {
                System.out.println("Acción incierta, paro el reto: " + e.getMessage());
                stop();
                return;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                stop();
                return;
            }
        }
    }
    
    @Override
    public int onEnd() {
        if (this.entorno != null) {
            try {
                this.entorno.cerrar();
                return 0;
            } catch (IOException e) {
                System.out.println("No se pudo cerrar el run. Caducará solo a los 5 minutos.");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Cierre interrumpido. No se repetirá ninguna petición.");
            } catch (IllegalStateException e) {
                System.out.println("No se pudo cerrar el run: " + e.getMessage());
            }
        }
        
        return 1;
    }
    
    // VISOR
    private void publicar(String mensaje) {
        if (observador != null && entorno != null) {
            observador.actualizar(InstantaneaGrid.crear(entorno, recorrido, mejorPlan, mensaje));
        }
    }
    
    
    
    private void crearPlan(Posicion posicionActual) {  
        Posicion objetivo = entorno.getObjetivo();
        mejorPlan = new ArrayList<>();
        explorar(posicionActual, objetivo);
    }
    
    private void explorar(Posicion actual, Posicion objetivo) {
        MapaGrid mapa = entorno.getMapa();
        
        Map<Posicion, Integer> mejorG = new HashMap<>();    // Menor número de pasos con el que se ha llegado a una casilla hasta el momento
        PriorityQueue<Nodo> abierta = new PriorityQueue<>();    // Casillas descubiertas y todavía no expandidas
        Set<Posicion> cerrada = new HashSet<>();    // Casillas ya expandidas de las que se conoce su mejor camino posible
        
        // Se introduce en abierta la casilla inicial con g de valor 0
        abierta.add(new Nodo(null, actual, abierta.size(), manhattan(actual, objetivo)));
        
        while (!abierta.isEmpty()) {
            // Se obtiene primero la mejor casilla entre abiertas, la que tiene mejor f
            Nodo casillaActual = abierta.poll();
            
            // Como una casilla puede meterse varias veces en la cola hay que comprobar que
            // no se haya expandido previamente
            if (!cerrada.contains(casillaActual.pos)) {
                cerrada.add(casillaActual.pos);

                if (casillaActual.pos.equals(objetivo)) {
                    // Aquí se reconstruye el plan saltando de padre en padre cuando ya se ha
                    // encontrado el objetivo
                    mejorPlan = new ArrayList<>();
                    Nodo nodo = casillaActual;
                    
                    while(nodo != null) {
                        mejorPlan.add(nodo.pos);
                        nodo = nodo.padre;
                    }
                    
                    Collections.reverse(mejorPlan);
                    return;
                }
                
                // Se obtienen vecinas
                ArrayList<Posicion> vecinas = new ArrayList<>();
                for (int i = 0; i < 4; i++) {
                    vecinas.add(obtenerVecina(AccionGrid.values()[i], casillaActual.pos));
                }
                
                // Ahora se marcan las vecinas como candidatas a expandirse
                for (int i = 0; i < vecinas.size(); i++) {
                    boolean cond1 = mapa.getEstado(vecinas.get(i)) == MapaGrid.EstadoCasilla.BLOQUEADA;
                    boolean cond2 = cerrada.contains(vecinas.get(i));
                    
                    // Si está bloqueada o ya está en cerradas no se añade como candidata
                    if (!cond1 && !cond2) {
                        int nuevoG = casillaActual.g + 1;   // Se calcula el nuevo g que es obviamente uno más que la casilla actual
                        Integer gPrevio = mejorG.get(vecinas.get(i));   // Se obtiene el g que tenía antes esa casilla
                        
                        // Si el gPrevio es null es porque es la primera vez que se descubre esa casilla. Si el nuevo g es menor que el previo, hay una mejora
                        if (gPrevio == null || nuevoG < gPrevio) {
                            mejorG.put(vecinas.get(i), nuevoG);
                            abierta.add(new Nodo(casillaActual, vecinas.get(i), nuevoG, manhattan(vecinas.get(i), objetivo)));
                        } 
                    }
                }
            }
        }
    }
    
    private int manhattan(Posicion p1, Posicion p2) {
        int x = abs(p1.getX() - p2.getX());
        int y = abs(p1.getY() - p2.getY());
        
        return x + y;
    }
    
    private Posicion obtenerVecina(AccionGrid accion, Posicion pos) {
        Posicion vecina = new Posicion(0, 0);
        switch(accion) {
            case NORTE:
                vecina.setX(pos.getX());
                vecina.setY(pos.getY() - 1);
                break;
            case SUR:
                vecina.setX(pos.getX());
                vecina.setY(pos.getY() + 1);
                break;
            case ESTE:
                vecina.setX(pos.getX() + 1);
                vecina.setY(pos.getY());
                break;
            case OESTE:
                vecina.setX(pos.getX() - 1);
                vecina.setY(pos.getY());
                break;
        }
        
        return vecina;
    }
    
    private AccionGrid getMovimiento(Posicion p1, Posicion p2) {
        AccionGrid dirElegida = null;
        
        for (int i = 0; i < AccionGrid.values().length; i++) {
            AccionGrid dir = AccionGrid.values()[i];
            if (obtenerVecina(dir, p1).equals(p2)) {
                dirElegida = dir;
            }
        }
        
        return dirElegida;
    }
}