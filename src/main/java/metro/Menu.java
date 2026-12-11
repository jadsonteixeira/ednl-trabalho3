package metro;

import java.util.List;
import java.util.Scanner;

public class Menu {

    private final Grafo grafo;
    private final ResultadoFloydWarshall resultado;
    private final Scanner entrada = new Scanner(System.in);

    public Menu(Grafo grafo, ResultadoFloydWarshall resultado) {
        this.grafo = grafo;
        this.resultado = resultado;
    }

    public void iniciar() {

        int opcao;

        do {
            exibirOpcoes();
            opcao = lerOpcao();
            executarOpcao(opcao);
        } while (opcao != 0);
    }

    private void exibirOpcoes() {

        System.out.println("===== METRÔ - MENORES DISTÂNCIAS (Floyd-Warshall) =====");
        System.out.println("1 - Listar estações");
        System.out.println("2 - Listar trechos diretos");
        System.out.println("3 - Consultar menor caminho entre duas estações");
        System.out.println("4 - Mostrar matriz inicial e final");
        System.out.println("5 - Mostrar passo a passo do algoritmo");
        System.out.println("6 - Medir tempo de execução");
        System.out.println("0 - Sair");
        System.out.print("Escolha uma opção: ");
    }

    private int lerOpcao() {

        try {
            return Integer.parseInt(entrada.nextLine().trim());
        } catch (NumberFormatException e) {
            return -1; // qualquer coisa que não seja número cai em "opção inválida"
        }
    }

    private void executarOpcao(int opcao) {

        System.out.println();

        switch (opcao) {
            case 1 -> listarEstacoes();
            case 2 -> listarTrechosDiretos();
            case 3 -> consultarCaminho();
            case 4 -> mostrarMatrizes();
            case 5 -> mostrarPassoAPasso();
            case 6 -> medirTempo();
            case 0 -> System.out.println("Encerrando o programa...");
            default -> System.out.println("Opção inválida.");
        }

        System.out.println();
    }

    private void listarEstacoes() {

        System.out.println("Estações:");

        for (Estacao e : grafo.getEstacoes()) {
            String integracao = e.isIntegracao() ? " [integração]" : "";
            System.out.printf("%s - %s | Linhas: %s%s%n", e.getSigla(), e, String.join(", ", e.getLinhas()), integracao);
        }
    }

    private void listarTrechosDiretos() {

        System.out.println("Trechos diretos:");

        double[][] matriz = grafo.getMatriz();
        int total = grafo.getTamanho();

        for (int origem = 0; origem < total; origem++) {

            for (int destino = origem + 1; destino < total; destino++) {

                if (matriz[origem][destino] != Grafo.INF) {
                    System.out.printf("%s ↔ %s: %.1f km%n",
                            grafo.getEstacoes().get(origem).getSigla(),
                            grafo.getEstacoes().get(destino).getSigla(),
                            matriz[origem][destino]);
                }
            }
        }
    }

    private void consultarCaminho() {

        try {
            System.out.print("Sigla da estação de origem: ");
            int origem = grafo.indiceDe(entrada.nextLine().trim().toUpperCase());

            System.out.print("Sigla da estação de destino: ");
            int destino = grafo.indiceDe(entrada.nextLine().trim().toUpperCase());

            List<Integer> caminho = resultado.reconstruirCaminho(origem, destino);

            if (caminho.isEmpty()) {
                System.out.println("Não existe caminho entre essas estações.");
                return;
            }

            StringBuilder rota = new StringBuilder();

            for (int indice : caminho) {

                if (rota.length() > 0) {
                    rota.append(" → ");
                }

                Estacao estacao = grafo.getEstacoes().get(indice);
                rota.append(estacao.getNome()).append(" (").append(estacao.getSigla()).append(")");
            }

            System.out.println("Rota: " + rota);
            System.out.printf("Distância total: %.1f km%n", resultado.getDistancia(origem, destino));

        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage()); // sigla que não existe no grafo
        }
    }

    private void mostrarMatrizes() {

        grafo.imprimirMatriz("Matriz inicial (M0)", grafo.getMatriz());
        grafo.imprimirMatriz("Matriz final (menores distâncias)", resultado.getDistancias());
    }

    private void mostrarPassoAPasso() {

        grafo.imprimirMatriz("Matriz inicial (M0)", grafo.getMatriz());
        FloydWarshall.executar(grafo, true); // executa de novo, agora imprimindo cada passo
    }

    private void medirTempo() {

        final int REPETICOES = 1000;

        grafo.imprimirMatriz("Matriz inicial (M0)", grafo.getMatriz());

        // Medida 1: uma única execução (inclui o "aquecimento" da JVM)
        long inicio = System.nanoTime();
        ResultadoFloydWarshall resultadoMedido = FloydWarshall.executar(grafo, false);
        long fim = System.nanoTime();
        double primeiraExecucaoMs = (fim - inicio) / 1_000_000.0;

        grafo.imprimirMatriz("Matriz final (menores distâncias)", resultadoMedido.getDistancias());

        // Medida 2: média de várias execuções, mais estável
        inicio = System.nanoTime();
        for (int i = 0; i < REPETICOES; i++) {
            FloydWarshall.executar(grafo, false);
        }

        fim = System.nanoTime();

        double mediaMs = ((fim - inicio) / 1_000_000.0) / REPETICOES;

        System.out.println("Estações no grafo: " + grafo.getTamanho());
        System.out.printf("Tempo da primeira execução: %.3f ms%n", primeiraExecucaoMs);
        System.out.printf("Tempo médio em %d execuções: %.4f ms%n", REPETICOES, mediaMs);
    }
}
