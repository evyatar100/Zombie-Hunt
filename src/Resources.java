import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Resources
{
	private Resources() {}

	public static InputStream open(String name) throws IOException
	{
		// CheerpJ serves this tree at /app/files when the site is the origin root.
		if (Boolean.getBoolean("zombie.hunt.web"))
		{
			Path hosted = Path.of("/app/files").resolve(name);
			try
			{
				if (Files.exists(hosted))
					return Files.newInputStream(hosted);
			}
			catch (Exception ignored) {}
		}

		InputStream bundled = Resources.class.getResourceAsStream("/assets/" + name);
		if (bundled != null)
			return bundled;

		// Source-tree and Docker development builds.
		return Files.newInputStream(Path.of("files", name));
	}
}
