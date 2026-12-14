package metro.gui;

import java.util.List;
import java.util.function.Function;

import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import metro.MedidorTempo;
import metro.MedidorTempo.Medicao;

public class TelaTempo extends VBox {

    private static final String PASTA_DADOS = "dados";

    // A comparação usa só estes três arquivos (qualquer outro .json da pasta é ignorado)
    private static final List<String> ARQUIVOS = List.of("metro-10.json", "metro-20.json", "metro-50.json");

    private static final int REPETICOES = 1000; // execuções em cada lote de medição

    private final TableView<Medicao> tabela = new TableView<>();
    private final ProgressIndicator indicador = new ProgressIndicator();
    private final Label status = new Label();
    private final Label resumo = new Label();
    private final Button botaoMedir = new Button("Medir novamente");

    private LineChart<Number, Number> grafico;

    public TelaTempo(Runnable aoVoltar) {
        getStyleClass().add("tela");

        HBox corpo = criarCorpo();
        VBox.setVgrow(corpo, Priority.ALWAYS);

        getChildren().addAll(
                Componentes.criarCabecalho(
                        "Medir tempo de execução",
                        "O Floyd-Warshall é executado em cada arquivo e os tempos são comparados",
                        aoVoltar),
                corpo);

        medir(); // já começa medindo ao abrir a tela
    }

    // ===== Layout =====

    private HBox criarCorpo() {
        indicador.setPrefSize(28, 28);
        indicador.setMaxSize(28, 28);

        status.getStyleClass().add("painel-titulo");

        botaoMedir.getStyleClass().add("botao-principal");
        botaoMedir.setOnAction(evento -> medir());

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        HBox barraStatus = new HBox(12, indicador, status, espaco, botaoMedir);
        barraStatus.setAlignment(Pos.CENTER_LEFT);

        resumo.getStyleClass().add("resultado-destaque");
        resumo.setStyle("-fx-font-size: 16px;"); // o estilo "destaque" é grande demais para uma frase
        resumo.setWrapText(true);

        Label nota = new Label("Tempos em segundos, por execução do algoritmo. Cada tempo é a mediana de "
                + MedidorTempo.LOTES + " lotes de " + REPETICOES + " execuções, medidos depois de um"
                + " aquecimento da JVM. Por isso os valores variam um pouco de uma medição para outra.");
        nota.getStyleClass().add("resultado-info");
        nota.setWrapText(true);

        HBox tabelaEGrafico = new HBox(20, criarTabela(), criarGrafico());
        tabelaEGrafico.setAlignment(Pos.TOP_LEFT);
        tabelaEGrafico.setFillHeight(false); // cada um mantém a sua própria altura

        VBox painel = new VBox(14,
                Componentes.criarTituloPainel("Comparação do Floyd-Warshall entre os arquivos"),
                barraStatus,
                tabelaEGrafico,
                resumo,
                nota);
        painel.getStyleClass().add("painel");
        painel.setMaxHeight(Region.USE_PREF_SIZE); // altura só do tamanho do conteúdo
        HBox.setHgrow(painel, Priority.ALWAYS);

        HBox corpo = new HBox(painel);
        corpo.setAlignment(Pos.TOP_CENTER);
        corpo.setPadding(new Insets(0, 32, 24, 32));
        return corpo;
    }

    private TableView<Medicao> criarTabela() {

        tabela.getColumns().add(criarColuna("Arquivo", 150, false, m -> m.arquivo()));
        tabela.getColumns().add(criarColuna("Estações (n)", 120, true, m -> String.valueOf(m.estacoes())));
        tabela.getColumns().add(criarColuna("Operações (n³)", 150, true,
                m -> String.format("%,d", operacoes(m.estacoes()))));
        tabela.getColumns().add(criarColuna("Tempo médio", 170, true,
                m -> String.format("%.7f s", m.mediaMicros() / 1_000_000.0)));

        tabela.setPlaceholder(new Label("Aguardando a medição..."));

        tabela.setStyle("-fx-font-size: 15px;"); // letra
        tabela.setFixedCellSize(46);             // altura de cada linha
        tabela.setPrefHeight(200);               // altura total da tabela
        tabela.setMinHeight(200);
        tabela.setPrefWidth(596);                // largura total da tabela (o resto fica para o gráfico)
        tabela.setMinWidth(596);
        tabela.setMaxWidth(596);
        return tabela;
    }

    private TableColumn<Medicao, String> criarColuna(String titulo, double largura, boolean centralizar,
                                                     Function<Medicao, String> valor) {
        TableColumn<Medicao, String> coluna = new TableColumn<>(titulo);
        coluna.setPrefWidth(largura);
        if (centralizar) {
            coluna.setStyle("-fx-alignment: CENTER;");
        }
        coluna.setCellValueFactory(celula -> new SimpleStringProperty(valor.apply(celula.getValue())));
        return coluna;
    }

