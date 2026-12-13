package metro.gui;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import metro.FloydWarshall;
import metro.Grafo;
import metro.LeitorGrafo;

public class TelaPassoAPasso extends VBox {

    // Tela pensada para o arquivo pequeno (4 estações): com mais estações os painéis não caberiam.
    // Se o seu arquivo de 4 estações tiver outro nome ou estiver em outra pasta, ajuste aqui.
    private static final String ARQUIVO = "dados/metro.json";

    private static final double LARGURA_CELULA = 38;
    private static final double ALTURA_CELULA = 34;

    public TelaPassoAPasso(Runnable aoVoltar) {
        getStyleClass().add("tela");

        try {
            Grafo grafo = LeitorGrafo.lerDeArquivo(ARQUIVO);

            // O algoritmo devolve uma "foto" da matriz antes de começar (M0) e depois de cada intermediária
            List<double[][]> passos = new ArrayList<>();
            FloydWarshall.executar(grafo, false, passos);

            getChildren().addAll(
                    Componentes.criarCabecalho("Passo a passo do algoritmo",
                            "Arquivo metro.json (" + grafo.getTamanho() + " estações): uma matriz para o início"
                                    + " e uma para cada estação intermediária k",
                            aoVoltar),
                    criarCorpo(grafo, passos));

        } catch (Exception e) {
            getChildren().addAll(
                    Componentes.criarCabecalho("Passo a passo do algoritmo",
                            "Não foi possível ler o arquivo", aoVoltar),
                    criarCorpoComErro());
        }
    }

    // ===== Layout =====

    private VBox criarCorpo(Grafo grafo, List<double[][]> passos) {
        HBox matrizes = new HBox(14);
        for (int p = 0; p < passos.size(); p++) {
            VBox painel = criarPainelPasso(grafo, passos, p);
            HBox.setHgrow(painel, Priority.ALWAYS);
            matrizes.getChildren().add(painel);
        }

        VBox corpo = new VBox(16, matrizes, criarLegenda());
        corpo.setPadding(new Insets(0, 32, 24, 32));
        return corpo;
    }

    private VBox criarCorpoComErro() {
        Label mensagem = new Label("Não foi possível ler o arquivo \"" + ARQUIVO
                + "\". Verifique se ele existe na pasta indicada.");
        mensagem.getStyleClass().add("mensagem");
        mensagem.setWrapText(true);

        VBox painel = new VBox(mensagem);
        painel.getStyleClass().add("painel");

        VBox corpo = new VBox(painel);
        corpo.setPadding(new Insets(0, 32, 24, 32));
        return corpo;
    }

    // Um painel por matriz: p = 0 é a inicial; p >= 1 é a matriz depois da intermediária k = p - 1
    private VBox criarPainelPasso(Grafo grafo, List<double[][]> passos, int p) {
        double[][] atual = passos.get(p);
        double[][] anterior = (p == 0) ? null : passos.get(p - 1);
        int k = p - 1; // índice da estação intermediária deste passo (-1 na matriz inicial)

        String titulo = (p == 0) ? "M0 · inicial" : "M" + p + " · k = " + sigla(grafo, k);

        VBox painel = new VBox(10,
                Componentes.criarTituloPainel(titulo),
                criarMatriz(grafo, atual, anterior, k),
                criarExplicacao(grafo, anterior, atual, k));
        painel.getStyleClass().add("painel");
        painel.setStyle("-fx-padding: 12;"); // painéis mais estreitos, para caberem 5 lado a lado
        return painel;
    }

    // ===== A matriz de um passo =====

