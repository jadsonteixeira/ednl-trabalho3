package metro;

import java.util.Arrays;
import java.util.List;

public class FloydWarshall {

    public static ResultadoFloydWarshall executar(Grafo grafo, boolean mostrarPassos) {
        return executar(grafo, mostrarPassos, null);
    }

    public static ResultadoFloydWarshall executar(Grafo grafo, boolean mostrarPassos, List<double[][]> passos) {

        int totalEstacoes = grafo.getTamanho();

        double[][] distancias = new double[totalEstacoes][totalEstacoes];
        for (int linha = 0; linha < totalEstacoes; linha++) {
            distancias[linha] = grafo.getMatriz()[linha].clone();
        }

        int[][] intermediarias = new int[totalEstacoes][totalEstacoes];
        for (int linha = 0; linha < totalEstacoes; linha++) {
            Arrays.fill(intermediarias[linha], ResultadoFloydWarshall.SEM_INTERMEDIARIA);
        }

        if (passos != null) {
            passos.add(copiar(distancias));
        }

        for (int intermediaria = 0; intermediaria < totalEstacoes; intermediaria++) {

            for (int origem = 0; origem < totalEstacoes; origem++) {

                for (int destino = 0; destino < totalEstacoes; destino++) {

                    double distanciaAtual = distancias[origem][destino];

                    double distanciaPelaIntermediaria =
                            distancias[origem][intermediaria] + distancias[intermediaria][destino];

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

            if (passos != null) {
                passos.add(copiar(distancias));
            }
        }

        return new ResultadoFloydWarshall(distancias, intermediarias);
    }


    private static double[][] copiar(double[][] matriz) {

        double[][] copia = new double[matriz.length][];
        for (int i = 0; i < matriz.length; i++) {
            copia[i] = matriz[i].clone();
        }

        return copia;
    }
}