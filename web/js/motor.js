// Motor do Fliperama Web (GE Tavares).
//
// Reproduz o esqueleto dos jogos em Java: cenarios com carregar/descarregar/
// atualizar/desenhar, um laco a 20 quadros por segundo, teclado, mouse, toque e
// som. Nada aqui toca no DOM ao ser importado, entao a logica dos jogos pode
// ser testada no Node.

export const Tecla = Object.freeze({ CIMA: 0, BAIXO: 1, ESQUERDA: 2, DIREITA: 3, BA: 4, BB: 5 });

const MAPA_TECLAS = {
	ArrowUp: Tecla.CIMA,
	KeyW: Tecla.CIMA,
	ArrowDown: Tecla.BAIXO,
	KeyS: Tecla.BAIXO,
	ArrowLeft: Tecla.ESQUERDA,
	KeyA: Tecla.ESQUERDA,
	ArrowRight: Tecla.DIREITA,
	KeyD: Tecla.DIREITA,
	Enter: Tecla.BA,
	Space: Tecla.BA,
	Escape: Tecla.BB,
};

// Alguns navegadores/dispositivos mandam so `key`, sem `code`
const MAPA_POR_KEY = {
	ArrowUp: Tecla.CIMA,
	w: Tecla.CIMA,
	W: Tecla.CIMA,
	ArrowDown: Tecla.BAIXO,
	s: Tecla.BAIXO,
	S: Tecla.BAIXO,
	ArrowLeft: Tecla.ESQUERDA,
	a: Tecla.ESQUERDA,
	A: Tecla.ESQUERDA,
	ArrowRight: Tecla.DIREITA,
	d: Tecla.DIREITA,
	D: Tecla.DIREITA,
	Enter: Tecla.BA,
	' ': Tecla.BA,
	Escape: Tecla.BB,
};

function teclaDoEvento(e) {
	return MAPA_TECLAS[e.code] ?? MAPA_POR_KEY[e.key];
}

// ---------------------------------------------------------------------------
// Elementos e utilitarios (equivalentes a base/Elemento.java e base/Util.java)
// ---------------------------------------------------------------------------

export class Elemento {
	constructor(px = 0, py = 0, largura = 0, altura = 0) {
		this.px = px;
		this.py = py;
		this.largura = largura;
		this.altura = altura;
		this.vel = 0;
		this.ativo = false;
		this.cor = null;
	}

	incPx(x) {
		this.px += x;
	}

	incPy(y) {
		this.py += y;
	}

	atualiza() {}

	// Movimento suave: a logica anda a 20 quadros/s e o desenho interpola entre
	// a posicao do quadro anterior e a atual.

	/** Guarda a posicao atual como "anterior". Chamar no inicio de cada quadro de logica. */
	salvaAnterior() {
		this.pxAnt = this.px;
		this.pyAnt = this.py;
	}

	/** Marca um salto (reposicionamento): o desenho nao desliza ate o novo ponto. */
	teleporta() {
		this.salvaAnterior();
	}

	/** Posicao de desenho; alpha vai de 0 (quadro anterior) a 1 (quadro atual). */
	xSuave(alpha) {
		const ant = this.pxAnt ?? this.px;
		return ant + (this.px - ant) * alpha;
	}

	ySuave(alpha) {
		const ant = this.pyAnt ?? this.py;
		return ant + (this.py - ant) * alpha;
	}

	desenha(ctx, alpha = 1) {
		ctx.fillStyle = this.cor;
		ctx.fillRect(this.xSuave(alpha), this.ySuave(alpha), this.largura, this.altura);
	}
}

export class Texto extends Elemento {
	constructor(fonte = '16px Tahoma, Verdana, sans-serif') {
		super();
		this.fonte = fonte;
	}

	desenha(ctx, texto, px = this.px, py = this.py) {
		if (this.cor) ctx.fillStyle = this.cor;
		ctx.font = this.fonte;
		ctx.textAlign = 'left';
		ctx.textBaseline = 'alphabetic';
		ctx.fillText(texto, px, py);
	}

	desenhaCentralizado(ctx, texto, larguraArea, py) {
		if (this.cor) ctx.fillStyle = this.cor;
		ctx.font = this.fonte;
		ctx.textAlign = 'center';
		ctx.textBaseline = 'alphabetic';
		ctx.fillText(texto, larguraArea / 2, py);
		ctx.textAlign = 'left';
	}
}

/** Menu de uma linha: "Rotulo: <opcao>", trocado com esquerda/direita. */
export class Menu extends Texto {
	constructor(rotulo) {
		super();
		this.rotulo = rotulo;
		this.opcoes = [];
		this.idx = 0;
		this.selecionado = false;
		this.largura = 120;
		this.altura = 20;
		this.cor = '#fff';
	}

