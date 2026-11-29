package br.com.mvbos.lgj;

import br.com.mvbos.lgj.Pizza.Modo;
import br.com.mvbos.lgj.base.CenarioPadrao;
import br.com.mvbos.lgj.base.Texto;
import br.com.mvbos.lgj.base.Util;
import br.com.mvbos.lgj.Som.Efeito;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.Random;

public class JogoCenario extends CenarioPadrao {

	public enum Estado {
		JOGANDO, GANHOU, PERDEU
	}

	public enum Direcao {
		NORTE, SUL, OESTE, LESTE;
	}

	/** Espacamento do topo (placar) */
	public static final int ESPACO_TOPO = 25;

	private static final int VIDAS_INICIAIS = 3;

	private static final int PONTOS_PASTILHA = 5;
	private static final int PONTOS_SUPER = 25;
	private static final int PONTOS_FANTASMA = 50;

	/** Duracao da super pizza, em quadros */
	private static final int QUADROS_SUPER = 200;
	/** A partir daqui os fantasmas assustados piscam avisando o fim do efeito */
	private static final int QUADROS_AVISO_SUPER = 140;
	/** Congelamento depois que o jogador e pego */
	private static final int QUADROS_PAUSA_MORTE = 30;
	/** Tempo da tela final antes de voltar sozinho ao menu */
	private static final int QUADROS_TELA_FIM = 100;
	/** Tempo ate o segundo fantasma sair da casa */
	private static final int QUADROS_SOLTA_FANTASMA = 50;

	/** Espessura da linha */
	private static final int ESP_LINHA = 6;

	/** Maior pontuacao da sessao */
	private static int recorde;

	private Direcao prxDirecao = Direcao.OESTE;

	private int temporizadorPizza;
	private int temporizadorFantasma;
	private int temporizadorFim;
	private int pausaMorte;

	private Pizza pizza;

	private Pizza[] inimigos;

	private int[][] grade;

	private Texto texto = new Texto();
	private Texto textoHud = new Texto(new Font("Tahoma", Font.BOLD, 14));
	private Texto textoTitulo = new Texto(new Font("Tahoma", Font.BOLD, 28));

	private Random rand = new Random();

	private Estado estado = Estado.JOGANDO;

	private Som som = new Som();

	private boolean alternaSom;

	private int largEl;

	private int totalPastilha;
	private int pontos;
	private int vidas = VIDAS_INICIAIS;
	private int recordeInicial;

	private int pontoFugaCol;
	private int pontoFugaLin;

	private int pontoVoltaCol;
	private int pontoVoltaLin;

	private boolean superPizza;

	public JogoCenario(int largura, int altura) {
		super(largura, altura);
	}

	@Override
	public void carregar() {
		// Copia, para que a proxima partida comece com o labirinto completo
		grade = copiaNivel(Nivel.cenario);
		largEl = largura / grade[0].length; // 16

		texto.setCor(Color.WHITE);
		recordeInicial = recorde;

		pizza = new Pizza(0, 0, largEl, largEl);
		pizza.setVel(4);
		pizza.setAtivo(true);
		pizza.setJogador(true);
		pizza.setCor(Color.YELLOW);
		pizza.setDirecao(Direcao.OESTE);

		// Inimigos
		inimigos = new Pizza[2];

		inimigos[0] = new Pizza(0, 0, largEl, largEl);
		inimigos[0].setVel(3 + Jogo.nivel);
		inimigos[0].setAtivo(true);
		inimigos[0].setCor(Color.RED);
		inimigos[0].setDirecao(Direcao.OESTE);
		inimigos[0].setModo(Pizza.Modo.CACANDO);

		inimigos[1] = new Pizza(0, 0, largEl, largEl);
		inimigos[1].setVel(2 + Jogo.nivel);
		inimigos[1].setAtivo(false);
		inimigos[1].setCor(Color.PINK);
		inimigos[1].setDirecao(Direcao.NORTE);
		inimigos[1].setModo(Pizza.Modo.PRESO);

		for (int lin = 0; lin < grade.length; lin++) {
			for (int col = 0; col < grade[0].length; col++) {
				if (grade[lin][col] == Nivel.CN || grade[lin][col] == Nivel.SC) {
					totalPastilha++;

				} else if (grade[lin][col] == Nivel.PF) {
					pontoFugaCol = col;
					pontoFugaLin = lin;

				} else if (grade[lin][col] == Nivel.PV) {
					pontoVoltaCol = col;
					pontoVoltaLin = lin;
				}
			}
		}

		posicionaPersonagens();

		som.carregar();
		som.iniciarMusica();
	}