    // "anterior" é a matriz do passo anterior (null na inicial): serve para destacar o que mudou.
    // "k" é a intermediária do passo: sua linha e coluna ganham borda amarela.
    private GridPane criarMatriz(Grafo grafo, double[][] atual, double[][] anterior, int k) {
        GridPane grade = new GridPane();
        grade.setHgap(2);
        grade.setVgap(2);

        int total = grafo.getTamanho();

        // Primeira linha e primeira coluna: as siglas (a de k fica em amarelo)
        grade.add(criarCelula("", "matriz-cabecalho"), 0, 0);
        for (int x = 0; x < total; x++) {
            Label colunaTitulo = criarCelula(sigla(grafo, x), "matriz-cabecalho");
            Label linhaTitulo = criarCelula(sigla(grafo, x), "matriz-cabecalho");
            if (x == k) {
                colunaTitulo.getStyleClass().add("matriz-cabecalho-k");
                linhaTitulo.getStyleClass().add("matriz-cabecalho-k");
            }
            grade.add(colunaTitulo, x + 1, 0);
            grade.add(linhaTitulo, 0, x + 1);
        }

        // Valores da matriz
        for (int i = 0; i < total; i++) {
            for (int j = 0; j < total; j++) {
                Label celula = criarCelula(formatar(atual[i][j]), "matriz-celula");

                if (i == j) {
                    celula.getStyleClass().add("matriz-diagonal");
                }
                if (Double.isInfinite(atual[i][j])) {
                    celula.getStyleClass().add("matriz-infinito");
                }
                if (k >= 0 && (i == k || j == k)) {
                    celula.getStyleClass().add("matriz-linha-k");
                }

                // Destaque do que mudou em relação à matriz anterior
                if (anterior != null) {
                    if (Double.isInfinite(anterior[i][j]) && !Double.isInfinite(atual[i][j])) {
                        celula.getStyleClass().add("matriz-descoberta");
                    } else if (atual[i][j] < anterior[i][j]) {
                        celula.getStyleClass().add("matriz-melhorada");
                    }
                }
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

    // ===== Texto embaixo de cada matriz =====

    private VBox criarExplicacao(Grafo grafo, double[][] anterior, double[][] atual, int k) {
        VBox texto = new VBox(4);

        if (anterior == null) {
            texto.getChildren().add(criarLinha("Só os trechos diretos. O símbolo ∞ significa sem ligação direta.",
                    "resultado-info"));
            return texto;
        }

        texto.getChildren().add(criarLinha("Passando por " + sigla(grafo, k) + ":", "campo-rotulo"));

        // Cada par de estações é listado uma vez (i < j), pois a matriz é simétrica
        boolean mudouAlgo = false;
        for (int i = 0; i < atual.length; i++) {
            for (int j = i + 1; j < atual.length; j++) {
                if (atual[i][j] != anterior[i][j]) {
                    mudouAlgo = true;
                    // Mostra a conta: d[i][k] + d[k][j]
                    texto.getChildren().add(criarLinha(String.format("%s ↔ %s: %s → %s  (%s + %s)",
                                    sigla(grafo, i), sigla(grafo, j),
                                    formatar(anterior[i][j]), formatar(atual[i][j]),
                                    formatar(anterior[i][k]), formatar(anterior[k][j])),
                            "resultado-info"));
                }
            }
        }

        if (!mudouAlgo) {
            texto.getChildren().add(criarLinha("Nada mudou: passar por " + sigla(grafo, k)
                    + " não encurta nenhum caminho.", "resultado-info"));
        }
        return texto;
    }

    private Label criarLinha(String texto, String classe) {
        Label linha = new Label(texto);
        linha.getStyleClass().add(classe);
        linha.setWrapText(true);
        return linha;
    }

    // ===== Legenda: fórmula e cores =====

    private VBox criarLegenda() {
        Label formula = new Label("Fórmula: se d[i][j] > d[i][k] + d[k][j], então d[i][j] passa a valer"
                + " d[i][k] + d[k][j]. Em palavras: vale a pena ir de i até j passando por k?");
        formula.getStyleClass().add("campo-rotulo");
        formula.setWrapText(true);

        HBox cores = new HBox(28,
                criarItemLegenda("-fx-background-color: #F4F8FD; -fx-border-color: #F5B800; -fx-border-width: 2;"
                                + " -fx-border-radius: 4; -fx-background-radius: 4;",
                        "Linha e coluna da intermediária k (valores usados na soma)"),
                criarItemLegenda("-fx-background-color: #CFE2FF; -fx-background-radius: 4;",
                        "Sem ligação (∞) que ganhou caminho"),
                criarItemLegenda("-fx-background-color: #FFE0A3; -fx-background-radius: 4;",
                        "Distância encurtada"));
        cores.setAlignment(Pos.CENTER_LEFT);

        VBox legenda = new VBox(8, formula, cores);
        legenda.getStyleClass().add("painel");
        return legenda;
    }

    // Quadradinho com o estilo recebido + texto
    private HBox criarItemLegenda(String estiloDaAmostra, String texto) {
        Region amostra = new Region();
        amostra.setMinSize(22, 14);
        amostra.setPrefSize(22, 14);
        amostra.setMaxSize(22, 14);
        amostra.setStyle(estiloDaAmostra);

        Label rotulo = new Label(texto);
        rotulo.getStyleClass().add("resultado-info");

        HBox item = new HBox(8, amostra, rotulo);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    // ===== Apoio =====

    private String sigla(Grafo grafo, int indice) {
        return grafo.getEstacoes().get(indice).getSigla();
    }

    private String formatar(double valor) {
        return Double.isInfinite(valor) ? "∞" : String.format("%.1f", valor);
    }
}