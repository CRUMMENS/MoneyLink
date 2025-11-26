package com.moneylink.WindowUtils;

import java.awt.*;
import javax.swing.*;

/*
 * Clase utilitaria para configurar las propiedades de un JFrame.
 */
public class WindowUtils {

  /**
   * Configura las propiedades básicas de un JFrame.
   * @param frame El JFrame a configurar
   * @param title El título del JFrame
   */
  public static void setupFrame(JFrame frame, String title) {
    frame.setTitle(title);
    frame.setSize(500, 500);
    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    frame.setLocationRelativeTo(null);
    frame.setLayout(null);
    frame.getContentPane().setBackground(new Color(0, 204, 204));
  }

  /**
   * Crea y agrega el título principal a un JFrame.
   * @param frame El JFrame al que se agrega el título
   */
  public static void addMainTitle(JFrame frame) {
    JLabel title = new JLabel("MONEYLINK", SwingConstants.CENTER);
    title.setFont(new Font("Segoe UI", Font.BOLD, 36));
    title.setForeground(new Color(228, 228, 106));
    title.setBounds(50, 30, 350, 50);
    frame.add(title);
  }

  /**
   * Crea y agrega un subtítulo a un JFrame.
   * @param frame El JFrame al que se agrega el subtítulo
   * @param text El texto del subtítulo
   */
  public static void addSubtitle(JFrame frame, String text) {
    JLabel subtitle = new JLabel(text, SwingConstants.CENTER);
    subtitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
    subtitle.setForeground(Color.BLACK);
    subtitle.setBounds(100, 90, 250, 30);    
    frame.add(subtitle);
  }
}
