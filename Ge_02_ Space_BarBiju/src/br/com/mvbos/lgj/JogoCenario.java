package br.com.mvbos.lgj;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.Random;

import br.com.mvbos.lgj.Invader.Tipos;
import br.com.mvbos.lgj.Som.Efeito;
import br.com.mvbos.lgj.base.CenarioPadrao;
import br.com.mvbos.lgj.base.Elemento;
import br.com.mvbos.lgj.base.Texto;
import br.com.mvbos.lgj.base.Util;

public class JogoCenario extends CenarioPadrao {

	public enum Estado {
		JOGANDO, NIVEL, PERDEU
	}

	/** Duracao da tela de transicao entre niveis, em quadros */
	private static final int QUADROS_TRANSICAO = 30;

	/** Depois do game over, as teclas ficam travadas por este tempo (evita reiniciar sem querer) */
	private static final int QUADROS_BLOQUEIO_FIM = 20;

	/** Tempo da tela final antes de voltar sozinho ao menu */
	private static final int QUADROS_TELA_FIM = 150;

	/** Maior pontuacao da sessao */
	private static int recorde;

	private Estado estado = Estado.JOGANDO;

	private boolean invadido;

	// Elementos do jogo

	private int vidas;

	// Desenharemos mais dois tanques na base da tela
	private Elemento vida = new Tanque();

	private Elemento tiroTanque;

	private Elemento tiroChefe;

	private Elemento[] tiros = new Tiro[3];

	private Texto texto = new Texto();
	private Texto textoHud = new Texto(new Font("Tahoma", Font.BOLD, 14));
	private Texto textoTitulo = new Texto(new Font("Tahoma", Font.BOLD, 28));

	private Invader chefe;

	private Elemento tanque;

	private Invader[][] invasores = new Invader[11][5];

	// Uma formacao diferente por nivel (repete em ciclo apos a ultima)
	private Invader.Tipos[][] formacoes = {
		{ Tipos.PEQUENO, Tipos.MEDIO, Tipos.MEDIO, Tipos.GRANDE, Tipos.GRANDE },
		{ Tipos.GRANDE, Tipos.GRANDE, Tipos.MEDIO, Tipos.MEDIO, Tipos.PEQUENO },
		{ Tipos.MEDIO, Tipos.PEQUENO, Tipos.GRANDE, Tipos.PEQUENO, Tipos.MEDIO },
		{ Tipos.GRANDE, Tipos.MEDIO, Tipos.PEQUENO, Tipos.MEDIO, Tipos.GRANDE },
	};

	//
	private int linhaBase = 60;

	// Controle do espacamento entre os inimigos e outros elementos
	private int espacamento = 15;

	// Contador de inimigos destruidos
	private int destruidos = 0;

	private int dir;

	private int totalInimigos;

	private int contadorEspera;

	private boolean novaLinha;

	private boolean moverInimigos;

	private int contador;

	private int pontos;

	private int recordeInicial;

	private int level = 1;

	private int temporizadorTransicao;

	private int temporizadorFim;

	private Random rand = new Random();

	private Som som = new Som();

	public JogoCenario(int largura, int altura) {
		super(largura, altura);
	}

	@Override
	public void carregar() {
		vidas = Jogo.vidasIniciais;
		recordeInicial = recorde;

		textoHud.setCor(Color.WHITE);
		texto.setCor(Color.WHITE);

		carregarNivel();

		som.carregar();
		som.iniciarMusica();
	}

	@Override
	public void descarregar() {
		som.fechar();
	}

	/** Monta (ou remonta, a cada nivel) o tanque, os tiros e a formacao de invasores. */
	private void carregarNivel() {

		tanque = new Tanque();
		tanque.setVel(3);
		tanque.setAtivo(true);
		tanque.setPx(largura / 2 - tanque.getLargura() / 2);
		tanque.setPy(altura - tanque.getAltura() - linhaBase);

		tiroTanque = new Tiro();
		tiroTanque.setVel(-15);

		chefe = new Invader(Invader.Tipos.CHEFE);

		tiroChefe = new Tiro(true);
		tiroChefe.setVel(20);
		tiroChefe.setAltura(15);

		for (int i = 0; i < tiros.length; i++) {
			tiros[i] = new Tiro(true);
		}

		Invader.Tipos[] tipoPorLinha = formacoes[(level - 1) % formacoes.length];

		for (int i = 0; i < invasores.length; i++) {
			for (int j = 0; j < invasores[i].length; j++) {
				Invader e = new Invader(tipoPorLinha[j]);

				e.setAtivo(true);

				e.setPx(i * e.getLargura() + (i + 1) * espacamento);
				e.setPy(j * e.getAltura() + j * espacamento + linhaBase);

				invasores[i][j] = e;
			}
		}

		// Estado da rodada: sempre recomeca zerado
		dir = 1;
		novaLinha = false;
		moverInimigos = false;
		contador = 0;
		destruidos = 0;

		totalInimigos = invasores.length * invasores[0].length;

		contadorEspera = Math.max(3, totalInimigos / level);
	}