	addOpcoes(...opcoes) {
		this.opcoes = opcoes;
	}

	get opcaoId() {
		return this.idx;
	}

	trocaOpcao(esquerda) {
		if (!this.selecionado || !this.ativo) return;

		this.idx += esquerda ? -1 : 1;

		if (this.idx < 0) this.idx = this.opcoes.length - 1;
		else if (this.idx === this.opcoes.length) this.idx = 0;
	}

	desenha(ctx) {
		if (this.opcoes.length === 0) return;

		super.desenha(ctx, `${this.rotulo}: <${this.opcoes[this.idx]}>`, this.px, this.py + this.altura);

		if (this.selecionado) {
			ctx.fillStyle = this.cor;
			ctx.fillRect(this.px, this.py + this.altura + 5, this.largura + 1, 1);
		}
	}
}

/** Colisao entre retangulos (so conta se os dois estiverem ativos). */
export function colide(a, b) {
	if (!a.ativo || !b.ativo) return false;

	return (
		a.px + a.largura > b.px && a.px < b.px + b.largura && a.py + a.altura > b.py && a.py < b.py + b.altura
	);
}

/** Centraliza com divisao inteira, como no Java. Passe 0 para nao mexer no eixo. */
export function centraliza(el, larg, alt) {
	if (alt > 0) el.py = Math.trunc(alt / 2) - Math.trunc(el.altura / 2);
	if (larg > 0) el.px = Math.trunc(larg / 2) - Math.trunc(el.largura / 2);
}

// ---------------------------------------------------------------------------
// Entrada
// ---------------------------------------------------------------------------

export class Entrada {
	constructor(largura, altura) {
		this.teclas = new Array(6).fill(false);
		/** Teclas apertadas que ainda nao foram vistas por nenhum quadro. */
		this.naoVistas = new Array(6).fill(false);
		/** Teclas ja soltas, mas mantidas ate um quadro enxerga-las (toque rapido). */
		this.soltarDepois = new Array(6).fill(false);
		this.mouseY = Math.trunc(altura / 2);
		/** Ultimo dispositivo usado para mover: 'teclado' ou 'mouse'. */
		this.fonte = 'teclado';
		/** Cliques e toques novos desde o ultimo quadro, em coordenadas do jogo. */
		this.toques = [];
		/** Dedos apoiados na tela agora: id -> {x, y}. */
		this.dedos = new Map();
	}

	liberaTeclas() {
		this.teclas.fill(false);
		this.naoVistas.fill(false);
		this.soltarDepois.fill(false);
	}

	pressiona(tecla) {
		this.teclas[tecla] = true;
		this.naoVistas[tecla] = true;
		this.soltarDepois[tecla] = false;
	}

	solta(tecla) {
		// Se nenhum quadro viu a tecla ainda, segura ate o proximo
		if (this.naoVistas[tecla]) this.soltarDepois[tecla] = true;
		else this.teclas[tecla] = false;
	}

	/** Chamado no fim de cada quadro. */
	fimDoQuadro() {
		this.naoVistas.fill(false);

		for (let t = 0; t < this.soltarDepois.length; t++) {
			if (this.soltarDepois[t]) {
				this.teclas[t] = false;
				this.soltarDepois[t] = false;
			}
		}

		this.toques.length = 0;
	}
}

// ---------------------------------------------------------------------------
// Som (Web Audio). Cada efeito tem no maximo uma reproducao por vez, como o
// Clip do Java (para e recomeca).
// ---------------------------------------------------------------------------

export class Som {
	constructor() {
		this.ctx = null;
		this.buffers = new Map();
		this.tocando = new Map();
		const AC = globalThis.AudioContext || globalThis.webkitAudioContext;
		if (AC) this.ctx = new AC();
	}

	async carregar(mapa) {
		if (!this.ctx) return;

		await Promise.all(
			Object.entries(mapa).map(async ([nome, url]) => {
				try {
					const resposta = await fetch(url);
					const dados = await resposta.arrayBuffer();
					this.buffers.set(nome, await this.ctx.decodeAudioData(dados));
				} catch (erro) {
					console.warn(`Sem o som "${nome}":`, erro);
				}
			}),
		);
	}

	/** Navegadores so liberam o audio depois de um gesto do usuario. */
	desbloquear() {
		if (this.ctx && this.ctx.state === 'suspended') this.ctx.resume();
	}

	tocar(nome, ganhoDb = 0) {
		const buffer = this.buffers.get(nome);
		if (!this.ctx || !buffer || this.ctx.state !== 'running') return;

		const anterior = this.tocando.get(nome);
		if (anterior) {
			try {
				anterior.stop();
			} catch (e) {
				// ja terminou
			}
		}

		const fonte = this.ctx.createBufferSource();
		fonte.buffer = buffer;

		const ganho = this.ctx.createGain();
		ganho.gain.value = Math.pow(10, ganhoDb / 20);

		fonte.connect(ganho).connect(this.ctx.destination);
		fonte.start();
		this.tocando.set(nome, fonte);
	}
}

