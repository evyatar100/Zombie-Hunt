import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;

// Desktop playback stays in its own class so the browser runtime never loads javax.sound.
public final class DesktopSound extends Thread
{
	private static final Map<String, AudioData> CACHE = new HashMap<>();
	private static final String[] FILES = {
		"GunFire.wav", "Thunder.wav", "Punch.wav", "Reload.wav", "Ammo.wav",
		"Siran.wav", "GunPunch.wav", "Back_Sounds/Sound0.wav",
		"Back_Sounds/Sound1.wav", "Back_Sounds/Sound2.wav",
		"Back_Sounds/Sound3.wav", "Back_Sounds/Sound4.wav",
		"Back_Sounds/Sound5.wav", "Back_Sounds/Sound6.wav"
	};
	private final String soundFile;

	private static final class AudioData
	{
		final AudioFormat format;
		final byte[] samples;

		AudioData(AudioFormat format, byte[] samples)
		{
			this.format = format;
			this.samples = samples;
		}
	}

	private DesktopSound(String soundFile)
	{
		this.soundFile = soundFile;
		setDaemon(true);
		start();
	}

	public static void play(String file)
	{
		new DesktopSound(file);
	}

	private static AudioData load(String file) throws Exception
	{
		try (InputStream resource = Resources.open("sounds/" + file);
			BufferedInputStream buffered = new BufferedInputStream(resource);
			AudioInputStream original = AudioSystem.getAudioInputStream(buffered))
		{
			AudioFormat input = original.getFormat();
			AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
				input.getSampleRate(), 16, input.getChannels(), input.getChannels() * 2,
				input.getSampleRate(), false);
			try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, original))
			{
				return new AudioData(pcm, decoded.readAllBytes());
			}
		}
	}

	private static AudioData cached(String file) throws Exception
	{
		synchronized (CACHE)
		{
			AudioData data = CACHE.get(file);
			if (data == null)
			{
				data = load(file);
				CACHE.put(file, data);
			}
			return data;
		}
	}

	public static void preload()
	{
		for (String file : FILES)
		{
			try { cached(file); }
			catch (Throwable t)
			{
				System.err.println("Could not load " + file + ": " + t);
			}
		}
	}

	public void run()
	{
		Clip clip = null;
		try
		{
			AudioData data = cached(soundFile);
			clip = AudioSystem.getClip();
			clip.open(data.format, data.samples, 0, data.samples.length);
			CountDownLatch finished = new CountDownLatch(1);
			clip.addLineListener(event -> {
				if (event.getType() == LineEvent.Type.STOP)
					finished.countDown();
			});
			clip.start();
			finished.await(Math.max(500, clip.getMicrosecondLength() / 1000 + 1000), TimeUnit.MILLISECONDS);
		}
		catch (Throwable t)
		{
			if (t instanceof InterruptedException)
				Thread.currentThread().interrupt();
			System.err.println("Could not play " + soundFile + ": " + t);
		}
		finally
		{
			if (clip != null)
				clip.close();
		}
	}
}
