package raytracer.app;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import raytracer.core.Renderer;

/**
 * A window that shows the image while it is being rendered, tile by tile. All Swing calls happen
 * on Swing's event dispatch thread, as Swing requires.
 */
final class RenderWindow {

    private final String title;
    private final BufferedImage canvas;
    private final JComponent view;
    private final JFrame frame;

    private RenderWindow(final String title, final int width, final int height) {
        this.title = title;
        this.canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        this.view = new JComponent() {
            @Override
            protected void paintComponent(final Graphics g) {
                g.drawImage(canvas, 0, 0, null);
            }
        };
        view.setPreferredSize(new Dimension(width, height));

        frame = new JFrame(title);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(new JScrollPane(view));
        frame.pack();
        // Images larger than the screen get scroll bars instead of an oversized window
        final Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        frame.setSize(Math.min(frame.getWidth(), screen.width), Math.min(frame.getHeight(), screen.height));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /** Opens the window and waits until it is visible. */
    static RenderWindow open(final String title, final int width, final int height) throws InterruptedException {
        final RenderWindow[] window = new RenderWindow[1];
        try {
            SwingUtilities.invokeAndWait(() -> window[0] = new RenderWindow(title, width, height));
        } catch (final InvocationTargetException e) {
            throw new IllegalStateException("Could not open the window", e.getCause());
        }
        return window[0];
    }

    /** Shows a finished tile and the progress; can be called from any thread. */
    void show(final Renderer.Work tile, final int finished, final int total) {
        SwingUtilities.invokeLater(() -> {
            canvas.setRGB(tile.x, tile.y, tile.w, tile.h, tile.pixels, 0, tile.w);
            view.repaint(tile.x, tile.y, tile.w, tile.h);
            frame.setTitle(title + " - " + 100 * finished / total + "%");
        });
    }

    /** Replaces the progress in the title with a final message; can be called from any thread. */
    void finish(final String message) {
        SwingUtilities.invokeLater(() -> frame.setTitle(title + " - " + message));
    }
}
