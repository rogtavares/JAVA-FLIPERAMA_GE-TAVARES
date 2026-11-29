// Telejogo78 (Pong) - porte para a web do jogo Ge_01_Telejogo78.
// A estrutura segue o codigo Java: Bola, Ponto, InicioCenario, JogoCenario e Jogo.
// Acrescimos da versao web: modo de 1 jogador contra o computador, controles de
// toque e desenho suave (a logica continua a 20 quadros/s, igual ao Java).

import { Tecla, Elemento, Texto, Menu, colide, centraliza } from '../motor.js';

export const meta = {
	titulo: 'Telejogo78',
	largura: 640,
	altura: 480,
	fps: 20,
	sons: {
		rebate: 'assets/telejogo78/som/adiciona_peca.wav',
		parede: 'assets/telejogo78/som/parede.wav',
		ponto: 'assets/telejogo78/som/109662_grunz_success.wav',
	},
	ajuda: [
		'1 jogador: você joga na esquerda (setas ↑ ↓, W S, mouse ou dedo) contra o computador.',
		'2 jogadores: esquerda com setas ou dedo; direita com mouse ou dedo.',
		'Vence quem fizer 11 pontos. ENTER pausa, ESC volta ao menu.',
	],
};

const FONTE_MONO = 'Consolas, "Courier New", monospace';

class Bola extends Elemento {
	static VEL_INICIAL = 3;

	constructor() {
		super(0, 0, 10, 10);
		this.dirX = -1;
		this.dirY = -1;
		this.velX = Bola.VEL_INICIAL;
		this.velY = Bola.VEL_INICIAL;
		this.cor = '#fff';
	}

	desenha(ctx, alpha = 1) {
		if (!this.ativo) return;

		ctx.fillStyle = this.cor;
		ctx.beginPath();
		ctx.ellipse(
			this.xSuave(alpha) + this.largura / 2,
			this.ySuave(alpha) + this.altura / 2,
			this.largura / 2,
			this.altura / 2,
			0,
			0,
			Math.PI * 2,
		);
		ctx.fill();
	}

	incVel(vx, vy) {
		this.velX = vx;
		this.velY = vy;
	}

	setVel(vel) {
		this.velX = this.velY = vel;
	}

	getVel() {
		return Math.trunc(this.velX);
	}

	avancaX() {
		this.incPx(Math.trunc(this.velX) * this.dirX);
	}

	avancaY() {
		this.incPy(Math.trunc(this.velY) * this.dirY);
	}

	inverteX() {
		this.dirX *= -1;
	}

	inverteY() {
		this.dirY *= -1;
	}
}

class Ponto extends Texto {
	static TAMANHO_FONTE = 60;
	static FONTE = `${Ponto.TAMANHO_FONTE}px ${FONTE_MONO}`;

	constructor() {
		super(Ponto.FONTE);
		this.ponto = 0;
		this.cor = '#fff';
	}

	add() {
		this.ponto++;
	}

	desenha(ctx) {
		super.desenha(ctx, String(this.ponto), this.px, this.py);
	}
}

/** Move o elemento em direcao ao alvo (eixo y), em passos de `passo` pixels. */
function segue(el, alvoY, passo = el.vel) {
	const meio = el.py + Math.trunc(el.altura / 2);

	if (meio > alvoY + passo) el.incPy(-passo);
	else if (meio < alvoY - passo) el.incPy(passo);
}

// ---------------------------------------------------------------------------

class InicioCenario {
	constructor(jogo) {
		this.jogo = jogo;
		this.largura = jogo.largura;
		this.altura = jogo.altura;
		this.titulo = new Texto(`bold 40px ${FONTE_MONO}`);
	}

