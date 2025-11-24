package com.moneylink;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.*;
import java.net.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;
import org.json.*;

public class Goals extends JFrame {

    private String token;
    private JPanel goalsContainer;
    private List<GoalModel> activeGoals = new ArrayList<>();
    private JSONArray salasDisponibles;

    // --- ARCHIVO DE PERSISTENCIA LOCAL ---
    private static final String GOALS_FILE = "goals_data.json";

    // --- PALETA DE COLORES ---
    private final Color BG_COLOR = new Color(0, 204, 204);
    private final Color TITLE_YELLOW = new Color(228, 228, 106);
    private final Color CARD_BG = Color.WHITE;
    private final Color TEXT_DARK = new Color(50, 50, 50);
    private final Color ACCENT_GREEN = new Color(46, 204, 113);
    private final Color ACCENT_RED = new Color(231, 76, 60);
    private final Color ALERT_BG = new Color(255, 245, 230);
    private final Color ALERT_BORDER = new Color(255, 150, 50);
    private final Color BTN_BACK_RED = new Color(255, 204, 204);

    private static class DateWrapper {
        private LocalDate date;
        public DateWrapper(LocalDate d) { this.date = d; }
        public LocalDate getDate() { return date; }
        public void plusMonth() { this.date = this.date.plusMonths(1); }
        public void minusMonth() { this.date = this.date.minusMonths(1); }
    }

    public Goals(String token) {
        this.token = token;
        setTitle("Objetivos");
        setSize(500, 600);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_COLOR);
        setLayout(new BorderLayout());

