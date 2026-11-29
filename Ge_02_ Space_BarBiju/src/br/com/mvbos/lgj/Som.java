package br.com.mvbos.lgj;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequencer;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

/**
 * Efeitos sonoros e musica de fundo. Os efeitos vem dos arquivos da pasta som/
 * (o de fim de jogo e sintetizado em memoria). Se a maquina nao tiver audio, o
 * jogo continua normalmente, apenas sem som.
 */
public class Som {

	public enum Efeito {
		TIRO, EXPLOSAO, NIVEL, FIM
	}

	private static final float TAXA = 22050f;

	private final Map<Efeito, Clip> clips = new EnumMap<>(Efeito.class);

	private Sequencer sequencer;

	/** Abre um Clip por efeito. Cada um e reaproveitado a cada disparo. */
	public void carregar() {
		registraArquivo(Efeito.TIRO, "som/tiro.wav");
		registraArquivo(Efeito.EXPLOSAO, "som/explosao.wav");
		registraArquivo(Efeito.NIVEL, "som/levelup.wav");
		registraSintetizado(Efeito.FIM, 400, 400, 250, 300, 300, 250, 200, 200, 500);
	}

	public void tocar(Efeito efeito) {
		Clip clip = clips.get(efeito);
		if (clip == null)
			return;

		if (clip.isRunning())
			clip.stop();

		clip.setFramePosition(0);
		clip.start();
	}

	public void iniciarMusica() {
		try {
			sequencer = MidiSystem.getSequencer();
			sequencer.setSequence(MidiSystem.getSequence(new File("som/fundo.mid")));
			sequencer.open();
			sequencer.setLoopCount(Sequencer.LOOP_CONTINUOUSLY);
			sequencer.start();
		} catch (Exception e) {
			System.out.println("Sem musica de fundo: " + e.getMessage());
			sequencer = null;
		}
	}

	public void pararMusica() {
		if (sequencer != null && sequencer.isOpen()) {
			sequencer.stop();
			sequencer.close();
		}
	}

	/** Para a musica e libera as linhas de audio. */
	public void fechar() {
		pararMusica();

		for (Clip clip : clips.values())
			clip.close();

		clips.clear();
	}

	private void registraArquivo(Efeito efeito, String caminho) {
		try {
			Clip clip = AudioSystem.getClip();
			clip.open(AudioSystem.getAudioInputStream(new File(caminho)));
			clips.put(efeito, clip);

		} catch (Exception e) {
			System.out.println("Sem efeito sonoro " + efeito + ": " + e.getMessage());
		}
	}

	/**
	 * @param notas
	 *            trios (frequencia inicial, frequencia final, duracao em ms)
	 */
	private void registraSintetizado(Efeito efeito, double... notas) {
		try {
			byte[] dados = sintetiza(notas);
			AudioFormat formato = new AudioFormat(TAXA, 16, 1, true, false);

			Clip clip = AudioSystem.getClip();
			clip.open(new AudioInputStream(new ByteArrayInputStream(dados), formato, dados.length / 2));
			clips.put(efeito, clip);

		} catch (Exception e) {
			System.out.println("Sem efeito sonoro " + efeito + ": " + e.getMessage());
		}
	}

	/** Gera ondas quadradas com glissando e fade-out curto (evita estalos). */
	private byte[] sintetiza(double[] notas) {
		int total = 0;
		for (int i = 0; i < notas.length; i += 3)
			total += (int) (TAXA * notas[i + 2] / 1000);

		byte[] saida = new byte[total * 2];
		int pos = 0;
		double fase = 0;

		for (int i = 0; i < notas.length; i += 3) {
			int amostras = (int) (TAXA * notas[i + 2] / 1000);

			for (int n = 0; n < amostras; n++) {
				double progresso = (double) n / amostras;
				double freq = notas[i] + (notas[i + 1] - notas[i]) * progresso;
				fase += freq / TAXA;

				double envelope = Math.min(1.0, (amostras - n) / (TAXA * 0.01));
				double onda = (fase % 1.0) < 0.5 ? 1 : -1;
				short valor = (short) (onda * envelope * 0.2 * Short.MAX_VALUE);

				saida[pos++] = (byte) (valor & 0xFF);
				saida[pos++] = (byte) ((valor >> 8) & 0xFF);
			}
		}

		return saida;
	}

}