	carregar() {
		const { largura, altura } = this;

		this.bola = new Bola();
		this.titulo.cor = 'rgb(255, 215, 0)';

		this.menuJogadores = new Menu('Jog.');
		this.menuJogadores.addOpcoes('1 x PC', '2');
		this.menuJogadores.idx = this.jogo.umJogador ? 0 : 1;

		this.menuModo = new Menu('Modo');
		this.menuModo.addOpcoes('Normal', 'Em casa');
		this.menuModo.idx = this.jogo.modoNormal ? 0 : 1;

		this.menuVeloc = new Menu('Vel.');
		this.menuVeloc.addOpcoes('Normal', 'Rápido', 'Lento');

		this.menus = [this.menuJogadores, this.menuModo, this.menuVeloc];
		this.sel = 0;

		centraliza(this.bola, largura, altura);
		for (const m of this.menus) centraliza(m, largura, altura);

		this.menuJogadores.py += 20;
		this.menuModo.py = this.menuJogadores.py + this.menuJogadores.altura;
		this.menuVeloc.py = this.menuModo.py + this.menuModo.altura;

		this.bola.ativo = true;
		for (const m of this.menus) m.ativo = true;
		this._seleciona(0);
	}

	descarregar() {
		this.jogo.velocidade = this.bola.getVel();
		this.jogo.modoNormal = this.menuModo.opcaoId === 0;
		this.jogo.umJogador = this.menuJogadores.opcaoId === 0;
	}

	_seleciona(i) {
		const n = this.menus.length;
		this.sel = ((i % n) + n) % n;
		this.menus.forEach((m, k) => (m.selecionado = k === this.sel));
	}

	_trocaVelocidade() {
		switch (this.menuVeloc.opcaoId) {
			case 1:
				this.bola.setVel(Bola.VEL_INICIAL * 2);
				break;
			case 2:
				this.bola.setVel(Math.trunc(Bola.VEL_INICIAL / 2));
				break;
			default:
				this.bola.setVel(Bola.VEL_INICIAL);
		}
	}

	/** Toque ou clique numa linha do menu: seleciona e troca a opcao. */
	_aoTocar({ x, y }) {
		const primeira = this.menus[0];
		const ultima = this.menus[this.menus.length - 1];

		if (y < primeira.py - 10 || y > ultima.py + ultima.altura + 10) return;
		if (x < primeira.px - 70 || x > primeira.px + primeira.largura + 70) return;

		const linha = Math.min(this.menus.length - 1, Math.max(0, Math.floor((y - primeira.py) / primeira.altura)));
		this._seleciona(linha);

		const esquerda = x < primeira.px + primeira.largura / 3;
		this.menus[linha].trocaOpcao(esquerda);
		this._trocaVelocidade();
	}

	atualizar() {
		const { teclas, toques } = this.jogo.entrada;

		this.bola.salvaAnterior();

		for (const toque of toques) this._aoTocar(toque);

		if (teclas[Tecla.CIMA]) {
			this._seleciona(this.sel - 1);
		} else if (teclas[Tecla.BAIXO]) {
			this._seleciona(this.sel + 1);
		} else if (teclas[Tecla.ESQUERDA] || teclas[Tecla.DIREITA]) {
			this.menus[this.sel].trocaOpcao(teclas[Tecla.ESQUERDA]);

			// Controle da velocidade da bola
			this._trocaVelocidade();
		}

		this.jogo.entrada.liberaTeclas();

		// Controle da bola
		const { bola, largura, altura } = this;
		bola.avancaX();
		bola.avancaY();

		if (this.menus.some((m) => colide(m, bola))) {
			bola.inverteX();
			bola.inverteY();
		}

		if (bola.px < 0 || bola.px + bola.largura > largura) {
			// Colisao nas laterais da tela
			bola.inverteX();
		} else if (bola.py <= 0 || bola.py + bola.altura >= altura) {
			// Colisao no topo ou base da tela
			bola.inverteY();
		}

		if (bola.py < 0) bola.py = 0;
		else if (bola.py + bola.altura > altura) bola.py = altura - bola.altura;
	}

	desenhar(ctx, alpha = 1) {
		this.titulo.desenha(ctx, 'GE TAVARES', this.largura / 2 - 130, 90);

		this.bola.desenha(ctx, alpha);
		for (const m of this.menus) m.desenha(ctx);
	}
}

