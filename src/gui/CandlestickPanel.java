package gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import model.Candle;
import model.Stock;

public class CandlestickPanel extends JPanel {
    public static final int MAX_CANDLES = 60;
    private static final int MIN_SLOTS = 20;

    private static final int LEFT = 70;
    private static final int RIGHT = 18;
    private static final int TOP = 42;
    private static final int BOTTOM = 26;
    private static final int GAP = 12;
    private static final int GRID_LINES = 4;

    private static final Color GRID = new Color(232, 235, 240);
    private static final Color VOLUME_UP = new Color(0, 135, 75, 110);
    private static final Color VOLUME_DOWN = new Color(200, 45, 45, 110);

    private Stock stock;
    private List<Candle> candles = new ArrayList<>();
    private String periodName = "10 seconds";
    private int hoveredIndex = -1;

    public CandlestickPanel() {
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(new Color(210, 214, 220)));

        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                int index = candleAt(event.getX());
                if (index != hoveredIndex) {
                    hoveredIndex = index;
                    repaint();
                }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent event) {
                hoveredIndex = -1;
                repaint();
            }
        });
    }

    public void setData(Stock stock, List<Candle> candles, String periodName) {
        this.stock = stock;
        this.candles = candles;
        this.periodName = periodName;
        if (hoveredIndex >= candles.size()) {
            hoveredIndex = -1;
        }
        repaint();
    }

    private double slotWidth() {
        int chartWidth = getWidth() - LEFT - RIGHT;
        return (double) chartWidth / Math.max(MIN_SLOTS, candles.size());
    }

    private int candleAt(int x) {
        if (x < LEFT) {
            return -1;
        }
        int index = (int) ((x - LEFT) / slotWidth());
        if (index >= 0 && index < candles.size()) {
            return index;
        }
        return -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (stock == null) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawTitle(g2);

        int chartWidth = getWidth() - LEFT - RIGHT;
        int totalHeight = getHeight() - TOP - BOTTOM;
        if (chartWidth <= 0 || totalHeight <= 60) {
            return;
        }

        int priceHeight = (totalHeight - GAP) * 3 / 4;
        int volumeTop = TOP + priceHeight + GAP;
        int volumeHeight = totalHeight - priceHeight - GAP;

        if (candles.isEmpty()) {
            g2.setColor(Theme.MUTED_TEXT);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g2.drawString("Waiting for the first trade...", LEFT, TOP + priceHeight / 2);
            return;
        }

        double lowest = candles.get(0).getLow();
        double highest = candles.get(0).getHigh();
        int biggestVolume = 1;
        for (Candle candle : candles) {
            lowest = Math.min(lowest, candle.getLow());
            highest = Math.max(highest, candle.getHigh());
            biggestVolume = Math.max(biggestVolume, candle.getVolume());
        }
        double room = Math.max((highest - lowest) * 0.08, highest * 0.002);
        lowest -= room;
        highest += room;

        drawPriceGrid(g2, chartWidth, priceHeight, lowest, highest);
        drawVolumeAxis(g2, chartWidth, volumeTop, volumeHeight, biggestVolume);

        double slot = slotWidth();
        int bodyWidth = Math.max(3, (int) (slot * 0.6));
        for (int i = 0; i < candles.size(); i++) {
            Candle candle = candles.get(i);
            int centreX = LEFT + (int) (slot * i + slot / 2);
            drawCandle(g2, candle, centreX, bodyWidth, priceHeight, lowest, highest);
            drawVolumeBar(g2, candle, centreX, bodyWidth, volumeTop, volumeHeight, biggestVolume);
        }

        drawTimeLabels(g2, slot);

        if (hoveredIndex >= 0 && hoveredIndex < candles.size()) {
            drawHoverBox(g2, candles.get(hoveredIndex), LEFT + (int) (slot * hoveredIndex + slot / 2));
        }
    }

    private int priceToY(double price, int priceHeight, double lowest, double highest) {
        return TOP + (int) ((highest - price) / (highest - lowest) * priceHeight);
    }

    private void drawCandle(Graphics2D g2, Candle candle, int centreX, int bodyWidth,
                            int priceHeight, double lowest, double highest) {
        Color colour;
        if (candle.isRising()) {
            colour = Theme.BUY_GREEN;
        } else {
            colour = Theme.SELL_RED;
        }
        g2.setColor(colour);

        int highY = priceToY(candle.getHigh(), priceHeight, lowest, highest);
        int lowY = priceToY(candle.getLow(), priceHeight, lowest, highest);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine(centreX, highY, centreX, lowY);

        int openY = priceToY(candle.getOpen(), priceHeight, lowest, highest);
        int closeY = priceToY(candle.getClose(), priceHeight, lowest, highest);
        int bodyTop = Math.min(openY, closeY);
        int bodyHeight = Math.max(1, Math.abs(openY - closeY));
        g2.fillRect(centreX - bodyWidth / 2, bodyTop, bodyWidth, bodyHeight);
    }

    private void drawVolumeBar(Graphics2D g2, Candle candle, int centreX, int bodyWidth,
                               int volumeTop, int volumeHeight, int biggestVolume) {
        int barHeight = Math.max(1, (int) ((double) candle.getVolume() / biggestVolume * volumeHeight));
        if (candle.isRising()) {
            g2.setColor(VOLUME_UP);
        } else {
            g2.setColor(VOLUME_DOWN);
        }
        g2.fillRect(centreX - bodyWidth / 2, volumeTop + volumeHeight - barHeight, bodyWidth, barHeight);
    }

    private void drawTitle(Graphics2D g2) {
        g2.setColor(Color.BLACK);
        g2.setFont(Theme.HEADING_FONT);
        g2.drawString(stock.getSymbol() + "   " + stock.getName(), LEFT, 26);

        g2.setColor(Theme.MUTED_TEXT);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        int titleWidth = g2.getFontMetrics(Theme.HEADING_FONT)
                .stringWidth(stock.getSymbol() + "   " + stock.getName());
        g2.drawString("   one candle = " + periodName, LEFT + titleWidth, 26);

        double change = stock.getChangePercent();
        if (change < 0) {
            g2.setColor(Theme.SELL_RED);
        } else {
            g2.setColor(Theme.BUY_GREEN);
        }
        g2.setFont(Theme.HEADING_FONT);
        String priceText = Theme.money(stock.getLastPrice()) + "   " + String.format("%+.2f%%", change);
        int textWidth = g2.getFontMetrics().stringWidth(priceText);
        g2.drawString(priceText, getWidth() - RIGHT - textWidth, 26);
    }

    private void drawPriceGrid(Graphics2D g2, int chartWidth, int priceHeight, double lowest, double highest) {
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int i = 0; i <= GRID_LINES; i++) {
            int y = TOP + priceHeight * i / GRID_LINES;
            double price = highest - (highest - lowest) * i / GRID_LINES;
            g2.setColor(GRID);
            g2.drawLine(LEFT, y, LEFT + chartWidth, y);
            g2.setColor(Theme.MUTED_TEXT);
            String label = Theme.money(price);
            g2.drawString(label, LEFT - g2.getFontMetrics().stringWidth(label) - 6, y + 4);
        }
    }

    private void drawVolumeAxis(Graphics2D g2, int chartWidth, int volumeTop, int volumeHeight, int biggestVolume) {
        g2.setColor(GRID);
        g2.drawLine(LEFT, volumeTop + volumeHeight, LEFT + chartWidth, volumeTop + volumeHeight);
        g2.setColor(Theme.MUTED_TEXT);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));

        String max = "max " + biggestVolume;
        g2.drawString("Volume", LEFT - g2.getFontMetrics().stringWidth("Volume") - 6, volumeTop + 10);
        g2.drawString(max, LEFT - g2.getFontMetrics().stringWidth(max) - 6, volumeTop + 24);
    }

    private void drawTimeLabels(Graphics2D g2, double slot) {
        g2.setColor(Theme.MUTED_TEXT);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        int labelWidth = g2.getFontMetrics().stringWidth("00:00:00") + 12;
        int every = Math.max(1, (int) Math.ceil(labelWidth / slot));
        for (int i = 0; i < candles.size(); i += every) {
            int x = LEFT + (int) (slot * i);
            g2.drawString(candles.get(i).getStartLabel(), x, getHeight() - 8);
        }
    }

    private void drawHoverBox(Graphics2D g2, Candle candle, int centreX) {
        g2.setColor(new Color(0, 0, 0, 40));
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(centreX, TOP, centreX, getHeight() - BOTTOM);

        String[] lines = {
                candle.getStartLabel() + "  (" + periodName + ")",
                "Open   " + Theme.money(candle.getOpen()),
                "High   " + Theme.money(candle.getHigh()),
                "Low    " + Theme.money(candle.getLow()),
                "Close  " + Theme.money(candle.getClose()),
                String.format("Change %+.2f%%", candle.getChangePercent()),
                "Volume " + candle.getVolume() + " shares (" + candle.getTradeCount() + " trades)"};

        g2.setFont(new Font("Monospaced", Font.PLAIN, 12));
        int lineHeight = g2.getFontMetrics().getHeight();
        int boxWidth = 0;
        for (String line : lines) {
            boxWidth = Math.max(boxWidth, g2.getFontMetrics().stringWidth(line));
        }
        boxWidth += 16;
        int boxHeight = lineHeight * lines.length + 10;

        int boxX = centreX + 12;
        if (boxX + boxWidth > getWidth() - RIGHT) {
            boxX = centreX - 12 - boxWidth;
        }
        int boxY = TOP + 4;

        g2.setColor(new Color(255, 255, 255, 235));
        g2.fillRoundRect(boxX, boxY, boxWidth, boxHeight, 8, 8);
        g2.setColor(new Color(190, 195, 205));
        g2.drawRoundRect(boxX, boxY, boxWidth, boxHeight, 8, 8);
        for (int i = 0; i < lines.length; i++) {
            if (i == 5) {
                if (candle.isRising()) {
                    g2.setColor(Theme.BUY_GREEN);
                } else {
                    g2.setColor(Theme.SELL_RED);
                }
            } else {
                g2.setColor(Color.DARK_GRAY);
            }
            g2.drawString(lines[i], boxX + 8, boxY + 5 + lineHeight * (i + 1) - 4);
        }
    }
}