	/** O jogo acabou e a tela final esta sendo exibida. */
	public boolean isFimDeJogo() {
		return estado == Estado.PERDEU;
	}

	/** Passado o bloqueio inicial, o jogador pode reiniciar ou sair da tela final. */
	public boolean podeSair() {
		return estado == Estado.PERDEU && temporizadorFim > QUADROS_BLOQUEIO_FIM;
	}

	@Override
	public void atualizar() {

		if (estado == Estado.PERDEU) {
			// Tela final: volta sozinha ao menu depois de alguns segundos
			if (++temporizadorFim > QUADROS_TELA_FIM)
				Jogo.voltarAoMenu();

			return;
		}

		if (estado == Estado.NIVEL) {
			if (--temporizadorTransicao <= 0) {
				level++;
				estado = Estado.JOGANDO;
				carregarNivel();
			}

			return;
		}

		if (destruidos == totalInimigos) {
			estado = Estado.NIVEL;
			temporizadorTransicao = QUADROS_TRANSICAO;
			som.tocar(Efeito.NIVEL);
			return;
		}

		if (contador > contadorEspera) {
			moverInimigos = true;
			contador = 0;
			contadorEspera = Math.max(3, totalInimigos - destruidos - level * level * 3);

		} else {
			contador++;
		}

		if (tanque.isAtivo()) {
			if (Jogo.controleTecla[Jogo.Tecla.ESQUERDA.ordinal()]) {
				tanque.setPx(tanque.getPx() - tanque.getVel());

			} else if (Jogo.controleTecla[Jogo.Tecla.DIREITA.ordinal()]) {
				tanque.setPx(tanque.getPx() + tanque.getVel());
			}

			// O tanque nao sai da tela
			if (tanque.getPx() < 0)
				tanque.setPx(0);
			else if (tanque.getPx() + tanque.getLargura() > largura)
				tanque.setPx(largura - tanque.getLargura());
		}

		// Pressionou espaco, adiciona tiro
		if (Jogo.controleTecla[Jogo.Tecla.ESPACO.ordinal()] && !tiroTanque.isAtivo()) {
			tiroTanque.setPx(tanque.getPx() + tanque.getLargura() / 2 - tiroTanque.getLargura() / 2);
			tiroTanque.setPy(tanque.getPy() - tiroTanque.getAltura());
			tiroTanque.setAtivo(true);
			som.tocar(Efeito.TIRO);
		}

		if (chefe.isAtivo()) {
			chefe.incPx(tanque.getVel() - 1);

			if (!tiroChefe.isAtivo() && Util.colideX(chefe, tanque)) {
				addTiroInimigo(chefe, tiroChefe);
			}

			if (chefe.getPx() > largura) {
				chefe.setAtivo(false);
			}
		}

		boolean colideBordas = false;

		// Percorrendo primeiro as linhas, de baixo para cima
		for (int j = invasores[0].length - 1; j >= 0; j--) {

			// Depois as colunas
			for (int i = 0; i < invasores.length; i++) {

				Invader inv = invasores[i][j];

				if (!inv.isAtivo()) {
					continue;
				}

				if (Util.colide(tiroTanque, inv)) {
					inv.setAtivo(false);
					tiroTanque.setAtivo(false);
					som.tocar(Efeito.EXPLOSAO);

					destruidos++;
					somaPontos(inv.getPremio() * level);

					continue;
				}

				if (moverInimigos) {

					inv.atualiza();

					if (novaLinha) {
						inv.setPy(inv.getPy() + inv.getAltura() + espacamento);

						// Chegou na linha do tanque: a Terra foi invadida
						if (inv.getPy() + inv.getAltura() >= tanque.getPy())
							invadido = true;

					} else {
						inv.incPx(espacamento * dir);
					}

					if (!novaLinha && !colideBordas) {
						int pxEsq = inv.getPx() - espacamento;
						int pxDir = inv.getPx() + inv.getLargura() + espacamento;

						if (pxEsq <= 0 || pxDir >= largura)
							colideBordas = true;
					}

					if (!tiros[0].isAtivo() && inv.getPx() < tanque.getPx()) {
						addTiroInimigo(inv, tiros[0]);

					} else if (!tiros[1].isAtivo() && inv.getPx() > tanque.getPx() && inv.getPx() < tanque.getPx() + tanque.getLargura()) {
						addTiroInimigo(inv, tiros[1]);

					} else if (!tiros[2].isAtivo() && inv.getPx() > tanque.getPx()) {
						addTiroInimigo(inv, tiros[2]);

					}

					if (!chefe.isAtivo() && rand.nextInt(500) == destruidos) {
						chefe.setPx(0);
						chefe.setAtivo(true);

					}

				}
			}
		}

		if (moverInimigos && novaLinha) {
			dir *= -1;
			novaLinha = false;

		} else if (moverInimigos && colideBordas) {
			novaLinha = true;
		}

		moverInimigos = false;

		if (invadido) {
			vidas = 0;
			terminar();
			return;
		}

		if (tiroTanque.isAtivo()) {
			tiroTanque.incPy(tiroTanque.getVel());

			if (Util.colide(tiroTanque, chefe)) {
				somaPontos(chefe.getPremio() * level);
				chefe.setAtivo(false);
				tiroTanque.setAtivo(false);
				som.tocar(Efeito.EXPLOSAO);

			} else if (tiroTanque.getPy() < 0) {
				tiroTanque.setAtivo(false);
			}
		}

		if (tiroChefe.isAtivo()) {
			tiroChefe.incPy(tiroChefe.getVel());

			if (Util.colide(tiroChefe, tanque)) {
				tiroChefe.setAtivo(false);
				perdeVida();

			} else if (tiroChefe.getPy() > altura - linhaBase - tiroChefe.getAltura()) {
				tiroChefe.setAtivo(false);
			}
		}

		for (int i = 0; i < tiros.length; i++) {
			if (tiros[i].isAtivo()) {
				tiros[i].incPy(+10);

				if (Util.colide(tiros[i], tanque)) {
					tiros[i].setAtivo(false);
					perdeVida();

				} else if (tiros[i].getPy() > altura - linhaBase - tiros[i].getAltura())
					tiros[i].setAtivo(false);
			}
		}

		tanque.atualiza();
		chefe.atualiza();
	}