	protected int[][] copiaNivel(int[][] cenario) {
		int[][] temp = new int[cenario.length][cenario[0].length];
		for (int lin = 0; lin < cenario.length; lin++) {
			System.arraycopy(cenario[lin], 0, temp[lin], 0, cenario[lin].length);
		}

		return temp;
	}

	/** Coloca o jogador e os fantasmas nos pontos iniciais do labirinto. */
	private void posicionaPersonagens() {
		for (int lin = 0; lin < grade.length; lin++) {
			for (int col = 0; col < grade[0].length; col++) {
				if (grade[lin][col] == Nivel.PI) {
					pizza.setPx(converteInidicePosicao(col));
					pizza.setPy(converteInidicePosicao(lin));

				} else if (grade[lin][col] == Nivel.P1) {
					inimigos[0].setPx(converteInidicePosicao(col));
					inimigos[0].setPy(converteInidicePosicao(lin));

				} else if (grade[lin][col] == Nivel.P2) {
					inimigos[1].setPx(converteInidicePosicao(col));
					inimigos[1].setPy(converteInidicePosicao(lin));
				}
			}
		}
	}

	/** Recomeca a rodada depois que o jogador perde uma vida. */
	public void reiniciar() {
		superPizza = false;
		temporizadorPizza = 0;
		temporizadorFantasma = 0;
		prxDirecao = Direcao.OESTE;

		pizza.setDirecao(Direcao.OESTE);
		pizza.setDx(0);
		pizza.setDy(0);

		inimigos[0].setDirecao(Direcao.OESTE);
		inimigos[0].setModo(Pizza.Modo.CACANDO);
		inimigos[0].setAtivo(true);

		inimigos[1].setDirecao(Direcao.NORTE);
		inimigos[1].setModo(Pizza.Modo.PRESO);
		inimigos[1].setAtivo(false);

		posicionaPersonagens();
	}

	@Override
	public void descarregar() {
		som.fechar();

		pizza = null;
		grade = null;
		inimigos = null;
	}

	/** O jogo acabou (vitoria ou derrota) e a tela final esta sendo exibida. */
	public boolean isFimDeJogo() {
		return estado != Estado.JOGANDO;
	}

	@Override
	public void atualizar() {

		if (estado != Estado.JOGANDO) {
			// Tela final: volta sozinho ao menu depois de alguns segundos
			if (++temporizadorFim > QUADROS_TELA_FIM)
				Jogo.voltarAoMenu();

			return;
		}

		if (pausaMorte > 0) {
			if (--pausaMorte == 0)
				reiniciar();

			return;
		}

		if (Jogo.controleTecla[Jogo.Tecla.ESQUERDA.ordinal()]) {
			prxDirecao = Direcao.OESTE;

		} else if (Jogo.controleTecla[Jogo.Tecla.DIREITA.ordinal()]) {
			prxDirecao = Direcao.LESTE;

		} else if (Jogo.controleTecla[Jogo.Tecla.CIMA.ordinal()]) {
			prxDirecao = Direcao.NORTE;

		} else if (Jogo.controleTecla[Jogo.Tecla.BAIXO.ordinal()]) {
			prxDirecao = Direcao.SUL;
		}

		pizza.setDirecao(prxDirecao);
		atualizaDirecao(pizza);
		corrigePosicao(pizza);
		comePastilha(pizza);
		pizza.atualiza();

		if (estado != Estado.JOGANDO)
			return;

		if (superPizza && temporizadorPizza > QUADROS_SUPER) {
			superPizza(false);

		} else
			temporizadorPizza += 1;

		for (Pizza el : inimigos) {
			atualizaDirecaoInimigos(el);
			corrigePosicao(el);
			el.atualiza();

			if (Util.colide(pizza, el)) {

				if (el.getModo() == Pizza.Modo.CACANDO) {
					perdeVida();
					return;

				} else if (el.getModo() == Pizza.Modo.FUGINDO) {
					el.setAtivo(false);
					el.setModo(Pizza.Modo.FANTASMA);
					somaPontos(PONTOS_FANTASMA);
					som.tocar(Efeito.FANTASMA);
				}
			}
		}
	}

