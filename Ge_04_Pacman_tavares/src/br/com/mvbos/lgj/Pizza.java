package br.com.mvbos.lgj;

import java.awt.Color;
import java.awt.Graphics2D;

import br.com.mvbos.lgj.JogoCenario.Direcao;
import br.com.mvbos.lgj.base.Elemento;

/**
 * Personagem do labirinto: o jogador (Pac-Man) ou um fantasma.
 */
public class Pizza extends Elemento {

	public enum Modo {
		PRESO, ATIVO, INATIVO, FANTASMA, CACANDO, FUGINDO;
	}

	private static final Color COR_ASSUSTADO = new Color(70, 110, 255);

	private int dx, dy;
	private Modo modo = Modo.PRESO;
	private Direcao direcao = Direcao.OESTE;

	private boolean jogador;
	private boolean piscando;
	private int quadro;

	public Pizza(int px, int py, int largura, int altura) {
		super(px, py, largura, altura);
	}

	@Override
	public void atualiza() {
		incPx(getVel() * getDx());
		incPy(getVel() * getDy());

		if (dx != 0 || dy != 0)
			animar();
	}

	/** Avanca a animacao (boca do Pac-Man). */
	public void animar() {
		quadro++;
	}

	@Override
	public void desenha(Graphics2D g) {
		int x = getPx();
		int y = getPy() + JogoCenario.ESPACO_TOPO;

		if (jogador)
			desenhaJogador(g, x, y);
		else
			desenhaFantasma(g, x, y);
	}

	private void desenhaJogador(Graphics2D g, int x, int y) {
		int fase = quadro % 8;
		int abertura = 4 + (fase < 4 ? fase : 8 - fase) * 10;

		int base;
		switch (direcao) {
		case LESTE:
			base = 0;
			break;
		case NORTE:
			base = 90;
			break;
		case SUL:
			base = 270;
			break;
		default:
			base = 180;
		}

		g.setColor(getCor());
		g.fillArc(x, y, getLargura(), getAltura(), base + abertura, 360 - 2 * abertura);
	}

	private void desenhaFantasma(Graphics2D g, int x, int y) {
		int l = getLargura();
		int a = getAltura();
		int olho = Math.max(3, l * 3 / 8);

		if (modo != Modo.FANTASMA) {
			if (modo == Modo.FUGINDO)
				g.setColor(piscando ? Color.WHITE : COR_ASSUSTADO);
			else
				g.setColor(getCor());

			// Cabeca, corpo e barra ondulada
			g.fillArc(x, y, l, a, 0, 180);
			g.fillRect(x, y + a / 2, l, a / 2 - 3);

			for (int i = 0; i < 3; i++) {
				int x0 = x + i * l / 3;
				int x1 = x + (i + 1) * l / 3;
				g.fillPolygon(new int[] { x0, (x0 + x1) / 2, x1 }, new int[] { y + a - 3, y + a, y + a - 3 }, 3);
			}
		}

		if (modo == Modo.FUGINDO) {
			// Olhos de susto
			g.setColor(piscando ? COR_ASSUSTADO : Color.WHITE);
			g.fillRect(x + l / 4, y + a / 4, 3, 3);
			g.fillRect(x + l - l / 4 - 3, y + a / 4, 3, 3);
			return;
		}

		// Olhos acompanham a direcao
		int ox = direcao == Direcao.LESTE ? 1 : direcao == Direcao.OESTE ? -1 : 0;
		int oy = direcao == Direcao.SUL ? 1 : direcao == Direcao.NORTE ? -1 : 0;
		int[] olhosX = { x + 1, x + l - olho - 1 };

		for (int olhoX : olhosX) {
			g.setColor(Color.WHITE);
			g.fillOval(olhoX, y + a / 4, olho, olho);
			g.setColor(Color.BLUE);
			g.fillOval(olhoX + olho / 4 + ox, y + a / 4 + olho / 4 + oy, olho / 2, olho / 2);
		}
	}

	public int getDx() {
		return dx;
	}

	public void setDx(int dx) {
		this.dx = dx;
	}

	public int getDy() {
		return dy;
	}

	public void setDy(int dy) {
		this.dy = dy;
	}

	public Direcao getDirecao() {
		return direcao;
	}

	public void setDirecao(Direcao direcao) {
		this.direcao = direcao;
	}

	public Modo getModo() {
		return modo;
	}

	public void setModo(Modo modo) {
		this.modo = modo;
	}

	public boolean isJogador() {
		return jogador;
	}

	public void setJogador(boolean jogador) {
		this.jogador = jogador;
	}

	public void setPiscando(boolean piscando) {
		this.piscando = piscando;
	}

}
