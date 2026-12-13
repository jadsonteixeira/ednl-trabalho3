package metro;

import java.util.Arrays;
import java.util.List;

public class FloydWarshall {

    // >>> AJUSTE AQUI: este método agora só repassa para o de baixo, sem guardar os passos
    public static ResultadoFloydWarshall executar(Grafo grafo, boolean mostrarPassos) {
        return executar(grafo, mostrarPassos, null);
    }

    // >>> ADICIONAR: método com o terceiro parâmetro "passos". Se não for nulo, recebe uma cópia
    // da matriz antes de começar (M0) e uma cópia depois de cada intermediária.
    public static ResultadoFloydWarshall executar(Grafo grafo, boolean mostrarPassos, List<double[][]> passos) {

        int totalEstacoes = grafo.getTamanho();

        // Cópia da matriz, para não alterar a matriz original do grafo
        double[][] distancias = new double[totalEstacoes][totalEstacoes];
        for (int linha = 0; linha < totalEstacoes; linha++) {
            distancias[linha] = grafo.getMatriz()[linha].clone();
        }

        // Guarda por qual estação passamos para melhorar cada par (-1 = trecho direto)
        int[][] intermediarias = new int[totalEstacoes][totalEstacoes];
        for (int linha = 0; linha < totalEstacoes; linha++) {
            Arrays.fill(intermediarias[linha], ResultadoFloydWarshall.SEM_INTERMEDIARIA);
        }

        // >>> ADICIONAR: "foto" da matriz inicial (M0)
        if (passos != null) {
            passos.add(copiar(distancias));
        }

        for (int intermediaria = 0; intermediaria < totalEstacoes; intermediaria++) {

            for (int origem = 0; origem < totalEstacoes; origem++) {

                for (int destino = 0; destino < totalEstacoes; destino++) {

                    double distanciaAtual = distancias[origem][destino];

                    double distanciaPelaIntermediaria =
                            distancias[origem][intermediaria] + distancias[intermediaria][destino];

                    // DIJ > DIK + DKJ
                    // Vale a pena ir da origem até o destino passando pela intermediária?
                    if (distanciaAtual > distanciaPelaIntermediaria) {
                        distancias[origem][destino] = distanciaPelaIntermediaria;
                        intermediarias[origem][destino] = intermediaria;
                    }
                }
            }

            if (mostrarPassos) {
                String sigla = grafo.getEstacoes().get(intermediaria).getSigla();
                grafo.imprimirMatriz("Matriz após intermediária = " + sigla, distancias);
            }

            // >>> ADICIONAR: "foto" da matriz depois desta intermediária
            if (passos != null) {
                passos.add(copiar(distancias));
            }
        }

        return new ResultadoFloydWarshall(distancias, intermediarias);
    }

    // >>> ADICIONAR: método novo, faz uma cópia independente de uma matriz
    private static double[][] copiar(double[][] matriz) {
        double[][] copia = new double[matriz.length][];
        for (int i = 0; i < matriz.length; i++) {
            copia[i] = matriz[i].clone();
        }
        return copia;
    }
}