	private void perdeVida() {
		vidas--;

		if (vidas <= 0) {
			estado = Estado.PERDEU;
			som.pararMusica();
			som.tocar(Efeito.FIM);

		} else {
			pausaMorte = QUADROS_PAUSA_MORTE;
			som.tocar(Efeito.MORTE);
		}
	}

	private void somaPontos(int valor) {
		pontos += valor;

		if (pontos > recorde)
			recorde = pontos;
	}

	private boolean validaDirecao(Direcao dir, Pizza el) {

		if (dir == Direcao.OESTE && validaMovimento(el, -1, 0))
			return true;

		else if (dir == Direcao.LESTE && validaMovimento(el, 1, 0))
			return true;

		else if (dir == Direcao.NORTE && validaMovimento(el, 0, -1))
			return true;

		else if (dir == Direcao.SUL && validaMovimento(el, 0, 1))
			return true;

		return false;
	}

	private boolean validaMovimento(Pizza el, int dx, int dy) {
		// Proxima posicao x e y
		int prxPosX = el.getPx() + el.getVel() * dx;
		int prxPosY = el.getPy() + el.getVel() * dy;

		// Coluna e linha
		int col = convertePosicaoIndice(prxPosX);
		int lin = convertePosicaoIndice(prxPosY);

		// Coluna + largura e linha + altura
		int colLarg = convertePosicaoIndice(prxPosX + el.getLargura() - el.getVel());
		int linAlt = convertePosicaoIndice(prxPosY + el.getAltura() - el.getVel());

		if (foraDaGrade(col, lin) || foraDaGrade(colLarg, linAlt))
			return true;

		if (grade[lin][col] == Nivel.BL || grade[lin][colLarg] == Nivel.BL || grade[linAlt][col] == Nivel.BL
				|| grade[linAlt][colLarg] == Nivel.BL) {

			return false;
		}

		// Validar linha branca
		if (el.isAtivo() || el.getModo() == Modo.PRESO) {
			if (grade[lin][col] == Nivel.LN || grade[lin][colLarg] == Nivel.LN || grade[linAlt][col] == Nivel.LN
					|| grade[linAlt][colLarg] == Nivel.LN) {
				return false;
			}
		}

		return true;
	}

	private void atualizaDirecao(Pizza el) {

		if (foraDaTela(el))
			return;

		// Temporario Direcao X e Y
		int tempDx = el.getDx();
		int tempDy = el.getDy();

		Direcao direcao = el.getDirecao();

		if (validaDirecao(direcao, el)) {
			if (direcao == Direcao.OESTE)
				tempDx = -1;
			else if (direcao == Direcao.LESTE)
				tempDx = 1;

			if (direcao == Direcao.NORTE)
				tempDy = -1;
			else if (direcao == Direcao.SUL)
				tempDy = 1;

		}

		if (!validaMovimento(el, tempDx, tempDy))
			tempDx = tempDy = 0;

		el.setDx(tempDx);
		el.setDy(tempDy);
	}

	/**
	 * Aponta o fantasma para o alvo, andando primeiro na vertical e depois na
	 * horizontal.
	 *
	 * @return false se nenhuma direcao em direcao ao alvo esta livre
	 */
	private boolean aproximaDoAlvo(Pizza el, int col, int lin, int alvoCol, int alvoLin) {
		if (lin > alvoLin && validaDirecao(Direcao.NORTE, el))
			el.setDirecao(Direcao.NORTE);

		else if (lin < alvoLin && validaDirecao(Direcao.SUL, el))
			el.setDirecao(Direcao.SUL);

		else if (col < alvoCol && validaDirecao(Direcao.LESTE, el))
			el.setDirecao(Direcao.LESTE);

		else if (col > alvoCol && validaDirecao(Direcao.OESTE, el))
			el.setDirecao(Direcao.OESTE);

		else
			return false;

		return true;
	}

