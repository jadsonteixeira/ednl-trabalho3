package metro;

import java.util.List;

public class Main {

    public static void main(String[] args) throws Exception {

        String caminho = args.length > 0 ? args[0] : "dados/metro.json";

        Grafo grafo = LeitorGrafo.lerDeArquivo(caminho);
        grafo.imprimirMatriz("Matriz inicial (M0)", grafo.getMatriz());

        ResultadoFloydWarshall resultado = FloydWarshall.executar(grafo, false);
        grafo.imprimirMatriz("Matriz final (menores distâncias)", resultado.getDistancias());

        imprimirCaminhos(grafo, resultado);
    }

    private static void imprimirCaminhos(Grafo grafo, ResultadoFloydWarshall resultado) {

        System.out.println("Menores caminhos:");

        int total = grafo.getTamanho();

        for (int origem = 0; origem < total; origem++) {

            for (int destino = origem + 1; destino < total; destino++) {
                List<Integer> caminho = resultado.reconstruirCaminho(origem, destino);

                if (caminho.isEmpty()) {
                    System.out.printf("%s → %s: sem caminho%n",
                            grafo.getEstacoes().get(origem).getSigla(),
                            grafo.getEstacoes().get(destino).getSigla());
                    continue;
                }

                StringBuilder rota = new StringBuilder();

                for (int indice : caminho) {
                    if (rota.length() > 0) {
                        rota.append(" → ");
                    }
                    rota.append(grafo.getEstacoes().get(indice).getSigla());
                }

                System.out.printf("%s (%.1f km)%n", rota, resultado.getDistancia(origem, destino));
            }
        }
    }
}
