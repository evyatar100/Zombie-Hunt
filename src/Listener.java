import java.awt.IllegalComponentStateException;
import java.awt.Point;
import java.awt.Robot;
import java.awt.Toolkit;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;

import javax.swing.JOptionPane;
import javax.swing.JPanel;


public class Listener extends JPanel implements MouseMotionListener, MouseListener, KeyListener
{
	boolean gameOn;
	MainPanel mp;

	Robot robot;
	
	int sensitivity;
	String now;
	final boolean remotePointer = "vnc".equalsIgnoreCase(System.getenv("ZH_DISPLAY_MODE"));
	final Point remoteCenter = new Point(
		Toolkit.getDefaultToolkit().getScreenSize().width / 2,
		Toolkit.getDefaultToolkit().getScreenSize().height / 2);
	
	boolean [] moveState = new boolean[4];

	// Handheld (gamepad via gptokeyb) keyboard state. Unused on desktop.
	final boolean handheld = Handheld.enabled();
	boolean [] lookState = new boolean[4]; // left, right, up, down
	boolean shootHeld, punchHeld;
	int menuChoice;
	javax.swing.JButton [] menuButtons;

	public Listener(MainPanel mp)
	{
		super();

		this.mp=mp;

		try {
			robot = new Robot();}
		catch (Exception e){}
		resetMouse();

		mp.addMouseMotionListener(this);
		mp.addMouseListener(this);
		mp.addKeyListener(this);
		mp.setFocusable(true);

		for (int i = 0; i < 4; i++) 
		{
			moveState[i]=false;
		}
		gameOn=false;
		if (handheld)
			menuButtons = new javax.swing.JButton[] {mp.newGame, mp.resume, mp.exit};
	}
	public void setSensitivity(int x)
	{
		sensitivity=x;
		now = x + "%";
	}
	public void resetMouse()
	{
		if (WebInput.enabled() || handheld)
			return;
		try
		{
			Point onScreen = mp.getLocationOnScreen();
			mp.locationOnScreen.setLocation(onScreen);
		}
		catch (IllegalComponentStateException e) { return; }
		int centerX = mp.locationOnScreen.x+(int)mp.magozPoint.x;
		int centerY = mp.locationOnScreen.y+(int)mp.magozPoint.y;
		if (!MacMouse.warp(centerX, centerY) && robot != null)
			robot.mouseMove(centerX, centerY);
	}
	public void keyPressed(KeyEvent e) 
	{
		if(!gameOn && handheld && handheldMenuKey(e.getKeyCode()))
				return;
		if(!gameOn) 
			switch (e.getKeyCode())
			{
			case 27:
				mp.resumeGame();
				return;
				
			case 10:
				mp.newGame();
				return;
				
			case 113:
				mp.cheat();
				return;
				
			default:
				return;
			}
		switch (e.getKeyCode())
		{
		case 27:
			mp.pauseGame();
			return;
		default:
			break;
		}
		if(!mp.life.isAlive)
			return;
		
		if(handheld && handheldGameKey(e.getKeyCode(), true))
			return;
		switch (e.getKeyCode())
		{
		case KeyEvent.VK_S:
			if(!moveState[1])
				moveState[0]=true;
			return;

		case KeyEvent.VK_W:
			if(!moveState[0])
				moveState[1]=true;
			return;

		case KeyEvent.VK_D:
			if(!moveState[3])
				moveState[2]=true;
			return;

		case KeyEvent.VK_A:
			if(!moveState[2])
				moveState[3]=true;
			return;

		default:
			break;
		}
	}
	public void keyReleased(KeyEvent e) 
	{
		if(!gameOn) return;
		if(handheld && handheldGameKey(e.getKeyCode(), false))
			return;
		switch (e.getKeyCode())
		{

		case KeyEvent.VK_S:
			moveState[0]=false;
			break;

		case KeyEvent.VK_W:
			moveState[1]=false;
			break;

		case KeyEvent.VK_D:
			moveState[2]=false;
			break;

		case KeyEvent.VK_A:
			moveState[3]=false;
			break;
			
		default:
			break;
		}
	}
	public void keyTyped(KeyEvent e) 
	{
		if(!gameOn || !mp.life.isAlive) return;
		switch (e.getKeyChar())
		{
		case 'r':
			mp.gun.reload();
			return;
		case 'm':
			mp.showMap();
			return;
		default:
			break;
		}
	}