	private void atualizaDirecaoInimigos(Pizza el) {

		if (foraDaTela(el))
			return;

		int col = convertePosicaoIndice(el.getPx());
		int lin = convertePosicaoIndice(el.getPy());

		Direcao direcao = el.getDirecao();

		// Variaveis auxiliares
		Direcao tempDir = null;
		int tempDx = 0, tempDy = 0;

		if (el.getModo() == Pizza.Modo.PRESO) {
			if (el.getDirecao() == Direcao.SUL && !validaDirecao(Direcao.SUL, el))
				el.setDirecao(Direcao.NORTE);

			else if (el.getDirecao() == Direcao.NORTE && !validaDirecao(Direcao.NORTE, el))
				el.setDirecao(Direcao.SUL);

			else if (el.getDirecao() != Direcao.NORTE && el.getDirecao() != Direcao.SUL)
				el.setDirecao(Direcao.NORTE);

			if (temporizadorFantasma > QUADROS_SOLTA_FANTASMA)
				el.setModo(Pizza.Modo.ATIVO);
			else
				temporizadorFantasma++;

		} else if (el.getModo() == Pizza.Modo.ATIVO) {
			int colLarg = convertePosicaoIndice(el.getPx() + el.getLargura() - el.getVel());
			int linAlt = convertePosicaoIndice(el.getPy() + el.getAltura() - el.getVel());

			if (!aproximaDoAlvo(el, col, lin, pontoFugaCol, pontoFugaLin) && col == pontoFugaCol
					&& lin == pontoFugaLin && colLarg == pontoFugaCol && linAlt == pontoFugaLin) {
				el.setAtivo(true);
				el.setModo(Pizza.Modo.CACANDO);
			}

		} else if (el.getModo() == Pizza.Modo.CACANDO || el.getModo() == Pizza.Modo.FUGINDO) {
			boolean fugindo = el.getModo() == Pizza.Modo.FUGINDO;

			int alvoCol = convertePosicaoIndice(pizza.getPx());
			int alvoLin = convertePosicaoIndice(pizza.getPy());

			// Ao fugir, os sentidos de aproximacao se invertem
			Direcao esquerda = fugindo ? Direcao.LESTE : Direcao.OESTE;
			Direcao direita = fugindo ? Direcao.OESTE : Direcao.LESTE;
			Direcao acima = fugindo ? Direcao.SUL : Direcao.NORTE;
			Direcao abaixo = fugindo ? Direcao.NORTE : Direcao.SUL;

			// Chance de se perder e tomar um caminho aleatorio
			boolean perdido = rand.nextInt(100) == 35;

			if (el.isAtivo() && perdido) {
				tempDir = sorteiaDirecao();

			} else if (direcao == Direcao.NORTE || direcao == Direcao.SUL) {
				if (alvoCol < col && validaDirecao(esquerda, el))
					tempDir = esquerda;
				else if (alvoCol > col && validaDirecao(direita, el))
					tempDir = direita;

			} else {
				/* direcao = OESTE ou LESTE */
				if (alvoLin < lin && validaDirecao(acima, el))
					tempDir = acima;
				else if (alvoLin > lin && validaDirecao(abaixo, el))
					tempDir = abaixo;
			}

			if (tempDir != null && validaDirecao(tempDir, el))
				el.setDirecao(tempDir);
			else if (!validaDirecao(el.getDirecao(), el))
				el.setDirecao(sorteiaDirecao());

		} else if (el.getModo() == Pizza.Modo.FANTASMA) {
			if (direcao == Direcao.NORTE || direcao == Direcao.SUL) {
				if (pontoFugaCol < col && validaDirecao(Direcao.OESTE, el))
					tempDir = Direcao.OESTE;
				else if (pontoFugaCol > col && validaDirecao(Direcao.LESTE, el))
					tempDir = Direcao.LESTE;

			} else {
				if (pontoFugaLin < lin && validaDirecao(Direcao.NORTE, el))
					tempDir = Direcao.NORTE;
				else if (pontoFugaLin > lin && validaDirecao(Direcao.SUL, el))
					tempDir = Direcao.SUL;
			}

			if (tempDir != null && validaDirecao(tempDir, el))
				el.setDirecao(tempDir);
			else if (!validaDirecao(el.getDirecao(), el))
				el.setDirecao(trocaDirecao(el.getDirecao()));

			if (col == pontoFugaCol && lin == pontoFugaLin)
				el.setModo(Pizza.Modo.INATIVO);

		} else if (el.getModo() == Pizza.Modo.INATIVO) {
			if (!aproximaDoAlvo(el, col, lin, pontoVoltaCol, pontoVoltaLin) && col == pontoVoltaCol
					&& lin == pontoVoltaLin)
				el.setModo(Pizza.Modo.PRESO);
		}

		if (validaDirecao(el.getDirecao(), el)) {
			if (el.getDirecao() == Direcao.NORTE)
				tempDy = -1;
			else if (el.getDirecao() == Direcao.SUL)
				tempDy = 1;
			else if (el.getDirecao() == Direcao.OESTE)
				tempDx = -1;
			else if (el.getDirecao() == Direcao.LESTE)
				tempDx = 1;
		}

		el.setDx(tempDx);
		el.setDy(tempDy);
	}

