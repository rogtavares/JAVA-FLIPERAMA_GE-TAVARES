package br.com.mvbos.lgj;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import br.com.mvbos.lgj.Invader.Tipos;
import br.com.mvbos.lgj.base.CenarioPadrao;
import br.com.mvbos.lgj.base.Menu;
import br.com.mvbos.lgj.base.Texto;
import br.com.mvbos.lgj.base.Util;

public class InicioCenario extends CenarioPadrao {

	private static final String[] VIDAS = { "3", "5", "7" };

	/** Quadros entre uma troca e outra da animacao dos invasores */
	private static final int QUADROS_ANIMACAO = 10;

	public InicioCenario(int largura, int altura) {
		super(largura, altura);
	}

	private Menu menuJogo;

	private Texto titulo = new Texto(new Font("Tahoma", Font.BOLD, 44));
	private Texto assinatura = new Texto(new Font("Tahoma", Font.BOLD, 20));
	private Texto tabela = new Texto(new Font("Tahoma", Font.BOLD, 16));
	private Texto instrucao = new Texto(new Font("Tahoma", Font.PLAIN, 14));

	private Invader[] vitrine;

	private int quadro;

	@Override
	public void carregar() {

		titulo.setCor(Color.GREEN);
		assinatura.setCor(Color.YELLOW);
		tabela.setCor(Color.WHITE);
		instrucao.setCor(Color.LIGHT_GRAY);

		menuJogo = new Menu("Vidas");
		menuJogo.addOpcoes(VIDAS);
		menuJogo.setOpcaoId(indiceDeVidas(Jogo.vidasIniciais)); // Lembra a escolha ao voltar da partida

		Util.centraliza(menuJogo, largura, altura);
		menuJogo.setPy(altura / 2 + 70);

		menuJogo.setAtivo(true);
		menuJogo.setSelecionado(true);

		// Tabela de pontos: um de cada tipo de invasor
		vitrine = new Invader[] { new Invader(Tipos.PEQUENO), new Invader(Tipos.MEDIO), new Invader(Tipos.GRANDE),
				new Invader(Tipos.CHEFE) };

		int y = 205;
		for (Invader inv : vitrine) {
			inv.setAtivo(true);
			inv.setPx(largura / 2 - 80);
			inv.setPy(y);
			y += 40;
		}
	}

	private int indiceDeVidas(int vidas) {
		for (int i = 0; i < VIDAS.length; i++) {
			if (Integer.parseInt(VIDAS[i]) == vidas)
				return i;
		}

		return 1;
	}

	@Override
	public void descarregar() {
		Jogo.vidasIniciais = Integer.parseInt(VIDAS[menuJogo.getOpcaoId()]);
	}

	@Override
	public void atualizar() {
		if (Jogo.controleTecla[Jogo.Tecla.ESQUERDA.ordinal()] || Jogo.controleTecla[Jogo.Tecla.DIREITA.ordinal()]) {
			menuJogo.setTrocaOpcao(Jogo.controleTecla[Jogo.Tecla.ESQUERDA.ordinal()]);
		}

		Jogo.liberaTeclas();

		// Anima os invasores da tabela
		if (++quadro % QUADROS_ANIMACAO == 0) {
			for (Invader inv : vitrine)
				inv.atualiza();
		}
	}

	@Override
	public void desenhar(Graphics2D g) {
		titulo.desenhaCentralizado(g, "SPACE BARBIJU", largura, 120);
		assinatura.desenhaCentralizado(g, "GE Tavares", largura, 155);

		String[] pontos = { "= 300", "= 200", "= 100", "= 1000" };
		for (int i = 0; i < vitrine.length; i++) {
			vitrine[i].desenha(g);
			tabela.desenha(g, pontos[i] + " pontos", largura / 2 - 20, vitrine[i].getPy() + 17);
		}

		menuJogo.desenha(g);

		int y = altura / 2 + 130;
		String[] linhas = { "← →  escolhe a quantidade de vidas", "← →  move o tanque   ESPAÇO  atira",
				"ENTER  inicia / pausa   ESC  volta ao menu" };

		for (String linha : linhas) {
			instrucao.desenhaCentralizado(g, linha, largura, y);
			y += 24;
		}
	}

}