        loadGoalsFromLocalFile();
        loadSalasFromApi();
        initUI();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveGoalsToLocalFile();
                dispose();
            }
        });

        refreshGoals();
    }

    private void initUI() {
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        topPanel.setOpaque(false);
        topPanel.setBorder(new EmptyBorder(10, 0, 5, 0));
        JLabel titleLabel = new JLabel("Objetivos");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        titleLabel.setForeground(TITLE_YELLOW);
        topPanel.add(titleLabel);
        add(topPanel, BorderLayout.NORTH);

        JPanel centerWrapper = new JPanel();
        centerWrapper.setLayout(new BoxLayout(centerWrapper, BoxLayout.Y_AXIS));
        centerWrapper.setOpaque(false);
        centerWrapper.setBorder(new EmptyBorder(0, 15, 0, 15));

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnPanel.setOpaque(false);
        btnPanel.setBorder(new EmptyBorder(0, 0, 0, 0));

        JButton newGoalBtn = new JButton("+ Nuevo Objetivo");
        styleRoundButton(newGoalBtn, Color.WHITE, new Color(0, 153, 153));
        newGoalBtn.setPreferredSize(new Dimension(170, 35));
        newGoalBtn.addActionListener(e -> showCreateDialog(null));
        btnPanel.add(newGoalBtn);

        goalsContainer = new JPanel();
        goalsContainer.setLayout(new BoxLayout(goalsContainer, BoxLayout.Y_AXIS));
        goalsContainer.setOpaque(false);

        JScrollPane scroll = new JScrollPane(goalsContainer);
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        scroll.setBorder(null);

        centerWrapper.add(btnPanel);
        centerWrapper.add(Box.createVerticalStrut(10));
        centerWrapper.add(scroll);
        add(centerWrapper, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(new EmptyBorder(10, 0, 20, 0));
        JButton backBtn = new JButton("Atrás");
        styleRoundButton(backBtn, BTN_BACK_RED, TEXT_DARK);
        backBtn.setPreferredSize(new Dimension(100, 35));
        backBtn.addActionListener(e -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING)));
        bottomPanel.add(backBtn);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void addGoal(GoalModel goal) {
        activeGoals.add(goal);
        refreshGoals();
        saveGoalsToLocalFile();
    }

    private void refreshGoals() {
        goalsContainer.removeAll();

        if (activeGoals.isEmpty()) {
            JPanel emptyPanel = new JPanel();
            emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
            emptyPanel.setOpaque(false);

            JLabel l1 = new JLabel("¡Tu dinero está aburrido!");
            l1.setFont(new Font("Segoe UI", Font.BOLD, 20));
            l1.setForeground(Color.WHITE);
            l1.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel l2 = new JLabel("Proponte algo épico ahora mismo.");
            l2.setFont(new Font("Segoe UI", Font.ITALIC, 14));
            l2.setForeground(TITLE_YELLOW);
            l2.setAlignmentX(Component.CENTER_ALIGNMENT);

            emptyPanel.add(Box.createVerticalGlue());
            emptyPanel.add(l1);
            emptyPanel.add(Box.createVerticalStrut(10));
            emptyPanel.add(l2);
            emptyPanel.add(Box.createVerticalGlue());

            goalsContainer.add(emptyPanel);
        } else {
            for(GoalModel g : activeGoals) {
                fetchRoomData(g);
                goalsContainer.add(new GoalCardPanel(g));
                goalsContainer.add(Box.createVerticalStrut(15));
            }
        }
        goalsContainer.revalidate();
        goalsContainer.repaint();
    }

    // ===================================================================
    // PERSISTENCIA LOCAL DE OBJETIVOS
    // ===================================================================

    private void saveGoalsToLocalFile() {
        JSONArray goalsArray = new JSONArray();
        try {
            for (GoalModel g : activeGoals) {
                JSONObject goalJson = new JSONObject();
                goalJson.put("salaId", g.salaId);
                goalJson.put("salaName", g.salaName);
                goalJson.put("name", g.name);
                goalJson.put("target", g.target);
                goalJson.put("date", g.date.format(DateTimeFormatter.ISO_LOCAL_DATE));
                goalsArray.put(goalJson);
            }

            FileWriter file = new FileWriter(GOALS_FILE);
            file.write(goalsArray.toString(2));
            file.flush();
            file.close();
        } catch (IOException e) {
            System.err.println("Error al guardar objetivos: " + e.getMessage());
        }
    }

    private void loadGoalsFromLocalFile() {
        activeGoals.clear();
        try {
            File file = new File(GOALS_FILE);
            if (!file.exists() || file.length() == 0) {
                return;
            }

            String content = new String(java.nio.file.Files.readAllBytes(file.toPath()));

            JSONArray goalsArray = new JSONArray(content);
            for (int i = 0; i < goalsArray.length(); i++) {
                JSONObject goalJson = goalsArray.getJSONObject(i);

                int salaId = goalJson.getInt("salaId");
                String salaName = goalJson.getString("salaName");
                String name = goalJson.getString("name");
                double target = goalJson.getDouble("target");

                LocalDate date = LocalDate.parse(goalJson.getString("date"), DateTimeFormatter.ISO_LOCAL_DATE);

                activeGoals.add(new GoalModel(salaId, salaName, name, target, date));
            }
        } catch (Exception e) {
            System.err.println("Error al cargar objetivos: " + e.getMessage());
        }
    }


    // ===================================================================
    // LÓGICA DE API 
    // ===================================================================

    private void loadSalasFromApi() {
        Thread apiThread = new Thread(() -> {
            try {
                URL url = new URL("https://ioc.ferter.es/api/salas/me");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestMethod("GET");

                if (conn.getResponseCode() == 200) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null) sb.append(line);
                    in.close();

                    JSONObject json = new JSONObject(sb.toString());
                    if (json.getInt("status") == 1) {
                        SwingUtilities.invokeLater(() -> {
                            salasDisponibles = json.getJSONArray("salas");
                        });
                    }
                } else {
                    System.err.println("API Error: Response Code " + conn.getResponseCode());
                }
            } catch (Exception e) {
                System.err.println("API Connection Error (loadSalasFromApi): " + e.getMessage());
            }
        });
        apiThread.start();
        try { apiThread.join(1000); } catch (InterruptedException e) {}
    }

    private void fetchRoomData(GoalModel g) {
        try {
            URL url = new URL("https://ioc.ferter.es/api/salas/" + g.salaId + "/0");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestMethod("GET");
            if (conn.getResponseCode() == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = in.readLine()) != null) sb.append(line);
                in.close();
                JSONObject json = new JSONObject(sb.toString());

                if(json.has("sala")) {
                    JSONObject s = json.getJSONObject("sala");
                    g.current = s.optDouble("balance", 0.0);
                    JSONArray tiquets = s.optJSONArray("tiquets");
                    g.members.clear();
                    if(tiquets != null) {
                        for(int i=0; i<tiquets.length(); i++) {
                            JSONObject t = tiquets.getJSONObject(i);
                            if(t.optBoolean("es_ingreso", true)) {
                                g.members.merge(t.optString("user_name", "User"), t.optDouble("amount", 0), Double::sum);
                            }
                        }
                    }
                }
            }
        } catch(Exception e) {
              System.err.println("API Error (fetchRoomData): " + e.getMessage());
        }
    }


    // ===================================================================
    // DIÁLOGO DE CALENDARIO
    // ===================================================================
    private void showCalendarDialog(JDialog parentDialog, LocalDate initialDate, JTextField displayField) {
        JDialog calendarDialog = new JDialog(parentDialog, "Seleccionar Fecha", true);
        calendarDialog.setSize(300, 300);
        calendarDialog.setResizable(false);
        calendarDialog.setLocationRelativeTo(parentDialog);
        calendarDialog.setLayout(new BorderLayout());

        final LocalDate today = LocalDate.now();
        final DateTimeFormatter monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", new Locale("es"));

        final DateWrapper currentMonth = new DateWrapper(initialDate != null ? initialDate : today.plusDays(1));

        JPanel headerPanel = new JPanel(new BorderLayout());
        JLabel monthYearLabel = new JLabel("", SwingConstants.CENTER);
        JButton prevButton = new JButton("<<");
        JButton nextButton = new JButton(">>");
        headerPanel.add(prevButton, BorderLayout.WEST);
        headerPanel.add(monthYearLabel, BorderLayout.CENTER);
        headerPanel.add(nextButton, BorderLayout.EAST);
        calendarDialog.add(headerPanel, BorderLayout.NORTH);

        JPanel gridPanel = new JPanel(new GridLayout(0, 7));
        calendarDialog.add(gridPanel, BorderLayout.CENTER);

        Runnable renderCalendar = new Runnable() {
            @Override
            public void run() {
                gridPanel.removeAll();
                LocalDate dateToRender = currentMonth.getDate();
                monthYearLabel.setText(dateToRender.format(monthYearFormatter).toUpperCase());

                String[] days = {"Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"};
                for (String day : days) {
                    JLabel dayLabel = new JLabel(day, SwingConstants.CENTER);
                    dayLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
                    gridPanel.add(dayLabel);
                }

                LocalDate firstOfMonth = dateToRender.withDayOfMonth(1);
                int startDayOfWeek = firstOfMonth.getDayOfWeek().getValue() - 1;

                for (int i = 0; i < startDayOfWeek; i++) {
                    gridPanel.add(new JLabel(""));
                }

                LocalDate tempDate = firstOfMonth;
                while (tempDate.getMonth() == dateToRender.getMonth()) {
                    JButton dayButton = new JButton(String.valueOf(tempDate.getDayOfMonth()));
                    dayButton.setMargin(new Insets(2, 2, 2, 2));
                    dayButton.setFont(new Font("Segoe UI", Font.PLAIN, 12));

                    final LocalDate finalDate = tempDate;

                    if (finalDate.isBefore(today.plusDays(1))) {
                        dayButton.setEnabled(false);
                        dayButton.setBackground(new Color(240, 240, 240));
                        dayButton.setForeground(Color.GRAY);
                    } else {
                        dayButton.setBackground(Color.WHITE);
                        dayButton.setForeground(TEXT_DARK);
                        dayButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

                        dayButton.addActionListener(e -> {
                            displayField.setText(finalDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                            calendarDialog.dispose();
                        });
                    }
                    gridPanel.add(dayButton);
                    tempDate = tempDate.plusDays(1);
                }
                gridPanel.revalidate();
                gridPanel.repaint();
            }
        };

        prevButton.addActionListener(e -> {
            currentMonth.minusMonth();
            renderCalendar.run();
        });
        nextButton.addActionListener(e -> {
            currentMonth.plusMonth();
            renderCalendar.run();
        });

        renderCalendar.run();
        calendarDialog.setVisible(true);
    }

    // ===================================================================
    // DIÁLOGO CREAR / EDITAR
    // ===================================================================
    private void showCreateDialog(GoalModel goalToEdit) {
        boolean isEdit = (goalToEdit != null);

        if (!isEdit && (salasDisponibles == null || salasDisponibles.length() == 0)) {
            JOptionPane.showMessageDialog(this, "No se pudieron cargar las salas. Revisa tu conexión y token.");
            return;
        }

        JDialog dialog = new JDialog(this, isEdit ? "Editar Objetivo" : "Nuevo Objetivo", true);
        dialog.setUndecorated(true);
        dialog.setSize(350, 400);
        dialog.setLocationRelativeTo(this);
        dialog.getRootPane().setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_COLOR);
        panel.setBorder(new EmptyBorder(20, 30, 20, 30));

        JLabel lTitle = new JLabel(isEdit ? "Editar Objetivo" : "Crear Objetivo");
        lTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lTitle.setForeground(TITLE_YELLOW);
        lTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JComboBox<String> cmbSalas = new JComboBox<>();

        if (!isEdit) {
            styleComboBox(cmbSalas);
            try {
                for(int i=0; i<salasDisponibles.length(); i++) cmbSalas.addItem(salasDisponibles.getJSONObject(i).getString("sala_name"));
            } catch(Exception e){}
        }

        JTextField txtMotivo = createEditableStyledTextField();
        JTextField txtCantidad = createEditableStyledTextField();

        LocalDate initialDate;
        if (isEdit) {
            initialDate = goalToEdit.date;
        } else {
            initialDate = LocalDate.now().plusMonths(0);
        }

        JTextField txtFechaDisplay = createEditableStyledTextField();
        txtFechaDisplay.setEditable(false);
        txtFechaDisplay.setText(initialDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

        JPanel datePanel = new JPanel(new BorderLayout(5, 0));
        datePanel.setOpaque(false);
        JButton btnCalendar = new JButton(" + ");
        styleActionButton(btnCalendar, BTN_BACK_RED, TEXT_DARK, 40, 30);
        btnCalendar.setFont(new Font("Segoe UI", Font.BOLD, 16));

        btnCalendar.addActionListener(e -> showCalendarDialog(dialog, parseDate(txtFechaDisplay.getText()), txtFechaDisplay));

        datePanel.add(txtFechaDisplay, BorderLayout.CENTER);
        datePanel.add(btnCalendar, BorderLayout.EAST);
        datePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        if (isEdit) {
            txtMotivo.setText(goalToEdit.name);
            txtCantidad.setText(String.valueOf(goalToEdit.target));
        }

        JPanel actionButtonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        actionButtonsPanel.setOpaque(false);

        JButton btnSave = new JButton(isEdit ? "GUARDAR" : "CREAR");
        styleRoundButton(btnSave, Color.WHITE, new Color(0, 100, 100));
        btnSave.setPreferredSize(new Dimension(120, 35));

        JButton btnCancel = new JButton("CANCELAR");
        styleRoundButton(btnCancel, ACCENT_RED, Color.WHITE);
        btnCancel.setPreferredSize(new Dimension(120, 35));

        actionButtonsPanel.add(btnSave);
        actionButtonsPanel.add(btnCancel);

        // --- CONSTRUCCIÓN DEL PANEL ---
        panel.add(lTitle);
        panel.add(Box.createVerticalStrut(30));

        if (!isEdit) {
            panel.add(createLabel("Sala:")); panel.add(cmbSalas);
            panel.add(Box.createVerticalStrut(15));
        }

        panel.add(createLabel("Motivo:")); panel.add(txtMotivo);
        panel.add(Box.createVerticalStrut(15));
        panel.add(createLabel("Cantidad (€):")); panel.add(txtCantidad);
        panel.add(Box.createVerticalStrut(15));
        panel.add(createLabel("Fecha Límite:")); panel.add(datePanel);

        panel.add(Box.createVerticalStrut(30));
        panel.add(actionButtonsPanel);

        btnCancel.addActionListener(e -> dialog.dispose());
        btnSave.addActionListener(e -> {
            try {
                double cant = Double.parseDouble(txtCantidad.getText());
                LocalDate localDate = parseDate(txtFechaDisplay.getText());

                if (localDate == null || localDate.isBefore(LocalDate.now())) {
                    JOptionPane.showMessageDialog(dialog, "Selecciona una fecha válida posterior a hoy.");
                    return;
                }

                String dateStr = localDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

                if (isEdit) {
                    goalToEdit.name = txtMotivo.getText();
                    goalToEdit.target = cant;
                    goalToEdit.dateStr = dateStr;
                    goalToEdit.date = localDate;

                    saveGoalsToLocalFile();
                    refreshGoals();
                } else {
                    if (cmbSalas.getSelectedIndex() == -1) {
                            JOptionPane.showMessageDialog(dialog, "Selecciona una sala.");
                            return;
                    }
                    int idx = cmbSalas.getSelectedIndex();
                    int sId = salasDisponibles.getJSONObject(idx).getInt("sala_id");
                    String sName = salasDisponibles.getJSONObject(idx).getString("sala_name");

                    addGoal(new GoalModel(sId, sName, txtMotivo.getText(), cant, localDate));
                }
                dialog.dispose();
            } catch(Exception ex) { JOptionPane.showMessageDialog(dialog, "Revisa la cantidad (debe ser un número válido) y el motivo."); }
        });

        dialog.add(panel);
        dialog.setVisible(true);
    }

    // --- HELPERS Y ESTILOS ---

    private LocalDate parseDate(String dateStr) {
        try {
            return LocalDate.parse(dateStr, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (Exception e) {
            return null;
        }
    }

    private void styleActionButton(JButton b, Color bg, Color fg, int width, int height) {
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setBorder(new LineBorder(bg.darker(), 1, false));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(width, height));
    }

    private void styleRoundButton(JButton b, Color bg, Color fg) {
        b.setBackground(bg); b.setForeground(fg); b.setFocusPainted(false);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBorder(new LineBorder(bg.darker(), 1, false));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private JLabel createLabel(String t) { JLabel l = new JLabel(t); l.setForeground(Color.WHITE); l.setAlignmentX(Component.LEFT_ALIGNMENT); return l; }

    // Campo de texto editable
    private JTextField createEditableStyledTextField() {
        JTextField t = new JTextField(); t.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        t.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0,0,1,0, TEXT_DARK), new EmptyBorder(0,5,0,5)));
        t.setBackground(Color.WHITE); t.setForeground(TEXT_DARK); t.setCaretColor(TEXT_DARK);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 14)); return t;
    }

    private void styleComboBox(JComboBox<String> b) { b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30)); b.setBackground(Color.WHITE); }

 

    class GoalModel {
        int salaId; String salaName; String name; double target; double current; String dateStr; LocalDate date;
        Map<String, Double> members = new HashMap<>();
        public GoalModel(int sid, String sn, String n, double t, LocalDate d) {
            this.salaId = sid; this.salaName = sn; this.name = n; this.target = t;
            this.date = d;
            this.dateStr = d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            this.current = 0.0;
        }
    }

    private class GoalCardPanel extends JPanel {
        private GoalModel g;
        public GoalCardPanel(GoalModel g) {
            this.g = g;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(10, 15, 10, 15));
            setMaximumSize(new Dimension(440, 400));

            add(createHeader());
            add(Box.createVerticalStrut(5));
            add(new GradientGaugePanel(g.current, g.target));
            add(createAlertPanel());
            add(Box.createVerticalStrut(5));
            add(createFooter());
        }

        private JPanel createHeader() {
            JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false);
            JPanel titleP = new JPanel(new GridLayout(2,1)); titleP.setOpaque(false);
            JLabel lName = new JLabel(g.name); lName.setFont(new Font("Segoe UI", Font.BOLD, 20)); lName.setForeground(TEXT_DARK);
            JLabel lSala = new JLabel(g.salaName.toUpperCase()); lSala.setFont(new Font("Segoe UI", Font.BOLD, 11)); lSala.setForeground(Color.GRAY);
            titleP.add(lName); titleP.add(lSala);

            JPanel actionsP = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0)); actionsP.setOpaque(false);

            JButton btnEdit = new JButton("Editar");
            styleActionButton(btnEdit, BTN_BACK_RED, TEXT_DARK, 60, 30);
            btnEdit.addActionListener(e -> showCreateDialog(g));

            JButton btnDel = new JButton("Borrar");
            styleActionButton(btnDel, BTN_BACK_RED, TEXT_DARK, 60, 30);
            btnDel.addActionListener(e -> {
                int r = JOptionPane.showConfirmDialog(Goals.this, "¿Borrar " + g.name + "?", "Confirmar", JOptionPane.YES_NO_OPTION);
                if(r == JOptionPane.YES_OPTION) {
                    activeGoals.remove(g);
                    saveGoalsToLocalFile();
                    refreshGoals();
                }
            });

            actionsP.add(btnEdit); actionsP.add(btnDel);
            p.add(titleP, BorderLayout.CENTER);
            p.add(actionsP, BorderLayout.EAST);
            return p;
        }

        // Panel de alerta: Mensaje de ánimo si faltan 7 días o menos. 
        private JPanel createAlertPanel() {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), g.date);
            JPanel p = new JPanel(new BorderLayout());
            p.setOpaque(false);

            if (days <= 7 && days >= 0) {
                double missing = g.target - g.current;
                if (missing < 0) missing = 0;
                double pctMissing = (missing / g.target);

                JLabel alertLbl = new JLabel();
                alertLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                alertLbl.setHorizontalAlignment(SwingConstants.CENTER);

                JPanel bubble = new JPanel(new FlowLayout(FlowLayout.CENTER));
                bubble.setBackground(ALERT_BG);
                bubble.setBorder(BorderFactory.createLineBorder(ALERT_BORDER, 1, true));

                if (pctMissing < 0.10) {
                    alertLbl.setText("<html><center>¡Vamos, es el sprint final! Solo te faltan <b>" + String.format("%.0f€", missing) + "</b><br>y tienes " + days + " días.</center></html>");
                    alertLbl.setForeground(new Color(200, 100, 0));
                } else {
                    alertLbl.setText("<html><center>¡Corre! Quedan " + days + " días y faltan <b>" + String.format("%.0f€", missing) + "</b>.<br>¡Aporta ahora!</center></html>");
                    alertLbl.setForeground(Color.RED);
                }
                bubble.add(alertLbl);
                p.add(bubble, BorderLayout.CENTER);
                p.setBorder(new EmptyBorder(5, 0, 5, 0));
            }
            return p;
        }

        // Pie de página: Días restantes y botón "+ Info".
        private JPanel createFooter() {
            JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false);
            long days = ChronoUnit.DAYS.between(LocalDate.now(), g.date);

            JLabel lDays;
            if (days < 0) {
                lDays = new JLabel("Finalizado");
                lDays.setForeground(Color.GRAY);
            } else {
                lDays = new JLabel(days + " días restantes");
                lDays.setForeground(days<30 ? ACCENT_RED : Color.GRAY);
            }
            lDays.setFont(new Font("Segoe UI", Font.BOLD, 12));

            JButton infoBtn = new JButton("+ Info");
            styleActionButton(infoBtn, BTN_BACK_RED, TEXT_DARK, 80, 25);
            infoBtn.addActionListener(e -> showDetailsDialog(g));

            p.add(lDays, BorderLayout.WEST);
            p.add(infoBtn, BorderLayout.EAST);
            return p;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(CARD_BG);
            g2d.fillRect(0, 0, getWidth(), getHeight());
            g2d.setColor(new Color(220, 220, 220));
            g2d.drawRect(0, 0, getWidth()-1, getHeight()-1);
        }
    }

    private class GradientGaugePanel extends JPanel {
        private double current, target;
        public GradientGaugePanel(double c, double t) { this.current = c; this.target = t; setPreferredSize(new Dimension(200, 140)); setOpaque(false); }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int diam = 160; int x = (w-diam)/2; int y = 10;

            g2d.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // Fondo del medidor (gris)
            g2d.setColor(new Color(235, 235, 235));
            g2d.drawArc(x, y, diam, diam, 200, -220);

            // Se dibuja el progreso si el balance es >= 0
            if (current >= 0) {
                LinearGradientPaint gradient = new LinearGradientPaint(new Point2D.Float(x, y), new Point2D.Float(x + diam, y),
                    new float[]{0f, 0.5f, 1f}, new Color[]{ACCENT_RED, Color.YELLOW, ACCENT_GREEN});
                g2d.setPaint(gradient);

                double pct = current/target; if(pct>1) pct=1;
                int angle = (int)(220 * pct);
                g2d.drawArc(x, y, diam, diam, 200, -angle);
            }


            String pctTxt = String.format("%.0f%%", current < 0 ? 0 : current/target*100);
            g2d.setColor(TEXT_DARK); g2d.setFont(new Font("Segoe UI", Font.BOLD, 28));
            FontMetrics fm = g2d.getFontMetrics();
            g2d.drawString(pctTxt, w/2 - fm.stringWidth(pctTxt)/2, y + diam/2);

            String amt = String.format("%.0f / %.0f €", current, target);
            g2d.setColor(Color.GRAY); g2d.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            fm = g2d.getFontMetrics();
            g2d.drawString(amt, w/2 - fm.stringWidth(amt)/2, y + diam/2 + 35);
        }
    }

    // Gráfica de Semi-Donut para la contribución de cada miembro
    private class DonutChartPanel extends JPanel {
        private Map<String, Double> mems; private double total;
        // Paleta de colores para los segmentos
        private final Color[] cols = { new Color(255, 99, 132), new Color(54, 162, 235), new Color(255, 206, 86), new Color(75, 192, 192), new Color(153, 102, 255), new Color(255, 159, 64) };

        public DonutChartPanel(Map<String, Double> m, double t) {
            this.mems = m;
            this.total = t;
            setPreferredSize(new Dimension(300, 120)); // Tamaño ajustado para la semi-donut
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int size = 180;
            int x = (getWidth() - size) / 2;
            int y = 5;
            int currentAngle = 180; // Empezamos desde la izquierda (180 grados)

            // Dibuja el fondo del semi-donut
            g2d.setStroke(new BasicStroke(25, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g2d.setColor(new Color(235, 235, 235));
            g2d.drawArc(x, y, size, size, 0, 180);

            if (total > 0) {
                int i = 0;
                // Ordenamos y dibujamos los segmentos. El arco debe dibujarse en sentido horario (ángulo negativo)
                for (Double value : mems.entrySet().stream().sorted(Map.Entry.comparingByValue(Comparator.reverseOrder())).map(Map.Entry::getValue).toList()) {
                    double percentage = value / total;
                    int arcAngle = (int) (percentage * 180); // Solo 180 grados (semi-círculo)

                    g2d.setColor(cols[i % cols.length]);
                    // drawArc toma el ángulo de inicio y la extensión (en negativo para sentido horario)
                    g2d.drawArc(x, y, size, size, currentAngle, -arcAngle);

                    currentAngle -= arcAngle; // Movemos el punto de inicio
                    i++;
                }
            }
        }
    }

    //Desglose de contribución por miembro
    private class DetailedMemberGraph extends JPanel {
        private Map<String, Double> mems; private double total;
        private final Color[] cols = { new Color(255, 99, 132), new Color(54, 162, 235), new Color(255, 206, 86), new Color(75, 192, 192), new Color(153, 102, 255), new Color(255, 159, 64) };
        public DetailedMemberGraph(Map<String, Double> m, double t) { this.mems = m; this.total = t; setOpaque(false); }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int y = 0; int i = 0;

            // Ordenamos los miembros por contribución para que coincida con la gráfica
            List<Map.Entry<String, Double>> sortedMembers = mems.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .toList();

            for(Map.Entry<String, Double> e : sortedMembers) {
                double v = e.getValue();
                double pct = total > 0 ? v/total : 0;

                g2d.setColor(cols[i % cols.length]);
                g2d.fillRect(5, y + 5, 10, 10); 

                g2d.setColor(TEXT_DARK);
                g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));

                // Nombre del miembro, porcentaje y total
                String info = String.format("%s: %.0f%% (%.2f €)", e.getKey(), pct*100, v);
                g2d.drawString(info, 25, y + 14);

                y += 25; i++;
            }
        }
        @Override public Dimension getPreferredSize() { return new Dimension(400, mems.size() * 25 + 10); }
    }

    // ===================================================================
    // DIÁLOGO DETALLES (+ INFO)
    // ===================================================================
    private void showDetailsDialog(GoalModel g) {
        JDialog d = new JDialog(this, "Detalles del Objetivo", true);
        d.setSize(500, 650); 
        d.setLocationRelativeTo(this);
        d.getContentPane().setBackground(Color.WHITE);
        d.setLayout(new BorderLayout());

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(20, 20, 20, 20));
        content.setBackground(Color.WHITE);

        long days = ChronoUnit.DAYS.between(LocalDate.now(), g.date);
        double needed = g.target - g.current;
        if(needed < 0) needed = 0;

        // Evitamos división por cero si la meta ya pasó
        long effectiveDays = days <= 0 ? 1 : days;
        double daily = needed / effectiveDays;
        // Dividimos entre (effectiveDays / 30.0) para obtener la aportación mensual
        double monthly = needed / (effectiveDays / 30.0);

        // --- TÍTULO Y META ---
        JLabel lTitle = new JLabel("<html><b style='font-size:18px;'>"+g.name+"</b></html>");
        lTitle.setForeground(TEXT_DARK); lTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lSalaInfo = new JLabel("Sala: " + g.salaName);
        lSalaInfo.setFont(new Font("Segoe UI", Font.ITALIC, 12)); lSalaInfo.setForeground(Color.GRAY);
        lSalaInfo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lTarget = new JLabel(String.format("Meta Total: %.2f € | Fecha límite: %s", g.target, g.dateStr));
        lTarget.setFont(new Font("Segoe UI", Font.BOLD, 14)); lTarget.setForeground(ACCENT_GREEN.darker());
        lTarget.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(lTitle);
        content.add(lSalaInfo);
        content.add(Box.createVerticalStrut(10));
        content.add(lTarget);
        content.add(Box.createVerticalStrut(15));

        // --- PLAN DE AHORRO ---
        JPanel recPanel = new JPanel();
        recPanel.setLayout(new BoxLayout(recPanel, BoxLayout.Y_AXIS));
        recPanel.setBackground(new Color(240, 255, 245));
        recPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ACCENT_GREEN, 1),
            new EmptyBorder(15, 15, 15, 15)
        ));
        recPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lRecTitle = new JLabel("PLAN DE AHORRO RECOMENDADO");
        lRecTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lRecTitle.setForeground(new Color(0, 100, 50));
        lRecTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lNeeded = new JLabel(String.format("Falta por ahorrar: %.2f €", needed));
        lNeeded.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lNeeded.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lDaily = new JLabel(String.format("Aportación diaria para lograrlo: %.2f €", daily));
        JLabel lMonthly = new JLabel(String.format("Aportación mensual para lograrlo: %.2f €", monthly));
        lDaily.setAlignmentX(Component.CENTER_ALIGNMENT);
        lMonthly.setAlignmentX(Component.CENTER_ALIGNMENT);
        lDaily.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lMonthly.setFont(new Font("Segoe UI", Font.PLAIN, 12));


        recPanel.add(lRecTitle);
        recPanel.add(Box.createVerticalStrut(10));
        recPanel.add(lNeeded);
        recPanel.add(Box.createVerticalStrut(5));
        recPanel.add(lDaily);
        recPanel.add(lMonthly);
        content.add(recPanel);
        content.add(Box.createVerticalStrut(20));

        // --- CONSEJOS DE AHORRO ---
        JLabel lAdviceTitle = new JLabel("Consejos para Acelerar tu Meta");
        lAdviceTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lAdviceTitle.setForeground(TEXT_DARK);
        lAdviceTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        String consejos = "<html><ul>" +
                             "<li><b>Automatiza</b>: Programa transferencias automáticas a esta sala.</li>" +
                             "<li><b>Extra</b>: Destina ingresos inesperados (bonos, reembolsos) al objetivo.</li>" +
                             "<li><b>Micro-Ahorro</b>: Redondea tus gastos y transfiere la diferencia.</li>" +
                             "</ul></html>";
        JLabel lAdvice = new JLabel(consejos);
        lAdvice.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lAdvice.setBorder(new EmptyBorder(5, 10, 0, 0));

        content.add(lAdviceTitle);
        content.add(lAdvice);
        content.add(Box.createVerticalStrut(20));

        // --- GRÁFICA DE CONTRIBUCIÓN POR MIEMBRO ---
        if (g.members.size() > 1 && g.current > 0) {
            JLabel lContribTitle = new JLabel("🤝 Contribución de Ahorros");
            lContribTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
            lContribTitle.setForeground(TEXT_DARK);
            lContribTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            content.add(lContribTitle);
            content.add(Box.createVerticalStrut(10));

            content.add(new DonutChartPanel(g.members, g.current));
            content.add(Box.createVerticalStrut(5));

            DetailedMemberGraph graph = new DetailedMemberGraph(g.members, g.current);
            content.add(graph);
            content.add(Box.createVerticalStrut(20));
        } else if (g.members.size() <= 1 && g.current > 0) {
              JLabel lSingleMember = new JLabel("Solo hay un contribuyente. No se requiere desglose.");
              lSingleMember.setFont(new Font("Segoe UI", Font.ITALIC, 12));
              lSingleMember.setForeground(Color.GRAY);
              lSingleMember.setAlignmentX(Component.CENTER_ALIGNMENT);
              content.add(lSingleMember);
              content.add(Box.createVerticalStrut(20));
        } else {
              JLabel lNoContrib = new JLabel("Aún no hay contribuciones registradas en esta sala.");
              lNoContrib.setFont(new Font("Segoe UI", Font.ITALIC, 12));
              lNoContrib.setForeground(Color.GRAY);
              lNoContrib.setAlignmentX(Component.CENTER_ALIGNMENT);
              content.add(lNoContrib);
              content.add(Box.createVerticalStrut(20));
        }

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        d.add(scroll, BorderLayout.CENTER);

        // --- BOTÓN DE ATRÁS ---
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bottomPanel.setBackground(Color.WHITE);
        bottomPanel.setBorder(new EmptyBorder(10, 0, 10, 0));
        JButton backBtn = new JButton("Atrás");
        styleRoundButton(backBtn, BTN_BACK_RED, TEXT_DARK);
        backBtn.setPreferredSize(new Dimension(100, 35));
        backBtn.addActionListener(e -> d.dispose());
        bottomPanel.add(backBtn);
        d.add(bottomPanel, BorderLayout.SOUTH);

        d.setVisible(true);
    }
}