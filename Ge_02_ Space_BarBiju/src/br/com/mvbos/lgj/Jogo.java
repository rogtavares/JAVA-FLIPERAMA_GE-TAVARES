package br.com.mvbos.lgj;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.image.BufferedImage;

import javax.swing.JFrame;
import javax.swing.JPanel;

import br.com.mvbos.lgj.base.CenarioPadrao;

public class Jogo extends JFrame {

	private static final long serialVersionUID = 1L;

	private static final int FPS = 1000 / 20;

	private static final int JANELA_ALTURA = 680;

	private static final int JANELA_LARGURA = 540;

	private JPanel tela;

	private Graphics2D g2d;

	private BufferedImage buffer;

	private CenarioPadrao cenario;

	public enum Tecla {
		CIMA, BAIXO, ESQUERDA, DIREITA, BA, BB, ESPACO
	}

	public static boolean[] controleTecla = new boolean[Tecla.values().length];

	public static void liberaTeclas() {
		for (int i = 0; i < controleTecla.length; i++) {
			controleTecla[i] = false;
		}
	}

	private void setaTecla(int tecla, boolean pressionada) {
		switch (tecla) {
		case KeyEvent.VK_UP:
		case KeyEvent.VK_W:
			controleTecla[Tecla.CIMA.ordinal()] = pressionada;
			break;
		case KeyEvent.VK_DOWN:
		case KeyEvent.VK_S:
			controleTecla[Tecla.BAIXO.ordinal()] = pressionada;
			break;
		case KeyEvent.VK_LEFT:
		case KeyEvent.VK_A:
			controleTecla[Tecla.ESQUERDA.ordinal()] = pressionada;
			break;
		case KeyEvent.VK_RIGHT:
		case KeyEvent.VK_D:
			controleTecla[Tecla.DIREITA.ordinal()] = pressionada;
			break;

		case KeyEvent.VK_ESCAPE:
			controleTecla[Tecla.BB.ordinal()] = pressionada;
			break;

		case KeyEvent.VK_SPACE:
			controleTecla[Tecla.ESPACO.ordinal()] = pressionada;
			break;

		case KeyEvent.VK_ENTER:
		case KeyEvent.VK_P:
			controleTecla[Tecla.BA.ordinal()] = pressionada;
		}
	}

	/** Quantidade de vidas escolhida no menu */
	public static int vidasIniciais = 5;

	public static boolean pausado;

	/** Pedido (feito pelo cenario) para voltar ao menu no proximo quadro. */
	private static boolean voltarMenu;

	/**
	 * Pede para o jogo trocar para o menu inicial. A troca acontece no inicio
	 * do proximo quadro, nunca no meio da atualizacao do cenario atual.
	 */
	public static void voltarAoMenu() {
		voltarMenu = true;
	}

	public Jogo() {
		super("Fliperama GE Tavares - Space BarBiju");

		this.addKeyListener(new KeyListener() {

			@Override
			public void keyTyped(KeyEvent e) {
			}

			@Override
			public void keyReleased(KeyEvent e) {
				setaTecla(e.getKeyCode(), false);
			}

			@Override
			public void keyPressed(KeyEvent e) {
				setaTecla(e.getKeyCode(), true);
			}
		});

		buffer = new BufferedImage(JANELA_LARGURA, JANELA_ALTURA, BufferedImage.TYPE_INT_RGB);

		g2d = buffer.createGraphics();
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		tela = new JPanel() {
			private static final long serialVersionUID = 1L;

			@Override
			public void paintComponent(Graphics g) {
				g.drawImage(buffer, 0, 0, null);
			}

			@Override
			public Dimension getPreferredSize() {
				return new Dimension(JANELA_LARGURA, JANELA_ALTURA);
			}

			@Override
			public Dimension getMinimumSize() {
				return getPreferredSize();
			}
		};

		getContentPane().add(tela);

		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setResizable(false);
		pack();
		setLocationRelativeTo(null);
		setVisible(true);
		tela.repaint();
	}

	private void carregarMenu() {
		if (cenario != null)
			cenario.descarregar();

		pausado = false;
		voltarMenu = false;
		liberaTeclas();

		cenario = new InicioCenario(tela.getWidth(), tela.getHeight());
		cenario.carregar();
	}

	private void carregarPartida() {
		cenario.descarregar();
		cenario = null;

		pausado = false;
		voltarMenu = false;
		liberaTeclas();

		cenario = new JogoCenario(tela.getWidth(), tela.getHeight());
		cenario.carregar();
	}

	public void iniciarJogo() {
		long prxAtualizacao = 0;

		while (true) {
			long agora = System.currentTimeMillis();

			if (agora < prxAtualizacao) {
				// Espera o proximo quadro sem gastar processador
				try {
					Thread.sleep(Math.min(prxAtualizacao - agora, 5));
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					return;
				}

				continue;
			}

			g2d.setColor(Color.BLACK);
			g2d.fillRect(0, 0, JANELA_LARGURA, JANELA_ALTURA);

			boolean noMenu = cenario instanceof InicioCenario;
			boolean fimDeJogo = !noMenu && ((JogoCenario) cenario).isFimDeJogo();
			boolean podeSair = fimDeJogo && ((JogoCenario) cenario).podeSair();

			if (voltarMenu) {
				carregarMenu();

			} else if (controleTecla[Tecla.BA.ordinal()] || (controleTecla[Tecla.ESPACO.ordinal()] && (noMenu || podeSair))) {
				// Pressionou enter (ou espaco no menu e na tela final)
				if (noMenu || podeSair)
					carregarPartida();
				else if (!fimDeJogo)
					pausado = !pausado;

				liberaTeclas();

			} else if (controleTecla[Tecla.BB.ordinal()]) {
				// Pressionou ESC
				if (!noMenu)
					carregarMenu();

				liberaTeclas();
			}

			if (!pausado)
				cenario.atualizar();

			cenario.desenhar(g2d);

			if (pausado) {
				g2d.setColor(Color.WHITE);
				g2d.drawString("Pausado", tela.getWidth() / 2 - 30, tela.getHeight() / 2);
			}

			tela.repaint();
			prxAtualizacao = agora + FPS;
		}
	}

	public static void main(String[] args) {
		Jogo jogo = new Jogo();
		jogo.carregarMenu();
		jogo.iniciarJogo();
	}

}