    private LineChart<Number, Number> criarGrafico() {
        NumberAxis eixoX = new NumberAxis();
        eixoX.setLabel("Estações (n)");
        eixoX.setForceZeroInRange(false); // o eixo começa perto de 10, não em 0
        eixoX.setMinorTickVisible(false);
        eixoX.setTickLabelFormatter(formatadorDeNumero("%.0f"));

        NumberAxis eixoY = new NumberAxis();
        eixoY.setLabel("Operações (n³)");
        eixoY.setTickLabelFormatter(formatadorDeNumero("%,.0f"));

        grafico = new LineChart<>(eixoX, eixoY);
        grafico.setTitle("Crescimento do número de operações");
        grafico.setLegendVisible(true); // duas séries: a curva e os pontos dos arquivos
        grafico.setAnimated(false);
        grafico.getStyleClass().add("grafico-tempo");

        grafico.setPrefSize(560, 270);
        grafico.setMinSize(380, 270);
        HBox.setHgrow(grafico, Priority.ALWAYS); // ocupa o espaço que sobrar ao lado da tabela
        return grafico;
    }

    // ===== Medição =====

    private void medir() {
        botaoMedir.setDisable(true);
        indicador.setVisible(true);
        status.setText("Medindo... leva alguns segundos.");
        resumo.setText("");
        tabela.getItems().clear();
        grafico.getData().clear();

        long inicio = System.nanoTime();

        // A medição roda em outra thread: assim a janela não trava enquanto o algoritmo é executado
        Task<List<Medicao>> tarefa = new Task<>() {
            @Override
            protected List<Medicao> call() {
                return MedidorTempo.medirArquivos(PASTA_DADOS, ARQUIVOS, REPETICOES);
            }
        };

        tarefa.setOnSucceeded(evento -> {
            double segundos = (System.nanoTime() - inicio) / 1_000_000_000.0;
            mostrarResultado(tarefa.getValue(), segundos);
        });

        tarefa.setOnFailed(evento -> {
            status.setText("Não foi possível medir os tempos.");
            finalizar();
        });

        Thread fio = new Thread(tarefa);
        fio.setDaemon(true); // não impede o programa de fechar
        fio.start();
    }

    private void mostrarResultado(List<Medicao> resultado, double segundos) {

        tabela.getItems().setAll(resultado);

        preencherGrafico(resultado);

        finalizar();

        if (resultado.isEmpty()) {
            status.setText("Nenhum dos arquivos " + ARQUIVOS + " foi encontrado na pasta \""
                    + PASTA_DADOS + "\".");
            return;
        }
        status.setText(String.format("Medição concluída em %.1f s.", segundos));

        Medicao menor = resultado.get(0);
        Medicao maior = resultado.get(resultado.size() - 1);
        if (resultado.size() >= 2 && menor.estacoes() > 0 && menor.mediaMicros() > 0) {
            double razaoEstacoes = (double) maior.estacoes() / menor.estacoes();
            resumo.setText(String.format(
                    "De %d para %d estações (%.1f× mais estações), o número de operações (n³) cresce %.0f×"
                            + " e o tempo medido cresceu %.1f×.",
                    menor.estacoes(), maior.estacoes(), razaoEstacoes,
                    Math.pow(razaoEstacoes, 3), maior.mediaMicros() / menor.mediaMicros()));
        }
    }

    private void finalizar() {
        botaoMedir.setDisable(false);
        indicador.setVisible(false);
    }

    // ===== Apoio =====

    private long operacoes(int estacoes) {
        return (long) estacoes * estacoes * estacoes; // o Floyd-Warshall tem 3 laços aninhados: n × n × n
    }

    private void preencherGrafico(List<Medicao> resultado) {
        XYChart.Series<Number, Number> curva = new XYChart.Series<>();
        curva.setName("Operações = n³");

        XYChart.Series<Number, Number> pontos = new XYChart.Series<>();
        pontos.setName("Arquivos testados");

        if (!resultado.isEmpty()) {
            int menor = resultado.get(0).estacoes();
            int maior = resultado.get(resultado.size() - 1).estacoes();

            // A curva: calculamos n³ para vários valores de n entre o menor e o maior arquivo
            int passo = Math.max(1, (maior - menor) / 40);
            for (int n = menor; n <= maior; n += passo) {
                curva.getData().add(new XYChart.Data<Number, Number>(n, operacoes(n)));
            }
            if ((maior - menor) % passo != 0) { // garante que o maior arquivo termine a curva
                curva.getData().add(new XYChart.Data<Number, Number>(maior, operacoes(maior)));
            }

            // Os pontos: um para cada arquivo
            for (Medicao medicao : resultado) {
                pontos.getData().add(new XYChart.Data<Number, Number>(
                        medicao.estacoes(), operacoes(medicao.estacoes())));
            }
        }

        grafico.getData().setAll(List.of(curva, pontos));
    }

    private StringConverter<Number> formatadorDeNumero(String formato) {

        return new StringConverter<Number>() {
            @Override
            public String toString(Number valor) {
                return String.format(formato, valor.doubleValue());
            }

            @Override
            public Number fromString(String texto) {
                return null; // não usado: o eixo só exibe números, ninguém digita nele
            }
        };
    }
}