# Trilhus

Aplicação em Java que calcula a **menor distância entre estações do metrô de São Paulo** usando o algoritmo de **Floyd-Warshall**.
Trabalho de Estrutura de Dados Não Lineares (IFRN, Campus Nova Cruz).

## O que o sistema faz

O Trilhus lê uma rede de metrô de um arquivo JSON, calcula a menor distância entre **todos os pares de estações** e mostra os resultados numa interface gráfica (JavaFX). O menu principal tem oito opções:

- **Listar estações:** tabela das estações e desenho do grafo.
- **Listar trechos diretos:** ligações diretas entre estações, com a distância em km.
- **Consultar menor caminho:** escolhe origem e destino (nas caixas de seleção ou clicando no grafo) e mostra o caminho destacado, a distância total e as estações do percurso.
- **Mostrar matriz inicial e final:** as duas matrizes lado a lado, com o que mudou em destaque (arquivo de 10 estações).
- **Mostrar passo a passo do algoritmo:** uma matriz para cada estação intermediária, com a conta de cada mudança (arquivo de 4 estações).
- **Medir tempo de execução:** roda o algoritmo nos arquivos de 10, 20 e 50 estações e compara os tempos.
- **Trocar arquivo de dados:** escolhe qual arquivo da pasta `dados` o programa usa.
- **Sair.**

## Como funciona

O metrô é modelado como um **grafo**: as **estações** são os vértices e os **trechos** entre estações são as arestas, com a distância em km como peso. Os trechos valem nos dois sentidos. O grafo é guardado em uma **matriz de adjacência**, e o algoritmo de Floyd-Warshall (implementado manualmente em `FloydWarshall.java`, sem biblioteca) atualiza essa matriz até ela conter a menor distância entre cada par de estações. Sua complexidade é O(n³).

## Arquivos de dados

Ficam na pasta `dados` e são lidos em tempo de execução:

- `metro-10.json`, `metro-20.json` e `metro-50.json`: redes com 10, 20 e 50 estações.
- `metro.json`: rede de 4 estações, usada no passo a passo.

Formato do arquivo:

```json
{
  "estacoes": [
    { "sigla": "SE", "nome": "Sé", "bairro": "Sé", "linhas": ["Azul", "Vermelha"] },
    { "sigla": "SB", "nome": "São Bento", "bairro": "Centro", "linhas": ["Azul"] }
  ],
  "trechos": [
    { "origem": "SB", "destino": "SE", "distanciaKm": 0.8 }
  ]
}
```

Cada sigla deve ser única, e cada trecho é escrito uma vez só (ele vale nos dois sentidos). Para testar outra rede, coloque um novo `.json` na pasta `dados` e escolha-o em **Trocar arquivo de dados**.

As distâncias são aproximadas, e as estações Lagoa da Palha e Curralinho são fictícias.

## Requisitos

- JDK 17 ou superior.
- Maven, apenas para rodar pelo terminal comum. O JavaFX e a biblioteca Gson (usada só para ler o JSON) são baixados pelo Maven automaticamente.

## Como rodar

### Pelo terminal (com o Maven instalado)

Na pasta do projeto, onde fica o `pom.xml`:

```
mvn javafx:run
```

Para conferir se o Maven está instalado, use `mvn -v`.

### Pelo IntelliJ (sem o Maven instalado)

O IntelliJ já traz um Maven embutido:

1. Abra o projeto e aguarde o Maven carregar as dependências.
2. Abra a aba **Maven** e clique em **Execute Maven Goal** (ícone **m**).
3. Digite `mvn javafx:run` e confirme.

Execute sempre a partir da raiz do projeto, para o programa encontrar a pasta `dados`.

## Estrutura do projeto

```
dados/                      arquivos de entrada (JSON)
src/main/java/metro/        modelo e algoritmo
    Estacao, Trecho         vértice e aresta
    Grafo                   estações e matriz de adjacência
    LeitorGrafo             leitura do JSON
    FloydWarshall           algoritmo de Floyd-Warshall
    ResultadoFloydWarshall  distâncias e caminhos calculados
    MedidorTempo            medição de tempo de execução
    Main, Menu              versão em modo texto (terminal)
src/main/java/metro/gui/    interface gráfica (JavaFX)
    TrilhusApp, Launcher    janela e navegação entre telas
    Tela*                   uma classe para cada tela do menu
    PainelGrafo             desenho do grafo
    LayoutForcas            posição das estações no desenho
src/main/resources/         imagens e CSS
pom.xml                     dependências e configuração do Maven
```