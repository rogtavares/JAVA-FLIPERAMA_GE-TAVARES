package br.com.mvbos.lgj.base;

import java.awt.Font;
import java.awt.Graphics2D;

public class Texto extends Elemento {

	private Font fonte;

	public Texto() {
		fonte = new Font("Tahoma", Font.PLAIN, 16);
	}

	public Texto(Font fonte) {
		this.fonte = fonte;
	}

	public void desenha(Graphics2D g, String texto) {
		desenha(g, texto, getPx(), getPy());
	}

	public void desenha(Graphics2D g, String texto, int px, int py) {
		if (getCor() != null)
			g.setColor(getCor());
		
		g.setFont(fonte);
		g.drawString(texto, px, py);
	}

	/** Desenha o texto centralizado horizontalmente em uma area de largura informada. */
	public void desenhaCentralizado(Graphics2D g, String texto, int larguraArea, int py) {
		desenha(g, texto, (larguraArea - larguraTexto(g, texto)) / 2, py);
	}

	/** Desenha o texto encostado na direita, terminando em xDireita. */
	public void desenhaDireita(Graphics2D g, String texto, int xDireita, int py) {
		desenha(g, texto, xDireita - larguraTexto(g, texto), py);
	}

	public int larguraTexto(Graphics2D g, String texto) {
		return g.getFontMetrics(fonte).stringWidth(texto);
	}

	public Font getFonte() {
		return fonte;
	}

	public void setFonte(Font fonte) {
		this.fonte = fonte;
	}

}
