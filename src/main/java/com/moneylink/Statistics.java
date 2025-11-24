package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import org.json.*;

public class Statistics extends JFrame {

    private String token;
    private int currentSalaId = -1;
    private String currentSalaName = "";

    private JSONArray salasArray;

    private JComboBox<String> salasCombo;
    private JComboBox<String> mesStatsCombo;
    private JPanel mainContentPanel;

    // Contenedores
    private JPanel barChartContainer;       // Balance Mensual
    private JPanel pieGastosContainer;      // Categorías Gastos
    private JPanel pieIngresosContainer;    // Categorías Ingresos
    private JPanel lineChartContainer;      // Evolución Tiquets
    private JPanel memberChartContainer;    // Aportación Miembros

    private final String[] MONTH_NAMES = { "Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic" };
    private final String TOTAL_OPTION = "Total (12 Meses)";

    // Colores fijos (20)
    private final Color[] chartColors = {
        new Color(255, 99, 132), new Color(54, 162, 235), new Color(255, 205, 86),
        new Color(75, 192, 192), new Color(153, 102, 255), new Color(255, 159, 64),
        new Color(231, 76, 60),  new Color(46, 204, 113),  new Color(52, 152, 219),
        new Color(155, 89, 182), new Color(241, 196, 15),  new Color(230, 126, 34),
        new Color(26, 188, 156), new Color(44, 62, 80),    new Color(149, 165, 166),
        new Color(211, 84, 0),   new Color(189, 195, 199), new Color(127, 140, 141),
        new Color(255, 0, 255),  new Color(0, 255, 255)
    };

    // --- Estructuras de Datos ---
    
    // 1. Globales
    private Map<Integer, Map<Integer, Double>> allMonthlyNeto = new HashMap<>();
    private Map<Integer, Map<Integer, Double>> allMonthlyIngresosTotal = new HashMap<>();
    private Map<Integer, Map<Integer, Double>> allMonthlyGastosTotal = new HashMap<>();

    // 2. Categorías
    private Map<Integer, Map<String, Double>> allTotalCategoryGastos = new HashMap<>();
    private Map<Integer, Map<String, Double>> allTotalCategoryIngresos = new HashMap<>();
    private Map<Integer, Map<Integer, Map<String, Double>>> allCategoryGastosByOffset = new HashMap<>();
    private Map<Integer, Map<Integer, Map<String, Double>>> allCategoryIngresosByOffset = new HashMap<>();

    // 3. Tiquets Listas
    private Map<Integer, Map<Integer, List<Double>>> allRawIngresosList = new HashMap<>();
    private Map<Integer, Map<Integer, List<Double>>> allRawGastosList = new HashMap<>();
    
    // 4. Usuarios (Miembros)
    // Map<SalaID, Map<MonthOffset, Map<UserName, Balance>>>
    private Map<Integer, Map<Integer, Map<String, Double>>> allUserBalancesByOffset = new HashMap<>();
    // Map<SalaID, Map<UserName, BalanceTotal>>
    private Map<Integer, Map<String, Double>> allTotalUserBalances = new HashMap<>();


    public Statistics(String token) {
        this.token = token;
        setTitle("Estadísticas Financieras");
        setSize(1000, 950); 
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(0, 204, 204));

