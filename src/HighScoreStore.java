import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public final class HighScoreStore
{
	private HighScoreStore() {}

	private static boolean web()
	{
		return Boolean.getBoolean("zombie.hunt.web");
	}

	public static Path path()
	{
		if (web())
			return Path.of("/files/zombie-hunt/scores.dat");

		Path home = Path.of(System.getProperty("user.home"));
		String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
		if (os.contains("mac"))
			return home.resolve("Library/Application Support/Zombie Hunt/scores.dat");
		if (os.contains("win"))
		{
			String appData = System.getenv("APPDATA");
			Path base = appData == null || appData.isBlank()
				? home.resolve("AppData/Roaming") : Path.of(appData);
			return base.resolve("Zombie Hunt/scores.dat");
		}
		String xdgData = System.getenv("XDG_DATA_HOME");
		Path base = xdgData != null && Path.of(xdgData).isAbsolute()
			? Path.of(xdgData) : home.resolve(".local/share");
		return base.resolve("zombie-hunt/scores.dat");
	}

	public static int load()
	{
		try
		{
			Path current = path();
			if (Files.exists(current))
				return read(current);

			Path[] seeds = web()
				? new Path[] {Path.of("/app/files/scores.dat"), Path.of("files", "scores.dat")}
				: new Path[] {Path.of("files", "scores.dat")};
			for (Path legacy : seeds)
			{
				if (!Files.exists(legacy))
					continue;
				int score = read(legacy);
				save(score);
				return score;
			}
		}
		catch (Exception e)
		{
			System.err.println("Could not load high score: " + e);
		}
		return 0;
	}

	private static int read(Path file)
	{
		try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(file)))
		{
			Object value = input.readObject();
			return value instanceof Integer ? Math.max(0, (Integer) value) : 0;
		}
		catch (IOException | ClassNotFoundException e)
		{
			System.err.println("Could not read high score from " + file + ": " + e);
			return 0;
		}
	}

	public static void save(int score)
	{
		Path target = path();
		try
		{
			writeAtomically(target, score);
		}
		catch (Exception atomicFailure)
		{
			try
			{
				Path directory = target.getParent();
				if (directory != null)
					Files.createDirectories(directory);
				try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(target)))
				{
					output.writeObject(Math.max(0, score));
				}
			}
			catch (Exception e)
			{
				System.err.println("Could not save high score to " + target + ": " + e);
			}
		}
	}

	private static void writeAtomically(Path target, int score) throws IOException
	{
		Path temporary = null;
		try
		{
			Path directory = target.getParent();
			if (directory != null)
				Files.createDirectories(directory);
			temporary = Files.createTempFile(directory, "scores-", ".tmp");
			try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(temporary)))
			{
				output.writeObject(Math.max(0, score));
			}
			try
			{
				Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
					StandardCopyOption.REPLACE_EXISTING);
			}
			catch (AtomicMoveNotSupportedException e)
			{
				Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
			}
			temporary = null;
		}
		finally
		{
			if (temporary != null)
			{
				try { Files.deleteIfExists(temporary); }
				catch (IOException ignored) {}
			}
		}
	}
}
