package metro;

public class Main {

    public static void main(String[] args) throws Exception {

        String caminho = args.length > 0 ? args[0] : "dados/metro.json";

        Grafo grafo = LeitorGrafo.lerDeArquivo(caminho);
        grafo.imprimirMatriz("Matriz inicial (M0)", grafo.getMatriz());

        double[][] resultado = FloydWarshall.executar(grafo, true);
        grafo.imprimirMatriz("Matriz final (menores distâncias)", resultado);
    }
}
