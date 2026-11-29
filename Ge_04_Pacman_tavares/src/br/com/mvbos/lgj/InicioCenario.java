package br.com.mvbos.lgj;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import br.com.mvbos.lgj.JogoCenario.Direcao;
import br.com.mvbos.lgj.Pizza.Modo;
import br.com.mvbos.lgj.base.CenarioPadrao;
import br.com.mvbos.lgj.base.Menu;
import br.com.mvbos.lgj.base.Texto;
import br.com.mvbos.lgj.base.Util;

public class InicioCenario extends CenarioPadrao {

	private static final int TAMANHO_PERSONAGEM = 32;

	public InicioCenario(int largura, int altura) {
		super(largura, altura);
	}

	private Menu menuJogo;

	private Texto titulo = new Texto(new Font("Tahoma", Font.BOLD, 52));
	private Texto assinatura = new Texto(new Font("Tahoma", Font.BOLD, 20));
	private Texto instrucao = new Texto(new Font("Tahoma", Font.PLAIN, 14));

	private Pizza[] vitrine;

	@Override
	public void carregar() {

		titulo.setCor(Color.YELLOW);
		assinatura.setCor(Color.WHITE);
		instrucao.setCor(Color.LIGHT_GRAY);

		menuJogo = new Menu("Fome");
		menuJogo.addOpcoes("Sem", "Pouca", "Muita");
		menuJogo.setOpcaoId(Jogo.nivel); // Lembra a escolha ao voltar da partida

		Util.centraliza(menuJogo, largura, altura);

		menuJogo.setPy(altura / 2 + 10);

		menuJogo.setAtivo(true);
		menuJogo.setSelecionado(true);

		// Pac-Man perseguindo fantasmas assustados
		vitrine = new Pizza[4];
		Color[] cores = { Color.YELLOW, Color.RED, Color.PINK, Color.CYAN };
		int espaco = TAMANHO_PERSONAGEM + 12;
		int inicio = (largura - (vitrine.length * espaco - 12)) / 2;

		for (int i = 0; i < vitrine.length; i++) {
			vitrine[i] = new Pizza(inicio + i * espaco, 195 - JogoCenario.ESPACO_TOPO, TAMANHO_PERSONAGEM,
					TAMANHO_PERSONAGEM);
			vitrine[i].setCor(cores[i]);
			vitrine[i].setDirecao(Direcao.LESTE);
			vitrine[i].setModo(i == 0 ? Modo.CACANDO : Modo.FUGINDO);
		}

		vitrine[0].setJogador(true);
	}

	@Override
	public void descarregar() {
		Jogo.nivel = menuJogo.getOpcaoId();
	}

	@Override
	public void atualizar() {
		if (Jogo.controleTecla[Jogo.Tecla.CIMA.ordinal()] || Jogo.controleTecla[Jogo.Tecla.BAIXO.ordinal()]) {

		} else if (Jogo.controleTecla[Jogo.Tecla.ESQUERDA.ordinal()] || Jogo.controleTecla[Jogo.Tecla.DIREITA.ordinal()]) {
			menuJogo.setTrocaOpcao(Jogo.controleTecla[Jogo.Tecla.ESQUERDA.ordinal()]);

		}

		Jogo.liberaTeclas();

		vitrine[0].animar();
	}

	@Override
	public void desenhar(Graphics2D g) {
		titulo.desenhaCentralizado(g, "PAC-MAN", largura, 140);
		assinatura.desenhaCentralizado(g, "GE Tavares", largura, 175);

		for (Pizza el : vitrine)
			el.desenha(g);

		menuJogo.desenha(g);

		int y = altura / 2 + 90;
		String[] linhas = { "← →  escolhe a fome dos fantasmas", "ENTER  inicia / pausa", "SETAS ou WASD  movem o Pac-Man",
				"ESC  volta ao menu" };

		for (String linha : linhas) {
			instrucao.desenhaCentralizado(g, linha, largura, y);
			y += 24;
		}
	}

}