	public void mouseMoved(MouseEvent e)
	{
		if (handheld || WebInput.enabled() || !gameOn)
			return;

		int mouseX = e.getXOnScreen();
		int mouseY = e.getYOnScreen();
		int centerX = remotePointer ? remoteCenter.x : mp.locationOnScreen.x+(int)mp.magozPoint.x;
		int centerY = remotePointer ? remoteCenter.y : mp.locationOnScreen.y+(int)mp.magozPoint.y;
		int deltaX = mouseX-centerX;
		int deltaY = mouseY-centerY;

		if(deltaX==0 && deltaY==0)
			return;

		mp.rotateYFix(Math.PI*sensitivity/100000*deltaX, mp.pMe.x, mp.pMe.y, mp.pMe.z);
		mp.rotateXFix(Math.PI*sensitivity/200000*deltaY, mp.pMe.x, mp.pMe.y, mp.pMe.z);
		if(!remotePointer)
			resetMouse();
	}

	public void mouseClicked(MouseEvent e) 
	{
		if (handheld || WebInput.enabled() || !gameOn) return;
		if (mp.isDebugMode) return;
		switch (e.getButton())
		{
		case MouseEvent.BUTTON1:
			mp.shoot();
			break;
			
		case MouseEvent.BUTTON2:
			mp.shoot();
			break;
			
		case MouseEvent.BUTTON3:
			mp.hit();
			break;

		default:
			break;
		}
	}

	public void move()
	{	
		if(handheld)
			handheldTick();
		if(!mp.life.isAlive || !gameOn)
		{
			for (int i = 0; i < moveState.length; i++) 
			{
				moveState[i]=false;
			}
			return;
		}
		if(moveState[0])
			mp.moveBackward();
		if(moveState[1])
			mp.moveForward();
		if(moveState[2])
			mp.moveLeft();	
		if(moveState[3])
			mp.moveRight();
	}
	
	public void mouseEntered(MouseEvent e) 
	{
		if(gameOn && !remotePointer && !WebInput.enabled())
			resetMouse();

	}
	
	public void game(boolean a)
	{
		if(a)
		{
			gameOn=true;
			if(!remotePointer)
				resetMouse();
		}
		else
		{
			gameOn=false;
		}
	}
	
	//************************************************//
	
	public void mouseExited(MouseEvent e) 
	{
		if(gameOn && !remotePointer && !WebInput.enabled())
			resetMouse();
	}

	public void mousePressed(MouseEvent e) 
	{
		if (WebInput.enabled())
			return;
		if (gameOn && mp.isDebugMode)
			mp.requestDebugKill();

	}

	public void mouseReleased(MouseEvent e) 
	{

	}

	public void mouseDragged(MouseEvent e) 
	{
		if (WebInput.enabled())
			return;
		mouseMoved(e);
	}


	// ---- Handheld keyboard controls (only active with -Dzh.handheld=true) ----
	// Menu: Left/Right choose New Game / Resume / Exit, Enter or Space activates,
	//       Up/Down change sensitivity, Q (or choosing Exit) quits.
	// Game: arrows look, Space shoots (hold for repeated fire), Shift punches,
	//       Q quits. WASD, R, M, Esc keep their original meaning.

	private boolean handheldMenuKey(int code)
	{
		switch (code)
		{
		case KeyEvent.VK_LEFT:
			moveMenuChoice(-1);
			return true;
		case KeyEvent.VK_RIGHT:
			moveMenuChoice(1);
			return true;
		case KeyEvent.VK_UP:
			changeSensitivity(10);
			return true;
		case KeyEvent.VK_DOWN:
			changeSensitivity(-10);
			return true;
		case KeyEvent.VK_ENTER:
		case KeyEvent.VK_SPACE:
			activateMenuChoice();
			return true;
		case KeyEvent.VK_Q:
			System.exit(0);
			return true;
		default:
			return false;
		}
	}

	private boolean menuChoiceEnabled(int index)
	{
		javax.swing.JButton button = menuButtons[index];
		return button.isEnabled() && button.isVisible();
	}

