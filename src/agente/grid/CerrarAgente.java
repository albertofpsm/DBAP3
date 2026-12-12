/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package agente.grid;

import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;

/**
 *
 * @author Usuario
 */
public class CerrarAgente extends OneShotBehaviour {
    
    CerrarAgente(Agent agente){
        super(agente);
    }
    
    @Override
    public void action() {
        System.out.println("Cerrando agente.");
        myAgent.doDelete();
    }
}