// ---------------------------------------------------------------------------

const PONTOS_VITORIA = 11;
const DURACAO_FIM_DE_JOGO = 55; // ~2,5s a 20 quadros/s

/** Velocidade da raquete do computador (a do jogador e 5): ele erra rebatidas rapidas. */
const VEL_COMPUTADOR = 4;

class JogoCenario {
	constructor(jogo) {
		this.jogo = jogo;
		this.largura = jogo.largura;
		this.altura = jogo.altura;
		this.inc = 0.5;

		this.bola = new Bola();
		this.esquerda = new Elemento();
		this.direita = new Elemento();
		this.pontoA = new Ponto();
		this.pontoB = new Ponto();

		this.textoPausa = new Texto(Ponto.FONTE);
		this.textoPausa.cor = '#fff';
		this.textoFim = new Texto();
		this.textoFim.cor = '#fff';

		this.estado = 'JOGANDO';
		this.temporizadorFimDeJogo = 0;
		this.mensagemVencedor = '';
		this.reiniciarJogada = false;

		// Modo "em casa"
		this.idx = 0;
		this.bolaArr = [];

		// Computador: erro de mira, sorteado a cada rebatida do jogador
		this.erroComputador = 0;
	}

	carregar() {
		const { largura, altura, bola, esquerda, direita } = this;

		bola.setVel(this.jogo.velocidade);

		this.pontoA.px = largura / 2 - 120;
		this.pontoA.py = Ponto.TAMANHO_FONTE;

		this.pontoB.px = largura / 2 + 120 - Ponto.TAMANHO_FONTE / 2;
		this.pontoB.py = Ponto.TAMANHO_FONTE;

		for (const raquete of [esquerda, direita]) {
			raquete.vel = 5;
			raquete.altura = 70;
			raquete.largura = 5;
			raquete.cor = '#fff';
		}

		direita.px = largura - direita.largura;

		centraliza(bola, largura, altura);
		centraliza(direita, 0, altura);
		centraliza(esquerda, 0, altura);

		bola.ativo = true;
		direita.ativo = true;
		esquerda.ativo = true;

		this.estado = 'JOGANDO';
		this.temporizadorFimDeJogo = 0;

		if (!this.jogo.modoNormal) {
			this.bolaArr = [];

			for (let i = 0; i < 30; i++) {
				const v = Math.floor(Math.random() * 3) + 1;
				const b = new Bola();

				b.dirX = i % 2 === 0 ? -1 : 1;
				b.setVel(Bola.VEL_INICIAL * v);
				b.altura = bola.altura * v;
				b.largura = bola.largura * v;
				centraliza(b, largura, altura);

				this.bolaArr.push(b);
			}
		}
	}

	descarregar() {}

	_todos() {
		return [this.bola, this.esquerda, this.direita, ...this.bolaArr];
	}

	/** Posicao-alvo (eixo y) dos dedos apoiados em uma faixa da tela, se houver. */
	_alvoDoDedo(xMin, xMax) {
		for (const { x, y } of this.jogo.entrada.dedos.values()) {
			if (x >= xMin && x < xMax) return y;
		}
		return null;
	}

	/** Raquete do computador: acompanha a bola quando ela vem na sua direcao, senao volta ao centro. */
	_computador() {
		const { bola, direita, largura, altura } = this;

		let alvo = Math.trunc(altura / 2);

		if (bola.dirX > 0 && bola.px > largura * 0.4) {
			alvo = bola.py + Math.trunc(bola.altura / 2) + this.erroComputador;
		}

		segue(direita, alvo, VEL_COMPUTADOR);
	}