// ---------------------------------------------------------------------------
// Motor: liga canvas, entrada e laco de quadros
// ---------------------------------------------------------------------------

export class Motor {
	/**
	 * @param canvas elemento <canvas>
	 * @param opcoes {largura, altura, fps, suave}; suave=false desenha so a cada
	 *        quadro de logica (visual "classico" de 20 quadros/s)
	 */
	constructor(canvas, { largura, altura, fps = 20, suave = true }) {
		this.canvas = canvas;
		this.largura = largura;
		this.altura = altura;
		this.suave = suave;
		this.intervalo = 1000 / fps;
		this.entrada = new Entrada(largura, altura);
		this.som = new Som();
		this.jogo = null;

		// Resolucao interna proporcional a tela (texto nitido em telas retina)
		const k = Math.min(2, Math.max(1, Math.ceil(globalThis.devicePixelRatio || 1)));
		canvas.width = largura * k;
		canvas.height = altura * k;
		this.ctx = canvas.getContext('2d');
		this.ctx.setTransform(k, 0, 0, k, 0, 0);

		canvas.style.touchAction = 'none';
		this._ligaEventos();
	}

	/** Simula o pressionar de uma tecla (botoes da pagina). */
	apertar(tecla) {
		this.som.desbloquear();
		this.entrada.pressiona(tecla);
		this.entrada.solta(tecla);
	}

	/**
	 * @param jogo objeto com atualizar() (um quadro de logica) e
	 *        desenhar(ctx, alpha) (alpha: 0..1 entre o quadro anterior e o atual)
	 */
	iniciar(jogo) {
		this.jogo = jogo;
		let proxima = 0;
		let ultimaLogica = 0;

		const passo = (agora) => {
			let houveLogica = false;

			if (agora >= proxima) {
				this.jogo.atualizar();
				this.entrada.fimDoQuadro();
				ultimaLogica = agora;
				proxima = agora + this.intervalo;
				houveLogica = true;
			}

			if (this.suave || houveLogica) {
				const alpha = this.suave ? Math.min(1, (agora - ultimaLogica) / this.intervalo) : 1;
				this.jogo.desenhar(this.ctx, alpha);
				this._assinatura();
			}

			requestAnimationFrame(passo);
		};

		requestAnimationFrame(passo);
	}

	_assinatura() {
		const ctx = this.ctx;
		ctx.fillStyle = '#ffd700';
		ctx.font = '14px Tahoma, Verdana, sans-serif';
		ctx.textAlign = 'left';
		ctx.textBaseline = 'alphabetic';
		ctx.fillText('GE Tavares', 10, this.altura - 8);
	}

	_pontoDoJogo(e) {
		const r = this.canvas.getBoundingClientRect();
		return {
			x: ((e.clientX - r.left) * this.largura) / r.width,
			y: ((e.clientY - r.top) * this.altura) / r.height,
		};
	}

	_ligaEventos() {
		const entrada = this.entrada;

		window.addEventListener('keydown', (e) => {
			const tecla = teclaDoEvento(e);
			if (tecla === undefined || e.ctrlKey || e.metaKey || e.altKey) return;

			this.som.desbloquear();
			entrada.pressiona(tecla);
			if (tecla === Tecla.CIMA || tecla === Tecla.BAIXO) entrada.fonte = 'teclado';
			e.preventDefault();
		});

		window.addEventListener('keyup', (e) => {
			const tecla = teclaDoEvento(e);
			if (tecla === undefined) return;

			entrada.solta(tecla);
			e.preventDefault();
		});

		// Perdeu o foco: solta tudo para a raquete nao ficar "presa"
		window.addEventListener('blur', () => entrada.liberaTeclas());

		const c = this.canvas;

		c.addEventListener('pointerdown', (e) => {
			this.som.desbloquear();
			const p = this._pontoDoJogo(e);
			entrada.toques.push(p);

			if (e.pointerType === 'mouse') {
				entrada.mouseY = p.y;
				entrada.fonte = 'mouse';
			} else {
				entrada.dedos.set(e.pointerId, p);
				c.setPointerCapture(e.pointerId);
			}
		});

		c.addEventListener('pointermove', (e) => {
			const p = this._pontoDoJogo(e);

			if (e.pointerType === 'mouse') {
				entrada.mouseY = p.y;
				entrada.fonte = 'mouse';
			} else if (entrada.dedos.has(e.pointerId)) entrada.dedos.set(e.pointerId, p);
		});

		const solta = (e) => entrada.dedos.delete(e.pointerId);
		c.addEventListener('pointerup', solta);
		c.addEventListener('pointercancel', solta);
	}
}