	private void moveMenuChoice(int step)
	{
		int next = menuChoice;
		for (int i = 0; i < menuButtons.length; i++)
		{
			next = (next + step + menuButtons.length) % menuButtons.length;
			if (menuChoiceEnabled(next))
				break;
		}
		menuChoice = next;
		mp.repaint();
	}

	private void activateMenuChoice()
	{
		if (!menuChoiceEnabled(menuChoice))
			menuChoice = 0;
		switch (menuChoice)
		{
		case 1:
			mp.resumeGame();
			break;
		case 2:
			System.exit(0);
			break;
		default:
			mp.newGame();
			break;
		}
	}

	private void changeSensitivity(int delta)
	{
		javax.swing.JSlider slider = mp.sensitivity;
		int value = slider.getValue() + delta;
		value = Math.max(slider.getMinimum(), Math.min(slider.getMaximum(), value));
		slider.setValue(value);
		mp.repaint();
	}

	/** Called when the menu is shown, so the highlight starts on a sensible button. */
	void handheldMenuShown(boolean preferResume)
	{
		if (!handheld)
			return;
		menuChoice = (preferResume && menuButtons[1].isEnabled()) ? 1 : 0;
		shootHeld = false;
		punchHeld = false;
		for (int i = 0; i < lookState.length; i++)
			lookState[i] = false;
	}

	private boolean handheldGameKey(int code, boolean pressed)
	{
		switch (code)
		{
		case KeyEvent.VK_LEFT:
			lookState[0] = pressed;
			return true;
		case KeyEvent.VK_RIGHT:
			lookState[1] = pressed;
			return true;
		case KeyEvent.VK_UP:
			lookState[2] = pressed;
			return true;
		case KeyEvent.VK_DOWN:
			lookState[3] = pressed;
			return true;
		case KeyEvent.VK_SPACE:
			shootHeld = pressed;
			if (pressed && mp.life.isAlive)
				mp.shoot();
			return true;
		case KeyEvent.VK_SHIFT:
			punchHeld = pressed;
			if (pressed && mp.life.isAlive)
				mp.hit();
			return true;
		case KeyEvent.VK_Q:
			if (pressed)
				System.exit(0);
			return true;
		default:
			return false;
		}
	}

	private void handheldTick()
	{
		if (!gameOn || !mp.life.isAlive)
		{
			shootHeld = false;
			punchHeld = false;
			return;
		}
		double turn = Math.PI / 90 * Math.max(sensitivity, 10) / 100.0;
		if (lookState[0])
			mp.rotateYFix(-turn, mp.pMe.x, mp.pMe.y, mp.pMe.z);
		if (lookState[1])
			mp.rotateYFix(turn, mp.pMe.x, mp.pMe.y, mp.pMe.z);
		if (lookState[2])
			mp.rotateXFix(turn / 2, mp.pMe.x, mp.pMe.y, mp.pMe.z);
		if (lookState[3])
			mp.rotateXFix(-turn / 2, mp.pMe.x, mp.pMe.y, mp.pMe.z);
		if (shootHeld)
			mp.shoot();
		if (punchHeld)
			mp.hit();
	}

	void paintHandheldMenu(java.awt.Graphics page)
	{
		if (!handheld || gameOn)
			return;
		if (!menuChoiceEnabled(menuChoice))
			menuChoice = 0;
		javax.swing.JButton chosen = menuButtons[menuChoice];
		java.awt.Graphics2D g = (java.awt.Graphics2D) page.create();
		g.setColor(java.awt.Color.orange);
		g.setStroke(new java.awt.BasicStroke(3f));
		g.drawRoundRect(chosen.getX() - 3, chosen.getY() - 3, chosen.getWidth() + 5, chosen.getHeight() + 5, 8, 8);
		g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 16));
		int hintY = Handheld.LOGICAL_HEIGHT - 22;
		g.setColor(new java.awt.Color(240, 240, 240));
		String hint = "Left/Right: choose    Enter: select    Up/Down: sensitivity    Esc: resume";
		int w = g.getFontMetrics().stringWidth(hint);
		int hintX = (Handheld.LOGICAL_WIDTH - w) / 2;
		g.setColor(new java.awt.Color(0, 0, 0, 170));
		g.fillRoundRect(hintX - 12, hintY - 18, w + 24, 26, 12, 12);
		g.setColor(new java.awt.Color(240, 240, 240));
		g.drawString(hint, hintX, hintY);
		g.dispose();
	}
}
