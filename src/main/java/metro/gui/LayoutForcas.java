package metro.gui;

import java.util.List;
import java.util.Random;

import metro.Grafo;
import metro.Trecho;

/**
 * Calcula a posição de cada estação no desenho do grafo.
 *
 * Ideia (algoritmo de Fruchterman-Reingold): o grafo vira um sistema de "ímãs e molas".
 *  - todas as estações se repelem, como ímãs com o mesmo polo;
 *  - estações ligadas por um trecho se atraem, como se houvesse uma mola entre elas.
 * Depois de várias rodadas o sistema se acomoda: estações ligadas ficam perto,
 * e as outras ficam espalhadas pela tela.
 */
public class LayoutForcas {

    private static final int TENTATIVAS = 10; // testamos 10 pontos de partida e ficamos com o melhor
    private static final int RODADAS = 500;   // quantas vezes as forças são aplicadas em cada tentativa

    // Devolve, para cada estação (na ordem do grafo), uma posição {x, y} entre 0 e 1.
    public static double[][] calcular(Grafo grafo) {
        int total = grafo.getTamanho();
        int[][] ligacoes = montarLigacoes(grafo);

        double[][] melhor = new double[total][2];
        int menorCruzamentos = Integer.MAX_VALUE;

        for (int tentativa = 0; tentativa < TENTATIVAS; tentativa++) {
            double[][] posicoes = simular(total, ligacoes, tentativa);
            int cruzamentos = contarCruzamentos(posicoes, ligacoes);

            // Melhor desenho = o que tem menos linhas se cruzando
            if (cruzamentos < menorCruzamentos) {
                menorCruzamentos = cruzamentos;
                melhor = posicoes;
            }
        }
        return melhor;
    }

    // Depois de converter as posições para pixels: se duas estações ficaram perto demais
    // (círculos encostando), empurra as duas para longe uma da outra.
    public static void afastarSobrepostas(double[] x, double[] y, double distanciaMinima,
                                          double minX, double maxX, double minY, double maxY) {
        int total = x.length;

        for (int rodada = 0; rodada < 200; rodada++) {
            boolean mexeu = false;

            for (int i = 0; i < total; i++) {
                for (int j = i + 1; j < total; j++) {
                    double dx = x[j] - x[i];
                    double dy = y[j] - y[i];
                    double distancia = Math.hypot(dx, dy);

                    if (distancia < distanciaMinima) {
                        if (distancia < 1e-6) { // exatamente no mesmo ponto: escolhe uma direção qualquer
                            dx = 1;
                            dy = 0;
                            distancia = 1;
                        }
                        double empurrao = (distanciaMinima - distancia) / 2;
                        x[i] -= dx / distancia * empurrao;
                        y[i] -= dy / distancia * empurrao;
                        x[j] += dx / distancia * empurrao;
                        y[j] += dy / distancia * empurrao;
                        mexeu = true;
                    }
                }
            }

            // Mantém todas dentro da área de desenho
            for (int i = 0; i < total; i++) {
                x[i] = Math.min(maxX, Math.max(minX, x[i]));
                y[i] = Math.min(maxY, Math.max(minY, y[i]));
            }

            if (!mexeu) {
                break; // ninguém está encostando em ninguém: terminou
            }
        }
    }

    // ===== Simulação das forças =====