	private Direcao trocaDirecao(Direcao direcao) {
		if (direcao == Direcao.NORTE)
			return Direcao.OESTE;
		else if (direcao == Direcao.OESTE)
			return Direcao.SUL;
		else if (direcao == Direcao.SUL)
			return Direcao.LESTE;
		else
			return Direcao.NORTE;
	}

	private Direcao sorteiaDirecao() {
		return Direcao.values()[rand.nextInt(Direcao.values().length)];
	}

	private boolean foraDaGrade(int coluna, int linha) {
		if (linha < 0 || linha >= grade.length)
			return true;

		if (coluna < 0 || coluna >= grade[0].length)
			return true;

		return false;
	}

	private boolean foraDaTela(Pizza el) {
		if (el.getPx() < 0 || el.getPx() + el.getLargura() > largura)
			return true;

		if (el.getPy() < 0 || el.getPy() + el.getAltura() > altura)
			return true;

		return false;
	}

	/**
	 * Teleporte
	 */
	private void corrigePosicao(Pizza el) {
		int novaPx = el.getPx(); // Nova posicao x
		int novaPy = el.getPy(); // Nova posicao y

		int col = convertePosicaoIndice(el.getPx()) * largEl;
		int lin = convertePosicaoIndice(el.getPy()) * largEl;

		if (el.getDx() == 0 && novaPx != col)
			novaPx = col;
		else if (el.getPx() + largEl < 0)
			novaPx = largura;
		else if (el.getPx() > largura)
			novaPx = -largEl;

		if (el.getDy() == 0 && novaPy != lin)
			novaPy = lin;
		else if (el.getPy() + largEl < 0)
			novaPy = altura;
		else if (el.getPy() > altura)
			novaPy = -largEl;

		el.setPx(novaPx);
		el.setPy(novaPy);
	}

	private void comePastilha(Pizza el) {
		int col = convertePosicaoIndice(el.getPx());
		int lin = convertePosicaoIndice(el.getPy());

		if (foraDaGrade(col, lin)) {
			return;
		}

		if (grade[lin][col] == Nivel.CN || grade[lin][col] == Nivel.SC) {
			boolean comidaSuper = grade[lin][col] == Nivel.SC;

			somaPontos(comidaSuper ? PONTOS_SUPER : PONTOS_PASTILHA);
			totalPastilha--;
			grade[lin][col] = Nivel.EV;

			if (totalPastilha == 0) {
				estado = JogoCenario.Estado.GANHOU;
				som.pararMusica();
				som.tocar(Efeito.VITORIA);

			} else if (comidaSuper) {
				superPizza(true);
				som.tocar(Efeito.SUPER);

			} else {
				alternaSom = !alternaSom;
				som.tocar(alternaSom ? Efeito.PASTILHA_A : Efeito.PASTILHA_B);
			}
		}
	}

	private void superPizza(boolean modoSuper) {
		superPizza = modoSuper;
		temporizadorPizza = 0;

		for (Pizza el : inimigos) {
			if (modoSuper && el.getModo() == Pizza.Modo.CACANDO)
				el.setModo(Pizza.Modo.FUGINDO);
			else if (!modoSuper && el.getModo() == Pizza.Modo.FUGINDO)
				el.setModo(Pizza.Modo.CACANDO);
		}
	}

