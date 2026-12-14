package metro.gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import metro.FloydWarshall;
import metro.Grafo;
import metro.LeitorGrafo;

public class TelaMatrizes extends VBox {

    // Esta tela existe só para mostrar que o algoritmo funciona, então usa sempre o arquivo pequeno:
    // com 20 ou 50 estações a matriz não caberia na tela.
    private static final String ARQUIVO = "dados/metro-10.json";

    private static final double LARGURA_CELULA = 46;
    private static final double ALTURA_CELULA = 28;

    public TelaMatrizes(Runnable aoVoltar) {
        getStyleClass().add("tela");

        try {
            Grafo grafo = LeitorGrafo.lerDeArquivo(ARQUIVO);
            double[][] inicial = grafo.getMatriz();
            double[][] finalizada = FloydWarshall.executar(grafo, false).getDistancias();

            getChildren().addAll(
                    Componentes.criarCabecalho("Matriz inicial e matriz final",
                            "Arquivo metro-10.json: " + resumir(inicial, finalizada), aoVoltar),
                    criarCorpo(grafo, inicial, finalizada));

        } catch (Exception e) {
            getChildren().addAll(
                    Componentes.criarCabecalho("Matriz inicial e matriz final",
                            "Não foi possível ler o arquivo", aoVoltar),
                    criarCorpoComErro());
        }
    }

    // ===== Resumo mostrado no cabeçalho =====

    // Conta o que o algoritmo fez (cada par de estações é contado uma vez, pois a matriz é simétrica)
    private String resumir(double[][] inicial, double[][] finalizada) {
        int descobertos = 0;  // não tinham ligação direta (∞) e passaram a ter caminho
        int melhorados = 0;   // tinham ligação direta, mas existe um caminho mais curto
        int semCaminho = 0;   // continuam sem caminho nenhum

        for (int i = 0; i < inicial.length; i++) {
            for (int j = i + 1; j < inicial.length; j++) {
                if (Double.isInfinite(inicial[i][j]) && !Double.isInfinite(finalizada[i][j])) {
                    descobertos++;
                } else if (finalizada[i][j] < inicial[i][j]) {
                    melhorados++;
                } else if (Double.isInfinite(finalizada[i][j])) {
                    semCaminho++;
                }
            }
        }

        String texto = "o algoritmo encontrou caminho para " + descobertos
                + " pares sem ligação direta e encurtou " + melhorados + " trechos diretos";
        if (semCaminho > 0) {
            texto += " (" + semCaminho + " pares continuam sem caminho)";
        }
        return texto + ".";
    }

    // ===== Layout =====

    private VBox criarCorpo(Grafo grafo, double[][] inicial, double[][] finalizada) {
        VBox painelInicial = criarPainelMatriz("Matriz inicial (M0): só os trechos diretos",
                criarMatriz(grafo, inicial, inicial, finalizada));
        VBox painelFinal = criarPainelMatriz("Matriz final: menores distâncias (km)",
                criarMatriz(grafo, finalizada, inicial, finalizada));

        HBox.setHgrow(painelInicial, Priority.ALWAYS);
        HBox.setHgrow(painelFinal, Priority.ALWAYS);
        HBox matrizes = new HBox(20, painelInicial, painelFinal);

        VBox corpo = new VBox(16, matrizes, criarLegenda(grafo));
        corpo.setPadding(new Insets(0, 32, 24, 32));
        return corpo;
    }

    private VBox criarCorpoComErro() {
        Label mensagem = new Label("Não foi possível ler o arquivo \"" + ARQUIVO
                + "\". Verifique se ele existe na pasta dados.");
        mensagem.getStyleClass().add("mensagem");
        mensagem.setWrapText(true);

        VBox painel = new VBox(mensagem);
        painel.getStyleClass().add("painel");

        VBox corpo = new VBox(painel);
        corpo.setPadding(new Insets(0, 32, 24, 32));
        return corpo;
    }

    private VBox criarPainelMatriz(String titulo, GridPane matriz) {
        VBox painel = new VBox(12, Componentes.criarTituloPainel(titulo), matriz);
        painel.getStyleClass().add("painel");
        return painel;
    }

    // ===== A matriz em si =====

