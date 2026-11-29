package gui;

import java.awt.Component;

import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

public class SignColourRenderer extends DefaultTableCellRenderer {
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        Component cell = super.getTableCellRendererComponent(table, value, isSelected, hasFocus,
                row, column);
        String text = String.valueOf(value);
        if (!isSelected) {
            if (text.startsWith("-")) {
                cell.setForeground(Theme.SELL_RED);
            } else {
                cell.setForeground(Theme.BUY_GREEN);
            }
        }
        return cell;
    }
}
