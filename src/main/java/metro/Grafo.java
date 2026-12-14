package metro;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Grafo {

    public static final double INF = Double.POSITIVE_INFINITY;

    private final List<Estacao> estacoes;
    private final double[][] matriz;

    public Grafo(List<Estacao> estacoes) {
        this.estacoes = estacoes;
        int n = estacoes.size();
        this.matriz = new double[n][n];

        for (int i = 0; i < n; i++) {
            Arrays.fill(matriz[i], INF);
            matriz[i][i] = 0; // distância de uma estação até ela mesma
        }
    }

    public void adicionarTrecho(String siglaOrigem, String siglaDestino, double distanciaKm) {

        int origem = indiceDe(siglaOrigem);
        int destino = indiceDe(siglaDestino);
        matriz[origem][destino] = distanciaKm;
        matriz[destino][origem] = distanciaKm; // metrô anda nos dois sentidos
    }

    public int indiceDe(String sigla) {

        for (int i = 0; i < estacoes.size(); i++) {
            if (estacoes.get(i).getSigla().equals(sigla)) {
                return i;
            }
        }

        throw new IllegalArgumentException("Estação não encontrada: " + sigla);
    }

    public int getTamanho() {
        return estacoes.size();
    }

    public List<Estacao> getEstacoes() {
        return estacoes;
    }

    public double[][] getMatriz() {
        return matriz;
    }

    public void imprimirMatriz(String titulo, double[][] m) {

        System.out.println(titulo);
        System.out.printf("%6s", "");
        for (Estacao e : estacoes) {
            System.out.printf("%7s", e.getSigla());
        }

        System.out.println();
        for (int i = 0; i < m.length; i++) {
            System.out.printf("%6s", estacoes.get(i).getSigla());

            for (int j = 0; j < m.length; j++) {
                String valor = Double.isInfinite(m[i][j]) ? "∞" : String.format("%.1f", m[i][j]);
                System.out.printf("%7s", valor);
            }
            System.out.println();
        }
        System.out.println();
    }

    public List<Trecho> getTrechosDiretos() {

        List<Trecho> trechos = new ArrayList<>();
        for (int i = 0; i < estacoes.size(); i++) {
            for (int j = i + 1; j < estacoes.size(); j++) {
                if (matriz[i][j] != INF) {
                    trechos.add(new Trecho(
                            estacoes.get(i).getSigla(),
                            estacoes.get(j).getSigla(),
                            matriz[i][j]));
                }
            }
        }

        return trechos;
    }
}
