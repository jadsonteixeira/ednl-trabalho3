package metro;

import java.util.ArrayList;
import java.util.List;

public class ResultadoFloydWarshall {

    public static final int SEM_INTERMEDIARIA = -1;

    private final double[][] distancias;
    private final int[][] intermediarias;

    public ResultadoFloydWarshall(double[][] distancias, int[][] intermediarias) {
        this.distancias = distancias;
        this.intermediarias = intermediarias;
    }

    public double[][] getDistancias() {
        return distancias;
    }

    public double getDistancia(int origem, int destino) {
        return distancias[origem][destino];
    }

    // Devolve os índices das estações do caminho, na ordem. Lista vazia = não existe caminho.
    public List<Integer> reconstruirCaminho(int origem, int destino) {
        List<Integer> caminho = new ArrayList<>();

        if (distancias[origem][destino] == Grafo.INF) {
            return caminho;
        }

        caminho.add(origem);
        adicionarEstacoesEntre(origem, destino, caminho);
        if (origem != destino) {
            caminho.add(destino);
        }
        return caminho;
    }

    // Adiciona, em ordem, só as estações que ficam ENTRE a origem e o destino
    private void adicionarEstacoesEntre(int origem, int destino, List<Integer> caminho) {
        int intermediaria = intermediarias[origem][destino];

        if (intermediaria == SEM_INTERMEDIARIA) {
            return; // trecho direto, não há ninguém no meio
        }

        adicionarEstacoesEntre(origem, intermediaria, caminho);
        caminho.add(intermediaria);
        adicionarEstacoesEntre(intermediaria, destino, caminho);
    }
}