	atualizar() {
		const { esquerda, direita, bola, largura, altura } = this;
		const { teclas, mouseY, fonte } = this.jogo.entrada;

		// Posicao "anterior" de cada quadro, usada pelo desenho suave
		for (const el of this._todos()) el.salvaAnterior();

		if (this.estado !== 'JOGANDO') {
			this.temporizadorFimDeJogo++;
			return;
		}

		if (this.jogo.pausado) return;

		bola.avancaX();
		bola.avancaY();

		if (this.jogo.umJogador) {
			// Humano na esquerda: teclado, mouse ou dedo; computador na direita
			const dedo = this._alvoDoDedo(0, largura);

			if (teclas[Tecla.CIMA]) esquerda.incPy(esquerda.vel * -1);
			else if (teclas[Tecla.BAIXO]) esquerda.incPy(esquerda.vel);
			else if (dedo !== null) segue(esquerda, dedo);
			else if (fonte === 'mouse') segue(esquerda, mouseY);

			this._computador();
		} else {
			const dedoEsquerdo = this._alvoDoDedo(0, largura / 2);
			const dedoDireito = this._alvoDoDedo(largura / 2, largura);

			if (teclas[Tecla.CIMA]) esquerda.incPy(esquerda.vel * -1);
			else if (teclas[Tecla.BAIXO]) esquerda.incPy(esquerda.vel);
			else if (dedoEsquerdo !== null) segue(esquerda, dedoEsquerdo);

			segue(direita, dedoDireito !== null ? dedoDireito : mouseY);
		}

		this._validaPosicao(esquerda);
		this._validaPosicao(direita);

		if (this.reiniciarJogada) {
			this.reiniciarJogada = false;
			bola.inverteX();
			bola.setVel(this.jogo.velocidade);
			centraliza(bola, largura, altura);
			bola.teleporta();
		} else {
			this.reiniciarJogada = this._validaColisao(bola);

			if (this.reiniciarJogada) this._verificaFimDeJogo();
		}

		this._validaPosicao(bola);

		for (const b of this.bolaArr) {
			if (!b.ativo) continue;

			b.avancaX();
			b.avancaY();

			if (this._validaColisao(b)) {
				b.ativo = false;
				centraliza(b, largura, altura);
				b.teleporta();
			} else {
				this._validaPosicao(b);
			}
		}
	}

	desenhar(ctx, alpha = 1) {
		const { largura, altura } = this;

		// Linha de fundo
		ctx.strokeStyle = '#fff';
		ctx.lineWidth = 1;
		for (let i = 0; i < altura; i += 20) ctx.strokeRect(largura / 2 - 2 + 0.5, i + 0.5, 4, 10);

		this.pontoA.desenha(ctx);
		this.pontoB.desenha(ctx);

		this.bola.desenha(ctx, alpha);
		for (const b of this.bolaArr) b.desenha(ctx, alpha);

		this.esquerda.desenha(ctx, alpha);
		this.direita.desenha(ctx, alpha);

		if (this.jogo.pausado) this.textoPausa.desenhaCentralizado(ctx, 'PAUSA', largura, altura / 2);

		if (this.estado === 'FIM') {
			this.textoFim.desenhaCentralizado(ctx, this.mensagemVencedor, largura, altura / 2);
			this.textoFim.desenhaCentralizado(ctx, 'Voltando ao menu...', largura, altura / 2 + 25);
		}
	}

	_verificaFimDeJogo() {
		const sozinho = this.jogo.umJogador;

		if (this.pontoA.ponto >= PONTOS_VITORIA) {
			this.estado = 'FIM';
			this.mensagemVencedor = sozinho ? 'VOCÊ VENCEU!' : 'JOGADOR DA ESQUERDA VENCEU!';
		} else if (this.pontoB.ponto >= PONTOS_VITORIA) {
			this.estado = 'FIM';
			this.mensagemVencedor = sozinho ? 'O COMPUTADOR VENCEU!' : 'JOGADOR DA DIREITA VENCEU!';
		}
	}

	get fimDeJogo() {
		return this.estado === 'FIM';
	}

	deveVoltarAoMenu() {
		return this.estado === 'FIM' && this.temporizadorFimDeJogo >= DURACAO_FIM_DE_JOGO;
	}