	private void perdeVida() {
		if (estado == Estado.PERDEU)
			return;

		vidas--;
		som.tocar(Efeito.EXPLOSAO);

		if (vidas <= 0)
			terminar();
	}

	/** Encerra a partida: para a musica, toca o som final e mostra a tela de game over. */
	private void terminar() {
		estado = Estado.PERDEU;
		temporizadorFim = 0;
		som.pararMusica();
		som.tocar(Efeito.FIM);
	}

	private void somaPontos(int valor) {
		pontos += valor;

		if (pontos > recorde)
			recorde = pontos;
	}

	public void addTiroInimigo(Elemento inimigo, Elemento tiro) {
		tiro.setAtivo(true);
		tiro.setPx(inimigo.getPx() + inimigo.getLargura() / 2 - tiro.getLargura() / 2);
		tiro.setPy(inimigo.getPy() + inimigo.getAltura());
	}

	@Override
	public void desenhar(Graphics2D g) {

		tiroTanque.desenha(g);
		tiroChefe.desenha(g);

		for (Elemento tiro : tiros) {
			tiro.desenha(g);
		}

		// Desenhe aqui para as naves ficarem acima dos tiros
		for (int i = 0; i < invasores.length; i++) {
			for (int j = 0; j < invasores[i].length; j++) {
				invasores[i][j].desenha(g);
			}
		}

		tanque.desenha(g);
		chefe.desenha(g);

		desenhaPlacar(g);

		if (estado == Estado.NIVEL) {
			textoTitulo.setCor(Color.YELLOW);
			textoTitulo.desenhaCentralizado(g, "LEVEL " + (level + 1), largura, altura / 2);

		} else if (estado == Estado.PERDEU) {
			desenhaFimDeJogo(g);
		}
	}

	private void desenhaPlacar(Graphics2D g) {
		// Topo: pontos, recorde e nivel
		texto.setCor(Color.WHITE);
		texto.desenha(g, "Pontos: " + pontos, 10, 20);
		texto.desenhaCentralizado(g, "Recorde: " + recorde, largura, 20);
		texto.desenhaDireita(g, "Level " + level, largura - 10, 20);

		// Linha base
		g.setColor(Color.GREEN);
		g.drawLine(0, altura - linhaBase, largura, altura - linhaBase);

		// Rodape: vidas restantes e assinatura
		texto.desenha(g, String.valueOf(vidas), 10, altura - 10);

		for (int i = 1; i < vidas; i++) {
			vida.setPx(i * vida.getLargura() + i * espacamento);
			vida.setPy(altura - vida.getAltura());

			vida.desenha(g);
		}

		textoHud.setCor(Color.YELLOW);
		textoHud.desenhaDireita(g, "GE Tavares", largura - 10, altura - 10);
	}

	private void desenhaFimDeJogo(Graphics2D g) {
		int topo = altura / 2 - 90;

		g.setColor(new Color(0, 0, 0, 240));
		g.fillRect(40, topo, largura - 80, 180);
		g.setColor(Color.RED);
		g.drawRect(40, topo, largura - 80, 180);

		textoTitulo.setCor(Color.RED);
		textoTitulo.desenhaCentralizado(g, invadido ? "A TERRA FOI INVADIDA!" : "GAME OVER", largura, topo + 45);

		texto.setCor(Color.WHITE);
		texto.desenhaCentralizado(g, "Pontos: " + pontos, largura, topo + 80);

		if (pontos > recordeInicial && pontos > 0) {
			texto.setCor(Color.YELLOW);
			texto.desenhaCentralizado(g, "NOVO RECORDE!", largura, topo + 108);
		}

		textoHud.setCor(Color.YELLOW);
		textoHud.desenhaCentralizado(g, "GE Tavares  ·  Space BarBiju", largura, topo + 135);

		if (podeSair()) {
			textoHud.setCor(Color.LIGHT_GRAY);
			textoHud.desenhaCentralizado(g, "ENTER ou ESPAÇO: jogar de novo   ESC: menu", largura, topo + 163);
		}
	}

}
