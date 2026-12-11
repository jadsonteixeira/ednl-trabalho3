package metro;

public class Main {

    public static void main(String[] args) throws Exception {

        String caminho = args.length > 0 ? args[0] : "dados/metro-10.json";

        Grafo grafo = LeitorGrafo.lerDeArquivo(caminho);

        ResultadoFloydWarshall resultado = FloydWarshall.executar(grafo, false);

        new Menu(caminho, grafo, resultado).iniciar();
    }
}
