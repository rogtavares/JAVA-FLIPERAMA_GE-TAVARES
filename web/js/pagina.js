// Carrega o jogo pedido em jogo.html?g=<nome> e liga os botoes da pagina.

import { Motor, Tecla } from './motor.js';

const JOGOS_DISPONIVEIS = ['telejogo78'];

function mostraErro(mensagem) {
	const caixa = document.getElementById('erro');
	caixa.textContent = mensagem;
	caixa.hidden = false;
}

async function iniciar() {
	const nome = new URLSearchParams(location.search).get('g') || JOGOS_DISPONIVEIS[0];

	if (!JOGOS_DISPONIVEIS.includes(nome)) {
		mostraErro(`Jogo "${nome}" não encontrado.`);
		return;
	}

	const modulo = await import(`./jogos/${nome}.js`);
	const { meta } = modulo;

	document.title = `${meta.titulo} | Fliperama GE Tavares`;
	document.getElementById('titulo').textContent = meta.titulo;

	const lista = document.getElementById('ajuda');
	for (const linha of meta.ajuda) {
		const item = document.createElement('li');
		item.textContent = linha;
		lista.append(item);
	}

	const canvas = document.getElementById('tela');
	canvas.style.setProperty('--proporcao', meta.largura / meta.altura);

	// ?suave=0 desenha so a 20 quadros/s, como a versao desktop
	const suave = new URLSearchParams(location.search).get('suave') !== '0';
	const motor = new Motor(canvas, { ...meta, suave });

	document.getElementById('btn-ok').addEventListener('click', () => motor.apertar(Tecla.BA));
	document.getElementById('btn-menu').addEventListener('click', () => motor.apertar(Tecla.BB));

	// Os sons carregam em segundo plano; o jogo ja pode ser jogado
	motor.som.carregar(meta.sons);

	motor.iniciar(modulo.criar(motor));
}

iniciar().catch((erro) => {
	console.error(erro);
	mostraErro('Não foi possível iniciar o jogo. Abra esta página por um servidor web (veja o README da pasta web).');
});
