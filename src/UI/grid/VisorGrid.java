package agente.grid;

import api.ClienteDbaLab;
import grid.MapaGrid;
import grid.Posicion;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;
import jade.wrapper.StaleProxyException;
import modelo.Reto;
import java.util.concurrent.atomic.AtomicBoolean;

/** Ventana: eliges un reto GRID_2D, pulsas Ejecutar y ves el mapa que el agente va descubriendo. */
public class VisorGrid extends JFrame {
    private final JPasswordField campoToken = new JPasswordField(24);
    private final JButton botonCargar = new JButton("Cargar retos");
    private final JComboBox<Reto> selector = new JComboBox<>();
    private final JButton botonEjecutar = new JButton("Ejecutar");
    private final JLabel etiqueta = new JLabel("Introduce el token y carga los retos.");
    private final PanelMapa panel = new PanelMapa();

    private String token;
    private ContainerController contenedor;
    private AgentController agente;
    private int contador = 0;
    private final Timer sondeo;

    private final JButton botonCerrar = new JButton("Cerrar run");
    private AtomicBoolean cancelar;

    public VisorGrid() {
        super("Visor Grid - DBA Lab");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel arriba = new JPanel(new FlowLayout(FlowLayout.LEFT));
        arriba.add(new JLabel("Token:"));
        arriba.add(campoToken);
        arriba.add(botonCargar);
        arriba.add(selector);
        arriba.add(botonEjecutar);
        arriba.add(botonCerrar);

        selector.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                    boolean seleccionado, boolean foco) {
                Component c = super.getListCellRendererComponent(lista, valor, indice, seleccionado, foco);
                if (valor instanceof Reto) {
                    setText(((Reto) valor).getNombre() + " (id " + ((Reto) valor).getId() + ")");
                }
                return c;
            }
        });
        botonEjecutar.setEnabled(false);
        botonCerrar.setEnabled(false);

        add(arriba, BorderLayout.NORTH);
        add(panel, BorderLayout.CENTER);
        add(etiqueta, BorderLayout.SOUTH);
        setSize(900, 760);
        setLocationRelativeTo(null);

        botonCargar.addActionListener(e -> cargarRetos());

        botonEjecutar.addActionListener(e -> ejecutar());
        botonCerrar.addActionListener(e -> cerrarRun());

        // Detecta que el agente ha muerto para rehabilitar el botón.
        sondeo = new Timer(1000, e -> {
            try {
                agente.getState();
            } catch (StaleProxyException | RuntimeException ex) {
                ((Timer) e.getSource()).stop();
                botonEjecutar.setEnabled(true);
                botonCerrar.setEnabled(false);   // CAMBIO: sin agente no hay nada que cerrar
            }
        });

    }

    private void cargarRetos() {
        token = new String(campoToken.getPassword()).trim();
        if (token.isEmpty()) {
            etiqueta.setText("El token está vacío.");
            return;
        }
        botonCargar.setEnabled(false);
        etiqueta.setText("Cargando retos...");

        // La red va fuera del hilo de Swing para no congelar la ventana.
        new SwingWorker<List<Reto>, Void>() {
            @Override
            protected List<Reto> doInBackground() throws Exception {
                List<Reto> grid = new ArrayList<>();
                for (Reto r : new ClienteDbaLab(token).listarRetos()) {
                    if ("GRID_2D".equals(r.getTipoEntorno())) {
                        grid.add(r);
                    }
                }
                return grid;
            }

            @Override
            protected void done() {
                botonCargar.setEnabled(true);
                try {
                    List<Reto> retos = get();
                    selector.removeAllItems();
                    for (Reto r : retos) {
                        selector.addItem(r);
                    }
                    botonEjecutar.setEnabled(!retos.isEmpty());
                    etiqueta.setText(retos.size() + " retos GRID_2D cargados.");
                } catch (Exception ex) {
                    etiqueta.setText("No se pudieron cargar los retos: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void ejecutar() {
        Reto reto = (Reto) selector.getSelectedItem();
        if (reto == null) {
            return;
        }
        try {
            if (contenedor == null) {
                Profile perfil = new ProfileImpl();
                perfil.setParameter(Profile.GUI, "false");
                contenedor = jade.core.Runtime.instance().createMainContainer(perfil);
            }
            panel.mostrar(null);
            cancelar = new AtomicBoolean(false);   // CAMBIO: flag nuevo en cada run
            ObservadorGrid observador = this::recibir;
            // Argumentos de AgenteGrid: token, id del reto, observador, flag de cancelación.
            agente = contenedor.createNewAgent("grid" + (++contador), "agente.grid.AgenteGrid",
                    new Object[]{token, reto.getId(), observador, cancelar});   // CAMBIO: 4.º argumento
            agente.start();
            botonEjecutar.setEnabled(false);
            botonCerrar.setEnabled(true);          // CAMBIO: ya se puede cerrar
            etiqueta.setText("Ejecutando: " + reto.getNombre());
            sondeo.start();
        } catch (StaleProxyException | RuntimeException ex) {
            etiqueta.setText("No se pudo lanzar el agente: " + ex.getMessage());
        }
    }

    /** Llamado desde el hilo del agente: salta al hilo de Swing antes de tocar la ventana. */
    private void recibir(InstantaneaGrid i) {
        SwingUtilities.invokeLater(() -> {
            panel.mostrar(i);
            etiqueta.setText("Run: " + i.getEstado()
                    + " | Posición: " + i.getPosicion()
                    + " | Objetivo: " + i.getObjetivo()
                    + " | Energía: " + i.getEnergia()
                    + " | " + i.getMensaje());
        });
    }

    /** Dibuja el rectángulo que contiene lo conocido, el objetivo y el plan. */
    private static class PanelMapa extends JPanel {
        private InstantaneaGrid foto;

        PanelMapa() {
            setPreferredSize(new Dimension(800, 600));
            setBackground(new Color(60, 60, 60));
        }

        void mostrar(InstantaneaGrid nueva) {
            foto = nueva;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (foto == null) {
                return;
            }
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            List<Posicion> puntos = new ArrayList<>(foto.getCasillas().keySet());
            puntos.addAll(foto.getPlan());
            if (foto.getObjetivo() != null) puntos.add(foto.getObjetivo());
            if (foto.getPosicion() != null) puntos.add(foto.getPosicion());
            if (puntos.isEmpty()) {
                return;
            }

            int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
            int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
            for (Posicion p : puntos) {
                minX = Math.min(minX, p.getX());
                maxX = Math.max(maxX, p.getX());
                minY = Math.min(minY, p.getY());
                maxY = Math.max(maxY, p.getY());
            }
            int columnas = maxX - minX + 1;
            int filas = maxY - minY + 1;
            int lado = Math.max(4, Math.min(getWidth() / columnas, getHeight() / filas));

            // Las celdas sin entrada en el mapa son DESCONOCIDA: se quedan en el color de fondo.
            for (Map.Entry<Posicion, MapaGrid.EstadoCasilla> e : foto.getCasillas().entrySet()) {
                g.setColor(e.getValue() == MapaGrid.EstadoCasilla.BLOQUEADA ? Color.BLACK : Color.WHITE);
                celda(g, e.getKey(), minX, minY, lado);
            }
            g.setColor(new Color(173, 216, 230));
            for (Posicion p : foto.getRecorrido()) {
                celda(g, p, minX, minY, lado);
            }
            g.setColor(new Color(255, 165, 0));
            for (Posicion p : foto.getPlan()) {
                int c = lado / 3;
                g.fillRect((p.getX() - minX) * lado + c, (p.getY() - minY) * lado + c, lado - 2 * c, lado - 2 * c);
            }
            if (foto.getObjetivo() != null) {
                g.setColor(new Color(0, 170, 0));
                celda(g, foto.getObjetivo(), minX, minY, lado);
            }
            if (foto.getPosicion() != null) {
                g.setColor(Color.RED);
                int m = Math.max(1, lado / 6);
                g.fillOval((foto.getPosicion().getX() - minX) * lado + m,
                        (foto.getPosicion().getY() - minY) * lado + m, lado - 2 * m, lado - 2 * m);
            }

            // Rejilla
            g.setColor(new Color(150, 150, 150));
            g.setStroke(new BasicStroke(1f));
            for (int i = 0; i <= columnas; i++) g.drawLine(i * lado, 0, i * lado, filas * lado);
            for (int j = 0; j <= filas; j++) g.drawLine(0, j * lado, columnas * lado, j * lado);
        }

        private void celda(Graphics g, Posicion p, int minX, int minY, int lado) {
            g.fillRect((p.getX() - minX) * lado, (p.getY() - minY) * lado, lado, lado);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VisorGrid().setVisible(true));
    }

    private void cerrarRun() {
        if (cancelar != null) {
            cancelar.set(true);
            botonCerrar.setEnabled(false);
            etiqueta.setText("Cerrando el run...");
        }
    }
}