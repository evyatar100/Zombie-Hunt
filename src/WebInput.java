import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

// Browser look and fire. CheerpJ's virtual cursor stops at the window edge, so the
// page pointer-lock handler writes accumulated movement here and the game reads it.
public final class WebInput
{
	private static final boolean ENABLED = Boolean.getBoolean("zombie.hunt.web");
	private static final Path POINTER = Path.of("/str/pointer.txt");
	private static long seenX;
	private static long seenY;
	private static long seenLeft;
	private static long seenRight;

	private WebInput() {}

	public static boolean enabled()
	{
		return ENABLED;
	}

	public static void poll(Listener listener)
	{
		if (!ENABLED || listener == null)
			return;

		String text;
		try
		{
			text = Files.readString(POINTER);
		}
		catch (IOException e)
		{
			return;
		}

		String[] parts = text.trim().split("\\s+");
		if (parts.length < 4)
			return;

		long x;
		long y;
		long left;
		long right;
		try
		{
			x = Long.parseLong(parts[0]);
			y = Long.parseLong(parts[1]);
			left = Long.parseLong(parts[2]);
			right = Long.parseLong(parts[3]);
		}
		catch (NumberFormatException e)
		{
			return;
		}

		int dx = clamp(x - seenX);
		int dy = clamp(y - seenY);
		int shots = clampCount(left - seenLeft);
		int punches = clampCount(right - seenRight);
		seenX = x;
		seenY = y;
		seenLeft = left;
		seenRight = right;

		if (!listener.gameOn || !listener.mp.life.isAlive)
			return;

		if (dx != 0 || dy != 0)
		{
			int sensitivity = listener.sensitivity;
			listener.mp.rotateYFix(Math.PI * sensitivity / 100000d * dx,
				listener.mp.pMe.x, listener.mp.pMe.y, listener.mp.pMe.z);
			listener.mp.rotateXFix(Math.PI * sensitivity / 200000d * dy,
				listener.mp.pMe.x, listener.mp.pMe.y, listener.mp.pMe.z);
		}
		if (listener.mp.isDebugMode)
		{
			for (int i = 0; i < shots; i++)
				listener.mp.requestDebugKill();
			return;
		}
		for (int i = 0; i < shots; i++)
			listener.mp.shoot();
		for (int i = 0; i < punches; i++)
			listener.mp.hit();
	}

	private static int clamp(long delta)
	{
		if (delta > 2000)
			return 2000;
		if (delta < -2000)
			return -2000;
		return (int) delta;
	}

	private static int clampCount(long delta)
	{
		if (delta <= 0)
			return 0;
		if (delta > 3)
			return 3;
		return (int) delta;
	}
}
