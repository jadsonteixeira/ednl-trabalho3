package metro;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class Menu {

    private String caminhoAtual;
    private Grafo grafo;
    private ResultadoFloydWarshall resultado;
    private final Scanner entrada = new Scanner(System.in);

    private static final String PASTA_DADOS = "dados";

    public Menu(String caminhoAtual, Grafo grafo, ResultadoFloydWarshall resultado) {
        this.caminhoAtual = caminhoAtual;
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
        System.out.println("7 - Trocar arquivo de dados");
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
            case 7 -> trocarArquivo();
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

    private void trocarArquivo() {

        File[] arquivos = new File(PASTA_DADOS).listFiles((pasta, nome) -> nome.endsWith(".json"));

        if (arquivos == null || arquivos.length == 0) {
            System.out.println("Nenhum arquivo .json encontrado na pasta " + PASTA_DADOS + ".");
            return;
        }

        Arrays.sort(arquivos); // ordem alfabética: metro-10, metro-20, metro-50

        System.out.println("Arquivos disponíveis:");
        for (int i = 0; i < arquivos.length; i++) {
            System.out.printf("%d - %s%n", i + 1, arquivos[i].getName());
        }

        System.out.print("Escolha o arquivo (0 para cancelar): ");
        int escolha = lerOpcao();

        if (escolha < 1 || escolha > arquivos.length) {
            System.out.println("Nenhum arquivo foi trocado.");
            return;
        }

        String novoCaminho = arquivos[escolha - 1].getPath();

        try {
            Grafo novoGrafo = LeitorGrafo.lerDeArquivo(novoCaminho);
            ResultadoFloydWarshall novoResultado = FloydWarshall.executar(novoGrafo, false);

            // Só troca depois que o novo arquivo foi lido e processado com sucesso
            grafo = novoGrafo;
            resultado = novoResultado;
            caminhoAtual = novoCaminho;

            System.out.println("Arquivo carregado: " + arquivos[escolha - 1].getName()
                    + " (" + grafo.getTamanho() + " estações)");

        } catch (IOException | RuntimeException e) {
            System.out.println("Erro ao carregar o arquivo: " + e.getMessage());
            System.out.println("Mantido o arquivo anterior: " + caminhoAtual);
        }
    }
}
