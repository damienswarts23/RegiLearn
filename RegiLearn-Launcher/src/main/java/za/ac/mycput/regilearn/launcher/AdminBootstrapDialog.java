package za.ac.mycput.regilearn.launcher;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GraphicsConfiguration;
import java.awt.GridLayout;
import java.awt.MouseInfo;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import za.ac.mycput.studentregistrationsystembackend.Config.AdminBootstrapCredentials;
import za.ac.mycput.studentregistrationsystem.frontend.view.RegiLearnBrand;

final class AdminBootstrapDialog {
    private AdminBootstrapDialog() {}

    static void show(AdminBootstrapCredentials.Credentials credentials) {
        Window existingOwner = Arrays.stream(Window.getWindows())
                .filter(Window::isShowing)
                .filter(window -> window instanceof JFrame)
                .findFirst()
                .orElse(null);
        boolean createdOwner = existingOwner == null;
        final Window owner;
        if (createdOwner) {
            JFrame host = new JFrame("RegiLearn");
            host.setIconImage(RegiLearnBrand.appIcon(48));
            owner = host;
        } else {
            owner = existingOwner;
        }

        char[] initialPassword = credentials.password();
        JPasswordField password = new JPasswordField(new String(initialPassword), 28);
        Arrays.fill(initialPassword, '\0');
        password.setEditable(false);
        char hiddenEcho = password.getEchoChar();

        JCheckBox reveal = new JCheckBox("Show password");
        reveal.addActionListener(event -> password.setEchoChar(reveal.isSelected() ? (char) 0 : hiddenEcho));
        JButton copy = new JButton("Copy password");
        copy.addActionListener(event -> {
            char[] value = password.getPassword();
            try {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(new String(value)), null);
                copy.setText("Copied");
            } finally {
                Arrays.fill(value, '\0');
            }
        });

        JPanel passwordControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        passwordControls.add(reveal);
        passwordControls.add(copy);

        JTextField username = new JTextField(credentials.username(), 28);
        username.setEditable(false);
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Administrator username"));
        fields.add(username);
        fields.add(new JLabel("One-time initial password"));
        JPanel passwordCell = new JPanel(new BorderLayout(0, 4));
        passwordCell.add(password, BorderLayout.CENTER);
        passwordCell.add(passwordControls, BorderLayout.SOUTH);
        fields.add(passwordCell);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        content.add(RegiLearnBrand.wordmark(20, false), BorderLayout.NORTH);
        content.add(fields, BorderLayout.CENTER);
        content.add(new JLabel("Save this password before continuing. It will not be shown again; you can change it later in account settings."), BorderLayout.SOUTH);

        JDialog dialog = new JDialog(owner, "RegiLearn \u00b7 First-run administrator setup",
                Dialog.ModalityType.APPLICATION_MODAL);
        boolean previousAlwaysOnTop = dialog.isAlwaysOnTop();
        try {
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dialog.setIconImage(RegiLearnBrand.appIcon(48));
            dialog.setContentPane(content);
            dialog.setAlwaysOnTop(true);
            dialog.setFocusableWindowState(true);
            dialog.setAutoRequestFocus(true);
            dialog.pack();
            GraphicsConfiguration screen = owner.isShowing()
                    ? owner.getGraphicsConfiguration()
                    : MouseInfo.getPointerInfo().getDevice().getDefaultConfiguration();
            Rectangle screenBounds = screen.getBounds();
            dialog.setLocation(screenBounds.x + (screenBounds.width - dialog.getWidth()) / 2,
                    screenBounds.y + (screenBounds.height - dialog.getHeight()) / 2);
            dialog.addWindowListener(new WindowAdapter() {
                @Override public void windowOpened(WindowEvent event) {
                    dialog.toFront();
                    dialog.requestFocus();
                    password.requestFocusInWindow();
                }
            });
            dialog.setVisible(true);
        } finally {
            dialog.setAlwaysOnTop(previousAlwaysOnTop);
            dialog.dispose();
            if (createdOwner) owner.dispose();
            password.setText("");
            credentials.close();
        }
    }
}
