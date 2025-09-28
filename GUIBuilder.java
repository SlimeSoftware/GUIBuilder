import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.function.Supplier;

public class GUIBuilder {
    JFrame frame;
    JPanel canvas;
    JButton exportButton, previewButton, saveButton, loadButton;
    JComboBox<String> componentSelector;
    JTextField windowTitleField;
    JButton applyTitleButton;
    ArrayList<Component> components = new ArrayList<>();
    Map<String, Supplier<Component>> componentFactories = new HashMap<>();
    int buttonCount = 1, labelCount = 1, fieldCount = 1;

    // Gestion sélection
    Component selectedComponent = null;
    Point lastMousePosition = null;
    boolean resizing = false;
    final int RESIZE_MARGIN = 10;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GUIBuilder().createGUI());
    }

    void createGUI() {
        frame = new JFrame("GUI Builder Java");
        frame.setSize(1000, 700);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        // Panel de contrôle
        JPanel controlPanel = new JPanel();
        String[] elements = {"JButton", "JLabel", "JTextField"};
        componentSelector = new JComboBox<>(elements);

        exportButton = new JButton("Exporter en .java");
        previewButton = new JButton("Aperçu");
        saveButton = new JButton("Sauver projet");
        loadButton = new JButton("Charger projet");

        // Changer titre de la fenêtre
        windowTitleField = new JTextField(frame.getTitle(), 15);
        applyTitleButton = new JButton("Appliquer titre");
        applyTitleButton.addActionListener(e -> frame.setTitle(windowTitleField.getText()));

        controlPanel.add(new JLabel("Titre :"));
        controlPanel.add(windowTitleField);
        controlPanel.add(applyTitleButton);

        controlPanel.add(new JLabel("Ajouter :"));
        controlPanel.add(componentSelector);
        controlPanel.add(exportButton);
        controlPanel.add(previewButton);
        controlPanel.add(saveButton);
        controlPanel.add(loadButton);

        frame.add(controlPanel, BorderLayout.NORTH);

        // Canvas
        canvas = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (selectedComponent != null) {
                    Rectangle bounds = selectedComponent.getBounds();
                    g.setColor(Color.RED);
                    ((Graphics2D) g).setStroke(new BasicStroke(2));
                    g.drawRect(bounds.x - 2, bounds.y - 2, bounds.width + 4, bounds.height + 4);

                    // Poignée de redimensionnement (coin bas droit)
                    g.setColor(Color.BLUE);
                    g.fillRect(bounds.x + bounds.width - RESIZE_MARGIN,
                               bounds.y + bounds.height - RESIZE_MARGIN,
                               RESIZE_MARGIN, RESIZE_MARGIN);
                }
            }
        };
        canvas.setBackground(Color.WHITE);
        frame.add(canvas, BorderLayout.CENTER);

        // Initialiser la factory
        initFactories();

        // Clic pour ajouter
        canvas.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                String selected = (String) componentSelector.getSelectedItem();
                Component comp = componentFactories.get(selected).get();
                comp.setBounds(e.getX(), e.getY(), 120, 30);
                enableSelection(comp);
                components.add(comp);
                canvas.add(comp);
                canvas.repaint();
            }
        });

        // Actions
        exportButton.addActionListener(e -> new GUIExporter().exportToJava(frame, components));
        previewButton.addActionListener(e -> new GUIExporter().preview(components));
        saveButton.addActionListener(e -> saveProject());
        loadButton.addActionListener(e -> loadProject());

        frame.setVisible(true);
    }

    void initFactories() {
        componentFactories.put("JButton", () -> new JButton("Button" + buttonCount++));
        componentFactories.put("JLabel", () -> new JLabel("Label" + labelCount++));
        componentFactories.put("JTextField", () -> new JTextField("Texte" + fieldCount++));
    }

    void enableSelection(Component comp) {
        comp.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                selectedComponent = comp;
                lastMousePosition = e.getPoint();
                Rectangle bounds = comp.getBounds();
                resizing = e.getX() >= bounds.width - RESIZE_MARGIN && e.getY() >= bounds.height - RESIZE_MARGIN;
                canvas.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selectedComponent != null) {
                    openPropertiesDialog(selectedComponent);
                }
            }
        });

        comp.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (selectedComponent != null && lastMousePosition != null) {
                    Rectangle bounds = selectedComponent.getBounds();
                    if (resizing) {
                        int newW = e.getX();
                        int newH = e.getY();
                        newW = Math.max(30, newW);
                        newH = Math.max(20, newH);
                        selectedComponent.setBounds(bounds.x, bounds.y, newW, newH);
                    } else {
                        int dx = e.getX() - lastMousePosition.x;
                        int dy = e.getY() - lastMousePosition.y;
                        selectedComponent.setLocation(bounds.x + dx, bounds.y + dy);
                    }
                    canvas.repaint();
                }
            }
        });
    }

    void openPropertiesDialog(Component comp) {
        JDialog dialog = new JDialog(frame, "Propriétés", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(400, 250);
        dialog.setLocationRelativeTo(frame);

        JPanel panel = new JPanel(new GridLayout(5, 2, 5, 5));
        JTextField textField = new JTextField();

        if (comp instanceof AbstractButton) textField.setText(((AbstractButton) comp).getText());
        else if (comp instanceof JLabel) textField.setText(((JLabel) comp).getText());
        else if (comp instanceof JTextField) textField.setText(((JTextField) comp).getText());

        JTextField nameField = new JTextField(comp.getName() != null ? comp.getName() : "");
        JTextField tooltipField = new JTextField(comp instanceof JComponent ? ((JComponent) comp).getToolTipText() != null ? ((JComponent) comp).getToolTipText() : "" : "");

        panel.add(new JLabel("Nom :"));
        panel.add(nameField);

        panel.add(new JLabel("Texte :"));
        panel.add(textField);

        panel.add(new JLabel("Tooltip :"));
        panel.add(tooltipField);

        JButton textColorButton = new JButton("Couleur texte");
        JButton bgColorButton = new JButton("Couleur fond");

        textColorButton.addActionListener(e -> {
            Color newColor = JColorChooser.showDialog(dialog, "Choisir couleur texte", comp.getForeground());
            if (newColor != null) comp.setForeground(newColor);
        });

        bgColorButton.addActionListener(e -> {
            Color newColor = JColorChooser.showDialog(dialog, "Choisir couleur fond", comp.getBackground());
            if (newColor != null) comp.setBackground(newColor);
        });

        panel.add(textColorButton);
        panel.add(bgColorButton);

        // Actions pour JButton
        if (comp instanceof JButton) {
            JButton actionButton = new JButton("Définir action (message)");
            actionButton.addActionListener(ev -> {
                String msg = JOptionPane.showInputDialog(dialog, "Message à afficher au clic :");
                if (msg != null) {
                    for (ActionListener al : ((JButton) comp).getActionListeners()) {
                        ((JButton) comp).removeActionListener(al);
                    }
                    ((JButton) comp).addActionListener(ae -> JOptionPane.showMessageDialog(frame, msg));
                }
            });
            panel.add(actionButton);
        }

        JButton applyButton = new JButton("Appliquer");
        applyButton.addActionListener(e -> {
            comp.setName(nameField.getText());
            if (comp instanceof JComponent) ((JComponent) comp).setToolTipText(tooltipField.getText());
            if (comp instanceof AbstractButton) ((AbstractButton) comp).setText(textField.getText());
            else if (comp instanceof JLabel) ((JLabel) comp).setText(textField.getText());
            else if (comp instanceof JTextField) ((JTextField) comp).setText(textField.getText());
            dialog.dispose();
            canvas.repaint();
        });

        dialog.add(panel, BorderLayout.CENTER);
        dialog.add(applyButton, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    static class ComponentData implements Serializable {
        String type, text, name, tooltip;
        int x, y, w, h;
        Color fg, bg;
    }

    void saveProject() {
        java.util.List<ComponentData> data = new ArrayList<>();
        for (Component comp : components) {
            ComponentData entry = new ComponentData();
            if (comp instanceof JButton) entry.type = "JButton";
            else if (comp instanceof JLabel) entry.type = "JLabel";
            else if (comp instanceof JTextField) entry.type = "JTextField";

            entry.text = comp instanceof AbstractButton ? ((AbstractButton) comp).getText()
                       : comp instanceof JLabel ? ((JLabel) comp).getText()
                       : comp instanceof JTextField ? ((JTextField) comp).getText() : "";

            entry.name = comp.getName();
            entry.tooltip = comp instanceof JComponent ? ((JComponent) comp).getToolTipText() : null;

            Rectangle r = comp.getBounds();
            entry.x = r.x; entry.y = r.y; entry.w = r.width; entry.h = r.height;

            entry.fg = comp.getForeground();
            entry.bg = comp.getBackground();

            data.add(entry);
        }

        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("project.ser"))) {
            oos.writeObject(data);
            JOptionPane.showMessageDialog(frame, "Projet sauvegardé en project.ser");
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    void loadProject() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream("project.ser"))) {
            java.util.List<ComponentData> data = (java.util.List<ComponentData>) ois.readObject();
            canvas.removeAll();
            components.clear();

            for (ComponentData entry : data) {
                Component comp = componentFactories.get(entry.type).get();
                if (comp instanceof AbstractButton) ((AbstractButton) comp).setText(entry.text);
                else if (comp instanceof JLabel) ((JLabel) comp).setText(entry.text);
                else if (comp instanceof JTextField) ((JTextField) comp).setText(entry.text);

                comp.setName(entry.name);
                if (comp instanceof JComponent) ((JComponent) comp).setToolTipText(entry.tooltip);
                comp.setBounds(entry.x, entry.y, entry.w, entry.h);
                comp.setForeground(entry.fg);
                comp.setBackground(entry.bg);

                enableSelection(comp);
                components.add(comp);
                canvas.add(comp);
            }
            canvas.revalidate();
            canvas.repaint();
            JOptionPane.showMessageDialog(frame, "Projet chargé depuis project.ser");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(frame, "Erreur : impossible de charger le projet");
        }
    }
}