	private int converteInidicePosicao(int linhaColuna) {
		return linhaColuna * largEl;
	}

	private int convertePosicaoIndice(int eixoXY) {
		return eixoXY / largEl;
	}

	@Override
	public void desenhar(Graphics2D g) {

		desenhaLabirinto(g);

		boolean piscar = superPizza && temporizadorPizza > QUADROS_AVISO_SUPER && (temporizadorPizza / 5) % 2 == 0;

		pizza.desenha(g);

		for (Pizza el : inimigos) {
			el.setPiscando(piscar);
			el.desenha(g);
		}

		desenhaPlacar(g);

		if (estado != Estado.JOGANDO)
			desenhaFimDeJogo(g);
	}

	private void desenhaLabirinto(Graphics2D g) {
		for (int lin = 0; lin < grade.length; lin++) {
			for (int col = 0; col < grade[0].length; col++) {
				int valor = grade[lin][col];

				if (valor == Nivel.BL) {
					g.setColor(superPizza ? Color.DARK_GRAY : Color.BLUE);
					g.fillRect(col * largEl, lin * largEl + ESPACO_TOPO, largEl, largEl);

				} else if (valor == Nivel.CN) {
					g.setColor(Color.WHITE);
					g.fillRect(col * largEl + ESP_LINHA, lin * largEl + ESP_LINHA + ESPACO_TOPO, largEl - ESP_LINHA * 2,
							largEl - ESP_LINHA * 2);

				} else if (valor == Nivel.SC) {
					g.setColor(Color.WHITE);
					g.fillOval(col * largEl + ESP_LINHA / 2, lin * largEl + ESP_LINHA / 2 + ESPACO_TOPO,
							largEl - ESP_LINHA, largEl - ESP_LINHA);

				} else if (valor == Nivel.LN) {
					g.setColor(Color.WHITE);
					g.fillRect(col * largEl, lin * largEl + ESP_LINHA + ESPACO_TOPO, largEl, largEl - ESP_LINHA * 2);
				}
			}
		}
	}

	private void desenhaPlacar(Graphics2D g) {
		// Topo: pontos e recorde
		texto.setCor(Color.WHITE);
		texto.desenha(g, "Pontos: " + pontos, 10, 20);
		texto.desenhaDireita(g, "Recorde: " + recorde, largura - 10, 20);

		// Rodape: vidas restantes e assinatura
		int yRodape = ESPACO_TOPO + grade.length * largEl + 4;

		g.setColor(Color.YELLOW);
		for (int i = 0; i < vidas; i++)
			g.fillArc(10 + i * (largEl + 6), yRodape, largEl, largEl, 30, 300);

		textoHud.setCor(Color.YELLOW);
		textoHud.desenhaDireita(g, "GE Tavares", largura - 10, yRodape + largEl - 2);
	}

	private void desenhaFimDeJogo(Graphics2D g) {
		boolean venceu = estado == Estado.GANHOU;
		int topo = altura / 2 - 80;

		g.setColor(new Color(0, 0, 0, 240));
		g.fillRect(30, topo, largura - 60, 140);
		g.setColor(venceu ? Color.YELLOW : Color.RED);
		g.drawRect(30, topo, largura - 60, 140);

		textoTitulo.setCor(venceu ? Color.YELLOW : Color.RED);
		textoTitulo.desenhaCentralizado(g, venceu ? "VOCÊ VENCEU!" : "FIM DE JOGO", largura, topo + 40);

		texto.setCor(Color.WHITE);
		texto.desenhaCentralizado(g, "Pontos: " + pontos, largura, topo + 72);

		if (pontos > recordeInicial && pontos > 0) {
			texto.setCor(Color.YELLOW);
			texto.desenhaCentralizado(g, "NOVO RECORDE!", largura, topo + 96);
		}

		textoHud.setCor(Color.LIGHT_GRAY);
		textoHud.desenhaCentralizado(g, "ENTER ou ESC: voltar ao menu", largura, topo + 124);
	}

}