	_validaColisao(b) {
		const { esquerda, direita, largura, altura, jogo } = this;
		let saiu = false;

		if (colide(esquerda, b)) {
			this._rebate(esquerda, b);
		} else if (colide(direita, b)) {
			this._rebate(direita, b);
		} else if (b.px < 0 || b.px + b.largura > largura) {
			saiu = true;

			if (b.px < 0) this.pontoB.add();
			else this.pontoA.add();

			jogo.som.tocar('ponto');
		} else if (b.py <= 0 || b.py + b.altura >= altura) {
			// Colisao no topo ou base da tela
			b.inverteY();
			jogo.som.tocar('parede');
		}

		return saiu;
	}

	_rebate(raquete, bola) {
		const inc = this.inc;
		this.jogo.som.tocar('rebate', 10);

		// O computador "mira" com um pequeno erro novo a cada rebatida do jogador
		if (raquete === this.esquerda) this.erroComputador = Math.floor(Math.random() * 61) - 30;

		let vx = bola.velX;
		let vy = bola.velY;

		if (bola.py < raquete.py + Math.trunc(raquete.altura / 3)) {
			bola.dirY = -1;

			vx += inc;
			vy += inc;

			if (bola.py < raquete.py) vy += inc;
		} else if (bola.py > raquete.py + raquete.altura - Math.trunc(raquete.altura / 3)) {
			bola.dirY = 1;

			vx += inc;
			vy += inc;

			if (bola.py + bola.altura > raquete.py + raquete.altura) vy += inc;
		} else {
			vx += inc;
			vy = 1;
		}

		bola.inverteX();
		bola.incVel(vx, vy);

		if (this.bolaArr.length > 0) {
			if (this.idx < this.bolaArr.length) this.bolaArr[this.idx++].ativo = true;
			else this.idx = 0;
		}
	}

	_validaPosicao(el) {
		if (el.py < 0) el.py = 0;
		else if (el.py + el.altura > this.altura) el.py = this.altura - el.altura;
	}
}

// ---------------------------------------------------------------------------

/** Equivalente a Jogo.java: escolhe o cenario e trata ENTER/ESC. */
export function criar(motor) {
	const jogo = {
		largura: meta.largura,
		altura: meta.altura,
		entrada: motor.entrada,
		som: motor.som,
		velocidade: Bola.VEL_INICIAL,
		modoNormal: true,
		umJogador: true,
		pausado: false,
		cenario: null,

		trocaCenario(Classe) {
			if (this.cenario) this.cenario.descarregar();

			this.pausado = false;
			this.cenario = new Classe(this);
			this.cenario.carregar();
		},

		/** Um quadro de logica (20 por segundo). */
		atualizar() {
			const { teclas } = this.entrada;
			const noJogo = this.cenario instanceof JogoCenario;

			if (teclas[Tecla.BA]) {
				// Pressionou espaco ou enter
				if (!noJogo) this.trocaCenario(JogoCenario);
				else if (this.cenario.fimDeJogo) this.trocaCenario(InicioCenario);
				else this.pausado = !this.pausado;

				this.entrada.liberaTeclas();
			} else if (teclas[Tecla.BB]) {
				// Pressionou ESC
				if (noJogo) this.trocaCenario(InicioCenario);

				this.entrada.liberaTeclas();
			}

			this.cenario.atualizar();

			if (this.cenario instanceof JogoCenario && this.cenario.deveVoltarAoMenu()) {
				this.trocaCenario(InicioCenario);
			}
		},

		/** Desenha o estado atual; alpha interpola entre o quadro anterior e o atual. */
		desenhar(ctx, alpha) {
			ctx.fillStyle = '#000';
			ctx.fillRect(0, 0, this.largura, this.altura);

			this.cenario.desenhar(ctx, alpha);
		},
	};

	jogo.trocaCenario(InicioCenario);
	return jogo;
}

// Exposto para os testes
export const _teste = { Bola, Ponto, InicioCenario, JogoCenario };