class GUIExporter {
    void exportToJava(JFrame frame, java.util.List<Component> components) {
        StringBuilder code = new StringBuilder();
        code.append("import javax.swing.*;\n");
        code.append("import java.awt.*;\n\n");
        code.append("public class GeneratedGUI {\n");
        code.append("    public static void main(String[] args) {\n");
        code.append("        JFrame frame = new JFrame(\"Mon Interface Générée\");\n");
        code.append("        frame.setSize(800, 600);\n");
        code.append("        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);\n");
        code.append("        frame.setLayout(null);\n\n");

        int count = 0;
        for (Component comp : components) {
            String varName = (comp instanceof JButton ? "button" : comp instanceof JLabel ? "label" : "field") + (++count);

            if (comp instanceof JButton) code.append("        JButton ").append(varName)
                    .append(" = new JButton(\"").append(((JButton) comp).getText()).append("\");\n");
            else if (comp instanceof JLabel) code.append("        JLabel ").append(varName)
                    .append(" = new JLabel(\"").append(((JLabel) comp).getText()).append("\");\n");
            else if (comp instanceof JTextField) code.append("        JTextField ").append(varName)
                    .append(" = new JTextField(\"").append(((JTextField) comp).getText()).append("\");\n");

            Rectangle bounds = comp.getBounds();
            code.append("        ").append(varName).append(".setBounds(")
                .append(bounds.x).append(", ").append(bounds.y).append(", ")
                .append(bounds.width).append(", ").append(bounds.height).append(");\n");

            code.append("        ").append(varName)
                .append(".setForeground(new Color(").append(comp.getForeground().getRGB()).append("));\n");
            code.append("        ").append(varName)
                .append(".setBackground(new Color(").append(comp.getBackground().getRGB()).append("));\n");

            Font f = comp.getFont();
            code.append("        ").append(varName)
                .append(".setFont(new Font(\"").append(f.getFamily()).append("\", ")
                .append(f.getStyle()).append(", ").append(f.getSize()).append("));\n");

            if (comp instanceof JComponent && ((JComponent) comp).getToolTipText() != null)
                code.append("        ").append(varName).append(".setToolTipText(\"")
                    .append(((JComponent) comp).getToolTipText()).append("\");\n");

            code.append("        frame.add(").append(varName).append(");\n\n");
        }

        code.append("        frame.setVisible(true);\n");
        code.append("    }\n");
        code.append("}\n");

        try (FileWriter writer = new FileWriter("GeneratedGUI.java")) {
            writer.write(code.toString());
            JOptionPane.showMessageDialog(frame, "Fichier GeneratedGUI.java généré !");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame, "Erreur lors de l’écriture du fichier !");
            ex.printStackTrace();
        }
    }

    void preview(java.util.List<Component> components) {
        JFrame preview = new JFrame("Aperçu");
        preview.setSize(800, 600);
        preview.setLayout(null);

        for (Component comp : components) {
            try {
                Component clone = comp.getClass().getDeclaredConstructor().newInstance();

                if (clone instanceof AbstractButton)
                    ((AbstractButton) clone).setText(((AbstractButton) comp).getText());
                else if (clone instanceof JLabel)
                    ((JLabel) clone).setText(((JLabel) comp).getText());
                else if (clone instanceof JTextField)
                    ((JTextField) clone).setText(((JTextField) comp).getText());

                clone.setBounds(comp.getBounds());
                clone.setForeground(comp.getForeground());
                clone.setBackground(comp.getBackground());
                clone.setFont(comp.getFont());
                if (clone instanceof JComponent) ((JComponent) clone).setToolTipText(((JComponent) comp).getToolTipText());

                preview.add(clone);
            } catch (Exception ignored) {}
        }
        preview.setVisible(true);
    }
}
