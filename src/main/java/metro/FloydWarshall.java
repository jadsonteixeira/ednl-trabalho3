package metro;

import java.util.Arrays;

public class FloydWarshall {

    public static ResultadoFloydWarshall executar(Grafo grafo, boolean mostrarPassos) {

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
        }

        return new ResultadoFloydWarshall(distancias, intermediarias);
    }
}