    private static double[][] simular(int total, int[][] ligacoes, long semente) {
        // Pontos de partida sorteados; a semente fixa faz o resultado ser sempre o mesmo
        Random sorteio = new Random(semente);
        double[][] pos = new double[total][2];
        for (int i = 0; i < total; i++) {
            pos[i][0] = sorteio.nextDouble();
            pos[i][1] = sorteio.nextDouble();
        }

        double distanciaIdeal = Math.sqrt(1.0 / Math.max(total, 1)); // espaço que cabe a cada estação

        for (int rodada = 0; rodada < RODADAS; rodada++) {
            double[][] forca = new double[total][2];

            // 1) Repulsão: todas as estações se afastam umas das outras
            for (int i = 0; i < total; i++) {
                for (int j = 0; j < total; j++) {
                    if (i == j) {
                        continue;
                    }
                    double dx = pos[i][0] - pos[j][0];
                    double dy = pos[i][1] - pos[j][1];
                    double distancia = Math.max(Math.hypot(dx, dy), 0.001);
                    double repulsao = distanciaIdeal * distanciaIdeal / distancia;
                    forca[i][0] += dx / distancia * repulsao;
                    forca[i][1] += dy / distancia * repulsao;
                }
            }

            // 2) Atração: estações ligadas por um trecho se puxam, como uma mola
            for (int[] ligacao : ligacoes) {
                int a = ligacao[0];
                int b = ligacao[1];
                double dx = pos[a][0] - pos[b][0];
                double dy = pos[a][1] - pos[b][1];
                double distancia = Math.max(Math.hypot(dx, dy), 0.001);
                double atracao = distancia * distancia / distanciaIdeal;
                forca[a][0] -= dx / distancia * atracao;
                forca[a][1] -= dy / distancia * atracao;
                forca[b][0] += dx / distancia * atracao;
                forca[b][1] += dy / distancia * atracao;
            }

            // 3) Move cada estação na direção da força. O passo máximo diminui a cada rodada
            //    ("esfriamento"), para o desenho ir se acomodando em vez de ficar tremendo.
            double passoMaximo = 0.1 * (1.0 - (double) rodada / RODADAS) + 0.001;
            for (int i = 0; i < total; i++) {
                // Gravidade leve: puxa para o centro, para nenhuma estação fugir
                forca[i][0] += (0.5 - pos[i][0]) * 0.3;
                forca[i][1] += (0.5 - pos[i][1]) * 0.3;

                double intensidade = Math.hypot(forca[i][0], forca[i][1]);
                if (intensidade > 0) {
                    double passo = Math.min(intensidade, passoMaximo);
                    pos[i][0] += forca[i][0] / intensidade * passo;
                    pos[i][1] += forca[i][1] / intensidade * passo;
                }
            }
        }

        esticarParaOcuparTudo(pos);
        return pos;
    }

    // Reescala as posições para ocuparem todo o espaço de 0 a 1, nos dois eixos
    private static void esticarParaOcuparTudo(double[][] pos) {
        for (int eixo = 0; eixo < 2; eixo++) {
            double minimo = Double.MAX_VALUE;
            double maximo = -Double.MAX_VALUE;
            for (double[] p : pos) {
                minimo = Math.min(minimo, p[eixo]);
                maximo = Math.max(maximo, p[eixo]);
            }
            double faixa = maximo - minimo;
            for (double[] p : pos) {
                p[eixo] = (faixa < 1e-9) ? 0.5 : (p[eixo] - minimo) / faixa;
            }
        }
    }

    // ===== Apoio =====

    // Cada trecho vira um par de índices de estações
    private static int[][] montarLigacoes(Grafo grafo) {
        List<Trecho> trechos = grafo.getTrechosDiretos();
        int[][] ligacoes = new int[trechos.size()][2];
        for (int t = 0; t < trechos.size(); t++) {
            ligacoes[t][0] = grafo.indiceDe(trechos.get(t).getOrigem());
            ligacoes[t][1] = grafo.indiceDe(trechos.get(t).getDestino());
        }
        return ligacoes;
    }

    // Conta quantos pares de linhas se cruzam (menos cruzamentos = desenho mais limpo)
    private static int contarCruzamentos(double[][] pos, int[][] ligacoes) {
        int cruzamentos = 0;
        for (int i = 0; i < ligacoes.length; i++) {
            for (int j = i + 1; j < ligacoes.length; j++) {
                int a = ligacoes[i][0], b = ligacoes[i][1];
                int c = ligacoes[j][0], d = ligacoes[j][1];

                boolean compartilhamEstacao = (a == c || a == d || b == c || b == d);
                if (!compartilhamEstacao && seCruzam(pos[a], pos[b], pos[c], pos[d])) {
                    cruzamentos++;
                }
            }
        }
        return cruzamentos;
    }

    // O segmento a-b cruza o segmento c-d?
    private static boolean seCruzam(double[] a, double[] b, double[] c, double[] d) {
        return sentidoAntiHorario(a, c, d) != sentidoAntiHorario(b, c, d)
                && sentidoAntiHorario(a, b, c) != sentidoAntiHorario(a, b, d);
    }

    private static boolean sentidoAntiHorario(double[] a, double[] b, double[] c) {
        return (c[1] - a[1]) * (b[0] - a[0]) > (b[1] - a[1]) * (c[0] - a[0]);
    }
}