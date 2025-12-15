package jadx.plugins.jaredit.ui;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import jadx.plugins.jaredit.JarEdit;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;

public class JDKsRow extends JPanel {
    public JDKsRow(JDKsPanel jdksPanel, int row, String iconExtension, Path jdkPath, boolean selected) {
        this.setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
        this.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        this.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        var pathField = new JTextField(jdkPath.toString());
        pathField.setEditable(false);
        this.add(pathField);
        this.add(Box.createHorizontalStrut(2));

        if (selected) {
            var selectLabel = new JLabel("selected");
            selectLabel.setPreferredSize(new Dimension(80, selectLabel.getPreferredSize().height));
            selectLabel.setHorizontalAlignment(SwingConstants.CENTER);
            this.add(selectLabel);
        } else {
            var selectButton = new JButton("select");
            selectButton.addActionListener(e -> jdksPanel.selectJdk(row));
            selectButton.setPreferredSize(new Dimension(80, selectButton.getPreferredSize().height));
            this.add(selectButton);
        }
        this.add(Box.createHorizontalStrut(2));

        if (row == 0)
            this.add(Box.createHorizontalStrut(26));
        else {
            var removeButton = new JButton(new FlatSVGIcon(JarEdit.class.getResource("/icons/delete" + iconExtension)).derive(12, 12));
            removeButton.addActionListener(e -> jdksPanel.removeJdk(row));
            removeButton.setPreferredSize(new Dimension(26, 26));
            this.add(removeButton);
        }
    }
}
