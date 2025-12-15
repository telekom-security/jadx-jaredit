package jadx.plugins.jaredit.impl;

import jadx.plugins.jaredit.JarEdit;
import jadx.gui.ui.MainWindow;

import javax.swing.*;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import java.awt.event.ActionEvent;

public class CustomMenuListener implements MenuListener {
    private final MainWindow mainWindow;
    private final JMenu menu;

    public CustomMenuListener(MainWindow mainWindow, JMenu menu) {
        this.mainWindow = mainWindow;
        this.menu = menu;
    }

    @Override
    public void menuSelected(MenuEvent e) {
        this.menu.removeAll();
        var editable = new JMenuItem("Make Editable");
        editable.addActionListener(this::makeEditable);
        this.menu.add(editable);

        var save = new JMenuItem("Save Edit");
        save.addActionListener(this::save);
        this.menu.add(save);

        var exclude = new JMenuItem("Exclude File");
        save.addActionListener(this::exclude);
        this.menu.add(exclude);

        var compile = new JMenuItem("Compile");
        compile.addActionListener(this::compile);
        this.menu.add(compile);
    }

    @Override
    public void menuDeselected(MenuEvent e) {
    }

    @Override
    public void menuCanceled(MenuEvent e) {
    }

    private void makeEditable(ActionEvent e) {
        JarEdit.makeEditable(mainWindow);
    }

    private void save(ActionEvent e) {
        JarEdit.save(mainWindow);
    }

    private void exclude(ActionEvent e) {
        JarEdit.exclude(mainWindow);
    }

    private void compile(ActionEvent e) {
        JarEdit.compile(mainWindow);
    }
}
