# Fliperama Web (GE Tavares)

Versão para navegador dos jogos do Fliperama, em JavaScript puro (Canvas), sem dependências e sem etapa de build.

## Como rodar

Os módulos JavaScript e os sons precisam de um servidor web; abrir o `.html` direto do disco (`file://`) não funciona.

Com o JDK instalado (18 ou mais novo), na raiz do repositório:

```powershell
jwebserver -d web -p 8080
```

Depois abra <http://localhost:8080/jogo.html?g=telejogo78>. Para parar, `Ctrl+C`.

## Jogos disponíveis

| Jogo | Endereço |
|------|----------|
| Telejogo78 | `jogo.html?g=telejogo78` |

Os demais jogos serão portados um a um.

Acrescentando `&suave=0` ao endereço, o desenho volta aos 20 quadros por segundo da versão desktop. Por padrão o desenho é interpolado (suave) e as regras continuam rodando a 20 quadros por segundo, idênticas ao Java.

No Telejogo78 há também o modo **1 jogador contra o computador** (padrão) e o de 2 jogadores, escolhidos no menu.

## Estrutura

```
web/
  jogo.html          player: carrega o jogo pedido em ?g=<nome>
  css/jogo.css
  js/
    motor.js         laço de 20 quadros/s, teclado, mouse, toque e som
    pagina.js        liga a página ao motor
    jogos/           um módulo por jogo (tradução do código Java)
  assets/<jogo>/som/ sons de cada jogo
```

Cada jogo segue a mesma estrutura do Java (`InicioCenario`, `JogoCenario`, `Jogo`), para facilitar a comparação com a versão desktop.

## Controles

Teclado: setas ou WASD, `Enter` (inicia/pausa) e `Esc` (volta ao menu). No celular, use os botões abaixo da tela e arraste o dedo.