    // "exibida" é a matriz que vai aparecer neste painel; "inicial" e "finalizada" servem
    // para decidir quais células ganham destaque (as mesmas posições nas duas matrizes).
    private GridPane criarMatriz(Grafo grafo, double[][] exibida, double[][] inicial, double[][] finalizada) {
        GridPane grade = new GridPane();
        grade.setHgap(2);
        grade.setVgap(2);

        int total = grafo.getTamanho();

        // Primeira linha e primeira coluna: as siglas das estações
        grade.add(criarCelula("", "matriz-cabecalho"), 0, 0);
        for (int k = 0; k < total; k++) {
            String sigla = grafo.getEstacoes().get(k).getSigla();
            grade.add(criarCelula(sigla, "matriz-cabecalho"), k + 1, 0);
            grade.add(criarCelula(sigla, "matriz-cabecalho"), 0, k + 1);
        }

        // Valores da matriz
        for (int i = 0; i < total; i++) {
            for (int j = 0; j < total; j++) {
                double valor = exibida[i][j];
                Label celula = criarCelula(
                        Double.isInfinite(valor) ? "∞" : String.format("%.1f", valor),
                        "matriz-celula");

                if (i == j) {
                    celula.getStyleClass().add("matriz-diagonal");
                }
                if (Double.isInfinite(valor)) {
                    celula.getStyleClass().add("matriz-infinito");
                }

                // Destaque: esta posição mudou entre a matriz inicial e a final?
                if (Double.isInfinite(inicial[i][j]) && !Double.isInfinite(finalizada[i][j])) {
                    celula.getStyleClass().add("matriz-descoberta");
                } else if (finalizada[i][j] < inicial[i][j]) {
                    celula.getStyleClass().add("matriz-melhorada");
                }

                Tooltip.install(celula, new Tooltip(
                        grafo.getEstacoes().get(i).getNome() + " → " + grafo.getEstacoes().get(j).getNome()));
                grade.add(celula, j + 1, i + 1);
            }
        }
        return grade;
    }

    private Label criarCelula(String texto, String classe) {
        Label celula = new Label(texto);
        celula.getStyleClass().add(classe);
        celula.setMinSize(LARGURA_CELULA, ALTURA_CELULA);
        celula.setPrefSize(LARGURA_CELULA, ALTURA_CELULA);
        celula.setMaxSize(LARGURA_CELULA, ALTURA_CELULA);
        celula.setAlignment(Pos.CENTER);
        return celula;
    }

    // ===== Legenda: cores e siglas =====

    private VBox criarLegenda(Grafo grafo) {
        HBox cores = new HBox(28,
                criarItemLegenda("#CFE2FF", "Sem ligação direta (∞) → ganhou caminho"),
                criarItemLegenda("#FFE0A3", "Trecho direto encurtado"),
                criarItemLegenda("#E3EAF4", "Diagonal: estação até ela mesma"));
        cores.setAlignment(Pos.CENTER_LEFT);

        StringBuilder siglas = new StringBuilder("Siglas:  ");
        for (int i = 0; i < grafo.getTamanho(); i++) {
            if (i > 0) {
                siglas.append("  ·  ");
            }
            siglas.append(grafo.getEstacoes().get(i).getSigla())
                    .append(" = ")
                    .append(grafo.getEstacoes().get(i).getNome());
        }
        Label rotuloSiglas = new Label(siglas.toString());
        rotuloSiglas.getStyleClass().add("resultado-info");
        rotuloSiglas.setWrapText(true);

        VBox legenda = new VBox(8, cores, rotuloSiglas);
        legenda.getStyleClass().add("painel");
        return legenda;
    }

    // Quadradinho colorido + texto
    private HBox criarItemLegenda(String corHex, String texto) {
        Region amostra = new Region();
        amostra.setMinSize(22, 14);
        amostra.setPrefSize(22, 14);
        amostra.setMaxSize(22, 14);
        amostra.setStyle("-fx-background-color: " + corHex + "; -fx-background-radius: 4;");

        Label rotulo = new Label(texto);
        rotulo.getStyleClass().add("resultado-info");

        HBox item = new HBox(8, amostra, rotulo);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }
}