import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.image.BufferedImage;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Handheld mode for small gamepad-only screens such as the Anbernic RG353VS (640x480).
 * Enabled with -Dzh.handheld=true. The game keeps its original 950x650 layout and is
 * painted into an offscreen image, then drawn scaled (aspect preserved, letterboxed)
 * in an undecorated fullscreen window. Mouse events are mapped back through the scale.
 *
 * The game panel lives in a separate window that is never shown, so Swing never paints
 * it unscaled on the screen; the visible view renders it with printAll() every frame.
 */
public final class Handheld
{
	public static final int LOGICAL_WIDTH = 950;
	public static final int LOGICAL_HEIGHT = 650;

	private Handheld()
	{
	}

	public static boolean enabled()
	{
		return Boolean.getBoolean("zh.handheld");
	}

	public static void start()
	{
		SwingUtilities.invokeLater(new Runnable()
		{
			public void run()
			{
				Sound.preload();
				MainPanel mainPanel = new MainPanel();
				mainPanel.setOpaque(true);
				ScaledView view = new ScaledView(mainPanel);

				JFrame frame = new JFrame("Zombie Hunt");
				frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
				frame.setUndecorated(true);
				frame.setBackground(Color.black);
				frame.setContentPane(view);

				GraphicsDevice screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
				if (!Boolean.getBoolean("zh.handheld.windowed") && screen.isFullScreenSupported())
				{
					screen.setFullScreenWindow(frame);
				}
				else
				{
					Dimension size = Boolean.getBoolean("zh.handheld.windowed")
						? new Dimension(640, 480) : Toolkit.getDefaultToolkit().getScreenSize();
					frame.setSize(size);
					frame.setLocation(0, 0);
					frame.setVisible(true);
				}
				view.requestFocusInWindow();
			}
		});
	}

	/** Paints the game panel at its logical size and draws it scaled to this view. */
	static final class ScaledView extends JPanel implements MouseListener, MouseMotionListener, MouseWheelListener
	{
		private final MainPanel game;
		private final JFrame holder;
		private BufferedImage buffer;
		private double scale = 1;
		private int offsetX, offsetY;

		ScaledView(MainPanel game)
		{
			this.game = game;
			setLayout(null);
			setBackground(Color.black);
			setFocusable(true);
			addKeyListener(game.listener);

			// Never shown: gives the panel a peer and its logical size without being on screen.
			holder = new JFrame();
			holder.setUndecorated(true);
			holder.setFocusableWindowState(false);
			holder.setType(java.awt.Window.Type.UTILITY);
			holder.setLayout(null);
			holder.add(game);
			holder.setSize(LOGICAL_WIDTH, LOGICAL_HEIGHT);
			holder.addNotify();
			game.addNotify();
			game.setBounds(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
			holder.validate();
			game.doLayout();

			addMouseListener(this);
			addMouseMotionListener(this);
			addMouseWheelListener(this);

			// The game's own repaint timer repaints the (unshown) panel; mirror it here.
			new Timer(15, e -> repaint()).start();
		}

		private void updateTransform()
		{
			scale = Math.min(getWidth() / (double) LOGICAL_WIDTH, getHeight() / (double) LOGICAL_HEIGHT);
			if (scale <= 0)
				scale = 1;
			offsetX = (int) Math.round((getWidth() - LOGICAL_WIDTH * scale) / 2);
			offsetY = (int) Math.round((getHeight() - LOGICAL_HEIGHT * scale) / 2);
		}

		protected void paintComponent(Graphics g)
		{
			super.paintComponent(g);
			updateTransform();
			if (buffer == null)
				buffer = new BufferedImage(LOGICAL_WIDTH, LOGICAL_HEIGHT, BufferedImage.TYPE_INT_RGB);
			if (game.getWidth() != LOGICAL_WIDTH || game.getHeight() != LOGICAL_HEIGHT)
				game.setBounds(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
			Graphics2D bg = buffer.createGraphics();
			game.printAll(bg);
			bg.dispose();

			Graphics2D g2 = (Graphics2D) g.create();
			g2.setColor(Color.black);
			g2.fillRect(0, 0, getWidth(), getHeight());
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			int w = (int) Math.round(LOGICAL_WIDTH * scale);
			int h = (int) Math.round(LOGICAL_HEIGHT * scale);
			g2.drawImage(buffer, offsetX, offsetY, w, h, null);
			g2.dispose();
		}

		private void forward(MouseEvent e)
		{
			updateTransform();
			int lx = (int) Math.floor((e.getX() - offsetX) / scale);
			int ly = (int) Math.floor((e.getY() - offsetY) / scale);
			Component target = game;
			int tx = lx, ty = ly;
			if (lx >= 0 && ly >= 0 && lx < LOGICAL_WIDTH && ly < LOGICAL_HEIGHT)
			{
				Component deep = SwingUtilities.getDeepestComponentAt(game, lx, ly);
				if (deep != null && deep != game)
				{
					Point p = SwingUtilities.convertPoint(game, lx, ly, deep);
					target = deep;
					tx = p.x;
					ty = p.y;
				}
			}
			MouseEvent copy;
			if (e instanceof MouseWheelEvent)
			{
				MouseWheelEvent w = (MouseWheelEvent) e;
				copy = new MouseWheelEvent(target, w.getID(), w.getWhen(), w.getModifiersEx(), tx, ty,
					w.getXOnScreen(), w.getYOnScreen(), w.getClickCount(), w.isPopupTrigger(),
					w.getScrollType(), w.getScrollAmount(), w.getWheelRotation());
			}
			else
			{
				copy = new MouseEvent(target, e.getID(), e.getWhen(), e.getModifiersEx(), tx, ty,
					e.getXOnScreen(), e.getYOnScreen(), e.getClickCount(), e.isPopupTrigger(), e.getButton());
			}
			target.dispatchEvent(copy);
			if (!hasFocus())
				requestFocusInWindow();
		}

		public void mouseClicked(MouseEvent e) { forward(e); }
		public void mousePressed(MouseEvent e) { forward(e); }
		public void mouseReleased(MouseEvent e) { forward(e); }
		public void mouseEntered(MouseEvent e) { }
		public void mouseExited(MouseEvent e) { }
		public void mouseDragged(MouseEvent e) { forward(e); }
		public void mouseMoved(MouseEvent e) { forward(e); }
		public void mouseWheelMoved(MouseWheelEvent e) { forward(e); }
	}
}