        initUI();
        loadSalas();
    }

    private void initUI() {
        // Panel Superior
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        topPanel.setBackground(new Color(230, 255, 255));
        topPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        topPanel.add(new JLabel("Sala Seleccionada:"));
        salasCombo = new JComboBox<>();
        salasCombo.setPreferredSize(new Dimension(200, 25));
        styleComboBox(salasCombo);
        topPanel.add(salasCombo);
        add(topPanel, BorderLayout.NORTH);

        // Scroll Central
        mainContentPanel = new JPanel();
        mainContentPanel.setLayout(new BoxLayout(mainContentPanel, BoxLayout.Y_AXIS));
        mainContentPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainContentPanel.setBackground(new Color(0, 204, 204));

        JScrollPane scrollPane = new JScrollPane(mainContentPanel, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(20);
        add(scrollPane, BorderLayout.CENTER);

        // 1. Barras (Balance Neto)
        barChartContainer = new JPanel(new BorderLayout());
        setupContainer(barChartContainer, 300);

        // Selector Período
        JPanel mesPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        mesPanel.setBackground(new Color(230, 255, 255));
        mesStatsCombo = new JComboBox<>();
        mesStatsCombo.setPreferredSize(new Dimension(150, 25));
        styleComboBox(mesStatsCombo);
        llenarMesStatsCombo();
        mesPanel.add(new JLabel("Detalle por Período:"));
        mesPanel.add(mesStatsCombo);

        // 2. Pies
        pieGastosContainer = new JPanel(new BorderLayout());
        setupContainer(pieGastosContainer, 280);
        
        pieIngresosContainer = new JPanel(new BorderLayout());
        setupContainer(pieIngresosContainer, 280);

        // 3. Líneas (Evolución)
        lineChartContainer = new JPanel(new BorderLayout());
        setupContainer(lineChartContainer, 350);

        // 4. Miembros (Horizontal)
        memberChartContainer = new JPanel(new BorderLayout());
        setupContainer(memberChartContainer, 300);

        mainContentPanel.add(barChartContainer);
        mainContentPanel.add(Box.createVerticalStrut(15));
        mainContentPanel.add(mesPanel);
        mainContentPanel.add(Box.createVerticalStrut(10));
        mainContentPanel.add(pieGastosContainer);
        mainContentPanel.add(Box.createVerticalStrut(10));
        mainContentPanel.add(pieIngresosContainer);
        mainContentPanel.add(Box.createVerticalStrut(10));
        mainContentPanel.add(lineChartContainer);
        mainContentPanel.add(Box.createVerticalStrut(10));
        mainContentPanel.add(memberChartContainer);

        // Botón Atrás
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonPanel.setBackground(new Color(0, 204, 204));
        JButton backButton = new JButton("Atrás");
        backButton.setPreferredSize(new Dimension(100, 35));
        backButton.setBackground(new Color(255, 204, 204));
        backButton.addActionListener(e -> dispose());
        buttonPanel.add(backButton);
        add(buttonPanel, BorderLayout.SOUTH);

        // Listeners
        salasCombo.addActionListener(e -> { if (salasCombo.getSelectedIndex() >= 0) updateSelectedSala(); });
        mesStatsCombo.addActionListener(e -> updateMonthSpecificCharts());
    }

    private void setupContainer(JPanel panel, int height) {
        panel.setPreferredSize(new Dimension(900, height));
        panel.setMaximumSize(new Dimension(900, height));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
    }

    private void styleComboBox(JComboBox<String> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBackground(new Color(245, 255, 255));
    }

    private void llenarMesStatsCombo() {
        mesStatsCombo.removeAllItems();
        Calendar cal = Calendar.getInstance();
        int mesActual = cal.get(Calendar.MONTH);
        for (int i = 3; i >= 0; i--) {
            int mesCalc = (mesActual - i + 12) % 12;
            String nombreMes = MONTH_NAMES[mesCalc] + (i == 0 ? " (Actual)" : "");
            mesStatsCombo.addItem(nombreMes);
        }
        mesStatsCombo.addItem(TOTAL_OPTION);
        mesStatsCombo.setSelectedIndex(3);
    }

    // --- CARGA DE DATOS ---
    private void loadSalas() {
        new Thread(() -> {
            try {
                URL url = new URL("https://ioc.ferter.es/api/salas/me");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestMethod("GET");

                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();

                JSONObject json = new JSONObject(response.toString());
                if (json.getInt("status") == 1) {
                    salasArray = json.getJSONArray("salas");
                    SwingUtilities.invokeLater(() -> {
                        salasCombo.removeAllItems();
                        for (int i = 0; i < salasArray.length(); i++) {
                            JSONObject s = salasArray.getJSONObject(i);
                            salasCombo.addItem(s.getString("sala_name"));
                        }
                        if (salasArray.length() > 0) {
                            salasCombo.setSelectedIndex(0);
                            updateSelectedSala();
                        }
                    });
                }
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Error: " + e.getMessage()));
            }
        }).start();
    }

    private void updateSelectedSala() {
        int index = salasCombo.getSelectedIndex();
        if (index >= 0) {
            JSONObject selected = salasArray.getJSONObject(index);
            currentSalaId = selected.getInt("sala_id");
            currentSalaName = selected.getString("sala_name");
            loadAllFinancesForSala();
        }
    }

    private void loadAllFinancesForSala() {
        if (allMonthlyNeto.containsKey(currentSalaId)) {
            drawAllCharts();
            return;
        }

        Map<Integer, Double> monthlyNeto = new TreeMap<>();
        Map<Integer, Double> monthlyIngresosSum = new TreeMap<>();
        Map<Integer, Double> monthlyGastosSum = new TreeMap<>();
        
        Map<Integer, List<Double>> rawIngresosMap = new HashMap<>();
        Map<Integer, List<Double>> rawGastosMap = new HashMap<>();
        
        Map<String, Double> totalGastosCat = new HashMap<>();
        Map<String, Double> totalIngresosCat = new HashMap<>();
        Map<Integer, Map<String, Double>> catGastosOffset = new HashMap<>();
        Map<Integer, Map<String, Double>> catIngresosOffset = new HashMap<>();

        // Estructuras para usuarios
        Map<String, Double> totalUserBalance = new HashMap<>();
        Map<Integer, Map<String, Double>> userBalanceByOffset = new HashMap<>();

        try {
            Calendar cal = Calendar.getInstance();
            int currentMonth = cal.get(Calendar.MONTH);

            for (int i = 0; i <= 11; i++) {
                int monthOffset = -i;
                int monthIndex = (currentMonth - i + 12) % 12;

                URL monthUrl = new URL("https://ioc.ferter.es/api/salas/" + currentSalaId + "/" + monthOffset);
                HttpURLConnection conn = (HttpURLConnection) monthUrl.openConnection();
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestMethod("GET");

                double mesIngresoTotal = 0;
                double mesGastoTotal = 0;

                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null) sb.append(line);
                    in.close();

                    JSONObject jsonResponse = new JSONObject(sb.toString());
                    if (jsonResponse.has("sala")) {
                        JSONObject salaObj = jsonResponse.getJSONObject("sala");
                        JSONArray tickets = salaObj.optJSONArray("tiquets");
                        double balance = salaObj.optDouble("balance", 0.0);
                        monthlyNeto.put(monthIndex, balance);

                        Map<String, Double> gastosMes = new HashMap<>();
                        Map<String, Double> ingresosMes = new HashMap<>();
                        List<Double> listaIngresosMes = new ArrayList<>();
                        List<Double> listaGastosMes = new ArrayList<>();
                        
                        // Mapa de usuarios para ESTE mes
                        Map<String, Double> userMonthBalance = new HashMap<>();

                        if (tickets != null) {
                            for (int t = 0; t < tickets.length(); t++) {
                                JSONObject ticket = tickets.getJSONObject(t);
                                double amount = ticket.optDouble("amount", 0.0);
                                String catName = ticket.optString("category_name", "Otros");
                                boolean esIngreso = ticket.optBoolean("es_ingreso", true);
                                String userName = ticket.optString("user_name", "Desconocido");

                                // Calcular balance de usuario: Ingreso suma, Gasto resta
                                double valSigned = esIngreso ? amount : -amount;
                                userMonthBalance.merge(userName, valSigned, Double::sum);
                                totalUserBalance.merge(userName, valSigned, Double::sum);

                                if (esIngreso) {
                                    ingresosMes.merge(catName, amount, Double::sum);
                                    totalIngresosCat.merge(catName, amount, Double::sum);
                                    listaIngresosMes.add(amount);
                                    mesIngresoTotal += amount;
                                } else {
                                    gastosMes.merge(catName, amount, Double::sum);
                                    totalGastosCat.merge(catName, amount, Double::sum);
                                    listaGastosMes.add(amount);
                                    mesGastoTotal += amount;
                                }
                            }
                        }
                        catGastosOffset.put(monthOffset, gastosMes);
                        catIngresosOffset.put(monthOffset, ingresosMes);
                        rawIngresosMap.put(monthOffset, listaIngresosMes);
                        rawGastosMap.put(monthOffset, listaGastosMes);
                        userBalanceByOffset.put(monthOffset, userMonthBalance);
                    }
                }
                monthlyIngresosSum.put(monthIndex, mesIngresoTotal);
                monthlyGastosSum.put(monthIndex, mesGastoTotal);
            }

            allMonthlyNeto.put(currentSalaId, monthlyNeto);
            allMonthlyIngresosTotal.put(currentSalaId, monthlyIngresosSum);
            allMonthlyGastosTotal.put(currentSalaId, monthlyGastosSum);
            allRawIngresosList.put(currentSalaId, rawIngresosMap);
            allRawGastosList.put(currentSalaId, rawGastosMap);

            allTotalCategoryGastos.put(currentSalaId, totalGastosCat);
            allTotalCategoryIngresos.put(currentSalaId, totalIngresosCat);
            allCategoryGastosByOffset.put(currentSalaId, catGastosOffset);
            allCategoryIngresosByOffset.put(currentSalaId, catIngresosOffset);

            allTotalUserBalances.put(currentSalaId, totalUserBalance);
            allUserBalancesByOffset.put(currentSalaId, userBalanceByOffset);

            drawAllCharts();

        } catch (Exception e) {
            System.err.println("Error cargando datos: " + e.getMessage());
        }
    }

    private void drawAllCharts() {
        // 1. Barras
        Map<Integer, Double> barData = allMonthlyNeto.getOrDefault(currentSalaId, new HashMap<>());
        barChartContainer.removeAll();
        barChartContainer.add(new BarChartPanel(barData, currentSalaName), BorderLayout.CENTER);
        barChartContainer.revalidate();
        barChartContainer.repaint();

        // Resto
        updateMonthSpecificCharts();
    }

    private void updateMonthSpecificCharts() {
        String selectedItem = (String) mesStatsCombo.getSelectedItem();
        if (selectedItem == null) return;

        Map<String, Double> pieGastosData;
        Map<String, Double> pieIngresosData;
        Map<String, Double> memberData;
        
        boolean isTotalMode = selectedItem.equals(TOTAL_OPTION);
        List<Double> lineIngresosList = null;
        List<Double> lineGastosList = null;
        Map<Integer, Double> monthlyIngresosTotal = null;
        Map<Integer, Double> monthlyGastosTotal = null;
        
        // Totales para la leyenda de la gráfica de líneas
        double totalIngresosPeriodo = 0;
        double totalGastosPeriodo = 0;

        if (currentSalaId != -1) {
            if (isTotalMode) {
                // DATOS TOTALES
                pieGastosData = allTotalCategoryGastos.getOrDefault(currentSalaId, Collections.emptyMap());
                pieIngresosData = allTotalCategoryIngresos.getOrDefault(currentSalaId, Collections.emptyMap());
                monthlyIngresosTotal = allMonthlyIngresosTotal.getOrDefault(currentSalaId, Collections.emptyMap());
                monthlyGastosTotal = allMonthlyGastosTotal.getOrDefault(currentSalaId, Collections.emptyMap());
                memberData = allTotalUserBalances.getOrDefault(currentSalaId, Collections.emptyMap());
                
                totalIngresosPeriodo = pieIngresosData.values().stream().mapToDouble(d->d).sum();
                totalGastosPeriodo = pieGastosData.values().stream().mapToDouble(d->d).sum();
            } else {
                // DATOS MES
                int selectedIndex = mesStatsCombo.getSelectedIndex();
                int monthOffset = -(3 - selectedIndex);
                
                pieGastosData = allCategoryGastosByOffset.getOrDefault(currentSalaId, Collections.emptyMap())
                        .getOrDefault(monthOffset, Collections.emptyMap());
                pieIngresosData = allCategoryIngresosByOffset.getOrDefault(currentSalaId, Collections.emptyMap())
                        .getOrDefault(monthOffset, Collections.emptyMap());
                
                lineIngresosList = allRawIngresosList.getOrDefault(currentSalaId, Collections.emptyMap())
                        .getOrDefault(monthOffset, Collections.emptyList());
                lineGastosList = allRawGastosList.getOrDefault(currentSalaId, Collections.emptyMap())
                        .getOrDefault(monthOffset, Collections.emptyList());
                
                memberData = allUserBalancesByOffset.getOrDefault(currentSalaId, Collections.emptyMap())
                        .getOrDefault(monthOffset, Collections.emptyMap());

                totalIngresosPeriodo = pieIngresosData.values().stream().mapToDouble(d->d).sum();
                totalGastosPeriodo = pieGastosData.values().stream().mapToDouble(d->d).sum();
            }
        } else {
            pieGastosData = new HashMap<>();
            pieIngresosData = new HashMap<>();
            memberData = new HashMap<>();
        }

        // Pies
        pieGastosContainer.removeAll();
        pieGastosContainer.add(new PieChartSortedPanel(pieGastosData, selectedItem, "Gastos"), BorderLayout.CENTER);
        pieGastosContainer.revalidate();

        pieIngresosContainer.removeAll();
        pieIngresosContainer.add(new PieChartSortedPanel(pieIngresosData, selectedItem, "Ingresos"), BorderLayout.CENTER);
        pieIngresosContainer.revalidate();

        // Líneas
        lineChartContainer.removeAll();
        lineChartContainer.add(new AdvancedLineChartPanel(
            isTotalMode, 
            lineIngresosList, lineGastosList, 
            monthlyIngresosTotal, monthlyGastosTotal,
            totalIngresosPeriodo, totalGastosPeriodo
        ), BorderLayout.CENTER);
        lineChartContainer.revalidate();

        // Miembros
        memberChartContainer.removeAll();
        memberChartContainer.add(new MemberChartPanel(memberData), BorderLayout.CENTER);
        memberChartContainer.revalidate();
        
        repaint();
    }

    // =========================================================
    // PANELES GRÁFICOS
    // =========================================================

    // 1. BARRAS (Balance Neto) - CON VALORES ENCIMA/DEBAJO
    private class BarChartPanel extends JPanel {
        private final Map<Integer, Double> data;
        private final String salaName;

        public BarChartPanel(Map<Integer, Double> data, String salaName) {
            this.data = data;
            this.salaName = salaName;
            setBackground(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int pad = 40;

            g2d.setFont(new Font("Segoe UI", Font.BOLD, 14));
            String title = "Balance Neto Mensual - " + salaName;
            int tw = g2d.getFontMetrics().stringWidth(title);
            g2d.drawString(title, (w - tw) / 2, 25);

            g2d.setColor(Color.LIGHT_GRAY);
            g2d.drawLine(pad, h - pad, w - pad, h - pad);
            g2d.drawLine(pad, pad, pad, h - pad);

            double maxVal = 1.0;
            for (double v : data.values()) if (Math.abs(v) > maxVal) maxVal = Math.abs(v);
            
            double zeroY = h - pad - (h - 2.0 * pad) / 2.0;
            g2d.setColor(Color.GRAY);
            g2d.drawLine(pad, (int)zeroY, w - pad, (int)zeroY);

            int items = 12;
            int barW = (w - 2 * pad) / items;

            for (int i = 0; i < items; i++) {
                double val = data.getOrDefault(i, 0.0);
                double ratio = val / maxVal;
                int barH = (int) (Math.abs(ratio) * (h - 2 * pad) / 2.0);
                
                int x = pad + i * barW;
                int y = (val >= 0) ? (int)zeroY - barH : (int)zeroY;

                g2d.setColor(val >= 0 ? new Color(46, 204, 113) : new Color(231, 76, 60));
                g2d.fillRect(x + 5, y, barW - 10, barH);

                // Texto Mes
                g2d.setColor(Color.BLACK);
                g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                String m = MONTH_NAMES[i];
                int mx = x + (barW - g2d.getFontMetrics().stringWidth(m)) / 2;
                g2d.drawString(m, mx, h - pad + 15);

                // Valor (Restaurado)
                String valStr = String.format("%.0f€", val);
                int vx = x + (barW - g2d.getFontMetrics().stringWidth(valStr)) / 2;
                int vy = (val >= 0) ? y - 5 : y + barH + 15; 
                g2d.setColor(Color.DARK_GRAY);
                g2d.drawString(valStr, vx, vy);
            }
        }
    }

    // 2. PIE CHART
    private class PieChartSortedPanel extends JPanel {
        private final Map<String, Double> data;
        private final String titleStr;
        private final Map<String, Color> colorMap;
        private final List<String> sortedKeys;

        public PieChartSortedPanel(Map<String, Double> data, String period, String tipo) {
            this.data = data;
            this.titleStr = tipo + " - " + period;
            setBackground(Color.WHITE);
            
            colorMap = new HashMap<>();
            sortedKeys = new ArrayList<>(data.keySet());
            sortedKeys.sort((k1, k2) -> Double.compare(data.get(k2), data.get(k1)));
            
            for (int i = 0; i < sortedKeys.size(); i++) {
                colorMap.put(sortedKeys.get(i), chartColors[i % chartColors.length]);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Segoe UI", Font.BOLD, 14));
            int tw = g2d.getFontMetrics().stringWidth(titleStr);
            g2d.drawString(titleStr, (w - tw) / 2, 20);

            if (data.isEmpty() || data.values().stream().mapToDouble(d->d).sum() == 0) {
                g2d.drawString("Sin datos", w/2 - 30, h/2);
                return;
            }

            int topMargin = 30;
            int availableH = h - topMargin;
            int midX = w / 2;

            int diameter = Math.min(midX, availableH) - 40; 
            if(diameter > 220) diameter = 220;
            
            int circleX = (midX - diameter) / 2; 
            int circleY = topMargin + (availableH - diameter) / 2;

            double total = data.values().stream().mapToDouble(d -> d).sum();
            double startAngle = 0;

            for (String key : sortedKeys) {
                double val = data.get(key);
                double arc = (val / total) * 360;
                g2d.setColor(colorMap.get(key));
                g2d.fillArc(circleX, circleY, diameter, diameter, (int)startAngle, (int)Math.ceil(arc));
                startAngle += arc;
            }
            g2d.setColor(new Color(230,230,230));
            g2d.drawOval(circleX, circleY, diameter, diameter);

            // Leyenda
            int rowHeight = 20;
            int legendHeight = sortedKeys.size() * rowHeight;
            int legendStartY = topMargin + (availableH - legendHeight) / 2;
            int legendStartX = midX + 40;
            if (legendStartY < topMargin) legendStartY = topMargin;

            g2d.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            
            for (String key : sortedKeys) {
                double val = data.get(key);
                double pct = (val / total) * 100;
                g2d.setColor(colorMap.get(key));
                g2d.fillRect(legendStartX, legendStartY + 4, 12, 12);
                g2d.setColor(Color.DARK_GRAY);
                String txt = String.format("%s (%.1f%%) : %.2f €", key, pct, val);
                g2d.drawString(txt, legendStartX + 20, legendStartY + 15);
                legendStartY += rowHeight;
            }
        }
    }

    // 3. LINE CHART AVANZADO CON LEYENDA DETALLADA
    private class AdvancedLineChartPanel extends JPanel {
        private final boolean isTotalMode;
        private final List<Double> listIngresos;
        private final List<Double> listGastos;
        private final Map<Integer, Double> mapIngresos;
        private final Map<Integer, Double> mapGastos;
        private final double totalIngresos;
        private final double totalGastos;

        public AdvancedLineChartPanel(boolean isTotalMode,
                                      List<Double> listIngresos, List<Double> listGastos,
                                      Map<Integer, Double> mapIngresos, Map<Integer, Double> mapGastos,
                                      double totalIngresos, double totalGastos) {
            this.isTotalMode = isTotalMode;
            this.listIngresos = listIngresos;
            this.listGastos = listGastos;
            this.mapIngresos = mapIngresos;
            this.mapGastos = mapGastos;
            this.totalIngresos = totalIngresos;
            this.totalGastos = totalGastos;
            setBackground(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int pad = 50;

            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Segoe UI", Font.BOLD, 14));
            String title = isTotalMode ? "Comparativa Anual" : "Evolución por Tiquet";
            int tw = g2d.getFontMetrics().stringWidth(title);
            g2d.drawString(title, (w - tw) / 2, 25);

            g2d.setColor(Color.LIGHT_GRAY);
            g2d.drawLine(pad, h - pad, w - pad, h - pad);
            g2d.drawLine(pad, pad, pad, h - pad);

            // Leyenda Detallada
            drawDetailedLegend(g2d, w, 40);

            if (isTotalMode) {
                drawTotalMode(g2d, w, h, pad);
            } else {
                drawTicketMode(g2d, w, h, pad);
            }
        }

        private void drawDetailedLegend(Graphics2D g2d, int w, int y) {
            double totalVol = totalIngresos + totalGastos;
            if (totalVol == 0) totalVol = 1; 

            double pctIng = (totalIngresos / totalVol) * 100;
            double pctGas = (totalGastos / totalVol) * 100;

            String txtIng = String.format("Ingresos (%.0f%%) : %.2f €", pctIng, totalIngresos);
            String txtGas = String.format("Gastos (%.0f%%) : %.2f €", pctGas, totalGastos);

            g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));
            FontMetrics fm = g2d.getFontMetrics();
            int wIng = fm.stringWidth(txtIng);
            int wGas = fm.stringWidth(txtGas);
            
            // Alinear a la derecha
            int xGas = w - 30 - wGas;
            int xIng = xGas - 30 - wIng;

            // Ingresos
            g2d.setColor(new Color(46, 204, 113));
            g2d.fillRect(xIng - 15, y, 10, 10);
            g2d.setColor(Color.BLACK);
            g2d.drawString(txtIng, xIng, y + 10);

            // Gastos
            g2d.setColor(new Color(231, 76, 60));
            g2d.fillRect(xGas - 15, y, 10, 10);
            g2d.setColor(Color.BLACK);
            g2d.drawString(txtGas, xGas, y + 10);
        }

        private void drawTotalMode(Graphics2D g2d, int w, int h, int pad) {
            double maxY = 0;
            for(double v : mapIngresos.values()) if(v > maxY) maxY = v;
            for(double v : mapGastos.values()) if(v > maxY) maxY = v;
            if(maxY == 0) maxY = 100;

            double yScale = (h - 2.0 * pad) / (maxY * 1.1);
            int xStep = (w - 2 * pad) / 11;

            Point prevIng = null;
            Point prevGas = null;

            for(int i=0; i<12; i++) {
                int x = pad + i * xStep;
                double valI = mapIngresos.getOrDefault(i, 0.0);
                double valG = mapGastos.getOrDefault(i, 0.0);

                int yI = (h - pad) - (int)(valI * yScale);
                int yG = (h - pad) - (int)(valG * yScale);

                g2d.setColor(Color.GRAY);
                g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                g2d.drawString(MONTH_NAMES[i], x - 10, h - pad + 15);

                g2d.setColor(new Color(46, 204, 113));
                if(prevIng != null) { g2d.setStroke(new BasicStroke(2f)); g2d.drawLine(prevIng.x, prevIng.y, x, yI); }
                g2d.fillOval(x-4, yI-4, 8, 8);
                prevIng = new Point(x, yI);

                g2d.setColor(new Color(231, 76, 60));
                if(prevGas != null) { g2d.setStroke(new BasicStroke(2f)); g2d.drawLine(prevGas.x, prevGas.y, x, yG); }
                g2d.fillOval(x-4, yG-4, 8, 8);
                prevGas = new Point(x, yG);
            }
        }

        private void drawTicketMode(Graphics2D g2d, int w, int h, int pad) {
            double maxY = 0;
            if(listIngresos != null) for(double v : listIngresos) if(v > maxY) maxY = v;
            if(listGastos != null) for(double v : listGastos) if(v > maxY) maxY = v;
            if(maxY == 0) maxY = 100;

            double yScale = (h - 2.0 * pad) / (maxY * 1.1);
            int plotWidth = w - 2 * pad;

            if(listIngresos != null && !listIngresos.isEmpty()) {
                g2d.setColor(new Color(46, 204, 113));
                drawNormalizedLine(g2d, listIngresos, pad, h - pad, plotWidth, yScale, true);
            }
            if(listGastos != null && !listGastos.isEmpty()) {
                g2d.setColor(new Color(231, 76, 60));
                drawNormalizedLine(g2d, listGastos, pad, h - pad, plotWidth, yScale, false);
            }
        }

        private void drawNormalizedLine(Graphics2D g2d, List<Double> data, int xStart, int yStart, int width, double yScale, boolean isIngreso) {
            int size = data.size();
            Point prev = null;
            g2d.setFont(new Font("Segoe UI", Font.BOLD, 10));

            for (int i = 0; i < size; i++) {
                double val = data.get(i);
                int x;
                if (size == 1) {
                    int y = yStart - (int)(val * yScale);
                    g2d.setStroke(new BasicStroke(2f));
                    g2d.drawLine(xStart, y, xStart + width, y);
                    g2d.fillOval(xStart + width/2 - 4, y - 4, 8, 8);
                    g2d.drawString(String.format("%.0f", val), xStart + width/2 - 10, isIngreso ? y - 8 : y + 18);
                    return;
                } else {
                    double percent = (double)i / (size - 1);
                    x = xStart + (int)(percent * width);
                }
                int y = yStart - (int)(val * yScale);

                if (prev != null) {
                    g2d.setStroke(new BasicStroke(2f));
                    g2d.drawLine(prev.x, prev.y, x, y);
                }
                g2d.fillOval(x - 4, y - 4, 8, 8);
                String sVal = String.format("%.0f", val);
                int txtW = g2d.getFontMetrics().stringWidth(sVal);
                if (i == size - 1) x -= txtW / 2; 
                g2d.drawString(sVal, x - txtW/2, isIngreso ? y - 8 : y + 18);
                prev = new Point(x, y);
            }
        }
    }

    // 4. CHART MIEMBROS (HORIZONTAL)
    private class MemberChartPanel extends JPanel {
        private final Map<String, Double> userData;
        private final List<String> sortedUsers;

        public MemberChartPanel(Map<String, Double> userData) {
            this.userData = userData;
            setBackground(Color.WHITE);
            
            sortedUsers = new ArrayList<>(userData.keySet());
            // Ordenar de mayor a menor saldo
            sortedUsers.sort((u1, u2) -> Double.compare(userData.get(u2), userData.get(u1)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int topMargin = 35;
            
            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Segoe UI", Font.BOLD, 14));
            String title = "Aportación por Miembro";
            int tw = g2d.getFontMetrics().stringWidth(title);
            g2d.drawString(title, (w - tw) / 2, 20);

            if (userData.isEmpty()) {
                g2d.drawString("Sin datos de miembros", w/2 - 60, h/2);
                return;
            }

            // Calcular el total positivo para porcentajes de barras
            double totalPositive = userData.values().stream().filter(v -> v > 0).mapToDouble(d -> d).sum();
            if (totalPositive == 0) totalPositive = 1;

            // Calcular el máximo para escalar las barras
            double maxVal = userData.values().stream().mapToDouble(d -> d).max().orElse(1.0);
            if (maxVal <= 0) maxVal = 100;

            int infoWidth = 280; // Espacio para texto a la izquierda
            int barAreaWidth = w - infoWidth - 50;
            int startY = topMargin + 10;
            int rowHeight = 30;

            g2d.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            for (int i = 0; i < sortedUsers.size(); i++) {
                String user = sortedUsers.get(i);
                double val = userData.get(user);
                int y = startY + i * rowHeight;

                // 1. TEXTO INFO (Izquierda)
                // Color basado en positivo/negativo
                if (val >= 0) {
                    g2d.setColor(new Color(0, 150, 0)); // Verde oscuro
                } else {
                    g2d.setColor(Color.RED);
                }

                // Calcular % relativo al total positivo (para contexto)
                // Nota: Si es negativo, el % no aplica a la barra, pero mostramos info.
                double pct = (val > 0) ? (val / totalPositive * 100) : 0.0;
                
                String valStr = String.format("%.2f €", val);
                if (val < 0) valStr = "(-) " + String.format("%.2f €", Math.abs(val));
                
                String pctStr = (val >= 0) ? String.format("(%.1f%%)", pct) : "";
                String label = String.format("%s %s : %s", user, pctStr, valStr);

                g2d.drawString(label, 20, y + 15);

                // 2. BARRA (Derecha) - Solo si positivo
                if (val > 0) {
                    int barWidth = (int) ((val / maxVal) * barAreaWidth);
                    // Usar color fijo por índice
                    g2d.setColor(chartColors[i % chartColors.length]);
                    g2d.fillRect(infoWidth, y, barWidth, 20);
                    
                    // Borde barra
                    g2d.setColor(Color.GRAY);
                    g2d.drawRect(infoWidth, y, barWidth, 20);
                }
            }
            
            // Línea divisoria vertical
            g2d.setColor(Color.LIGHT_GRAY);
            g2d.drawLine(infoWidth - 10, topMargin, infoWidth - 10, h - 10);
        }
    }
}