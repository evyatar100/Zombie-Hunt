import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;

// The page plays these cues with HTML audio. Writing is optional; a failure stays silent.
public final class WebAudio
{
	private static final int MAX_EVENTS = 16;
	private static final Path OUTPUT = Path.of("/files/zombie-hunt/audio.txt");
	private static final ArrayDeque<String> events = new ArrayDeque<>();
	private static long sequence;
	private static boolean warned;

	private WebAudio() {}

	public static synchronized void emit(String soundFile)
	{
		events.addLast(++sequence + "\t" + soundFile);
		while (events.size() > MAX_EVENTS)
			events.removeFirst();
		try
		{
			Path directory = OUTPUT.getParent();
			if (directory != null)
				Files.createDirectories(directory);
			Files.writeString(OUTPUT, String.join("\n", events));
		}
		catch (IOException e)
		{
			if (!warned)
			{
				System.err.println("Browser sound skipped: " + e);
				warned = true;
			}
		}
	}
}
