package br.com.mvbos.lgj;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequencer;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.Clip;
import javax.sound.sampled.AudioSystem;

/**
 * Efeitos sonoros (sintetizados em memoria, sem arquivos extras) e musica de
 * fundo. Se a maquina nao tiver audio, o jogo continua normalmente, apenas
 * sem som.
 */
public class Som {

	public enum Efeito {
		PASTILHA_A, PASTILHA_B, SUPER, FANTASMA, MORTE, VITORIA, FIM
	}

	private static final float TAXA = 22050f;

	private final Map<Efeito, Clip> clips = new EnumMap<>(Efeito.class);

	private Sequencer sequencer;

	/** Cria um Clip por efeito. Cada um e reaproveitado a cada disparo. */
	public void carregar() {
		registra(Efeito.PASTILHA_A, 300, 600, 70);
		registra(Efeito.PASTILHA_B, 600, 300, 70);
		registra(Efeito.SUPER, 300, 900, 220);
		registra(Efeito.FANTASMA, 200, 1200, 180);
		registra(Efeito.MORTE, 900, 500, 200, 500, 200, 300, 200, 80, 300);
		registra(Efeito.VITORIA, 523, 523, 130, 659, 659, 130, 784, 784, 130, 1047, 1047, 300);
		registra(Efeito.FIM, 400, 400, 250, 300, 300, 250, 200, 200, 500);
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

	/**
	 * @param notas
	 *            trios (frequencia inicial, frequencia final, duracao em ms)
	 */
	private void registra(Efeito efeito, double... notas) {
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
