import java.util.Random;

public class Sound
{
	enum type {GUN, THUNDER, PUNCH, RELOAD, AMMO, ZOMBIE, GUN_PUNCH, SIRAN};

	public Sound(type soundType)
	{
		String file = fileFor(soundType);
		if (Boolean.getBoolean("zombie.hunt.web"))
		{
			WebAudio.emit(file);
			return;
		}
		if (BrowserAudio.enabled())
		{
			BrowserAudio.emit(file);
			return;
		}
		desktopPlay(file);
	}

	private static String fileFor(type soundType)
	{
		return switch (soundType)
		{
			case GUN -> "GunFire.wav";
			case THUNDER -> "Thunder.wav";
			case PUNCH -> "Punch.wav";
			case RELOAD -> "Reload.wav";
			case AMMO -> "Ammo.wav";
			case SIRAN -> "Siran.wav";
			case ZOMBIE -> "Back_Sounds/Sound" + new Random().nextInt(7) + ".wav";
			case GUN_PUNCH -> "GunPunch.wav";
		};
	}

	public static void preload()
	{
		if (Boolean.getBoolean("zombie.hunt.web") || BrowserAudio.enabled())
			return;
		try
		{
			Class.forName("DesktopSound").getMethod("preload").invoke(null);
		}
		catch (Throwable t)
		{
			System.err.println("Could not preload sound: " + t);
		}
	}

	private static void desktopPlay(String file)
	{
		try
		{
			Class.forName("DesktopSound").getMethod("play", String.class).invoke(null, file);
		}
		catch (Throwable t)
		{
			System.err.println("Could not play " + file + ": " + t);
		}
	}
}
