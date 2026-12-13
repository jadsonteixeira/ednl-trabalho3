package metro.gui;

import java.util.List;
import java.util.function.Function;

import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import metro.MedidorTempo;
import metro.MedidorTempo.Medicao;

public class TelaTempo extends VBox {

    private static final String PASTA_DADOS = "dados";
    private static final int REPETICOES = 1000; // execuções em cada lote de medição

    private final TableView<Medicao> tabela = new TableView<>();
    private final ProgressIndicator indicador = new ProgressIndicator();
    private final Label status = new Label();
    private final Label resumo = new Label();
    private final Button botaoMedir = new Button("Medir novamente");

    // Guardamos o resultado para calcular as colunas "× o menor" (o primeiro é o menor grafo)
    private List<Medicao> medicoes = List.of();

    public TelaTempo(Runnable aoVoltar) {
        getStyleClass().add("tela");

        HBox corpo = criarCorpo();
        VBox.setVgrow(corpo, Priority.ALWAYS);

        getChildren().addAll(
                Componentes.criarCabecalho(
                        "Medir tempo de execução",
                        "O Floyd-Warshall é executado em cada arquivo da pasta e os tempos são comparados",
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

        Label nota = new Label("Cada tempo é a mediana de " + MedidorTempo.LOTES + " lotes de " + REPETICOES
                + " execuções, medidos depois de um aquecimento da JVM. Por isso os valores variam"
                + " um pouco de uma medição para outra. (1 ms = 1.000 µs)");
        nota.getStyleClass().add("resultado-info");
        nota.setWrapText(true);

        VBox painel = new VBox(14,
                Componentes.criarTituloPainel("Floyd-Warshall em cada arquivo da pasta \"" + PASTA_DADOS + "\""),
                barraStatus,
                criarTabela(),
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
        tabela.getColumns().add(criarColuna("Arquivo", 180, false, m -> m.arquivo()));
        tabela.getColumns().add(criarColuna("Estações (n)", 110, true, m -> String.valueOf(m.estacoes())));
        tabela.getColumns().add(criarColuna("Trechos", 100, true, m -> String.valueOf(m.trechos())));
        tabela.getColumns().add(criarColuna("Operações (n³)", 150, true,
                m -> String.format("%,d", operacoes(m.estacoes()))));
        tabela.getColumns().add(criarColuna("Tempo médio", 150, true,
                m -> String.format("%.1f µs", m.mediaMicros())));
        tabela.getColumns().add(criarColuna("Tempo (× o menor)", 160, true,
                m -> String.format("%.1f×", m.mediaMicros() / menor().mediaMicros())));
        tabela.getColumns().add(criarColuna("n³ (× o menor)", 150, true,
                m -> String.format("%.0f×", (double) operacoes(m.estacoes()) / operacoes(menor().estacoes()))));

        tabela.setPlaceholder(new Label("Aguardando a medição..."));
        tabela.setPrefHeight(230);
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

    // ===== Medição =====

    private void medir() {
        botaoMedir.setDisable(true);
        indicador.setVisible(true);
        status.setText("Medindo... leva alguns segundos.");
        resumo.setText("");
        tabela.getItems().clear();

        long inicio = System.nanoTime();

        // A medição roda em outra thread: assim a janela não trava enquanto o algoritmo é executado
        Task<List<Medicao>> tarefa = new Task<>() {
            @Override
            protected List<Medicao> call() {
                return MedidorTempo.medirPasta(PASTA_DADOS, REPETICOES);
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
        medicoes = resultado;
        tabela.getItems().setAll(resultado);
        finalizar();

        if (resultado.isEmpty()) {
            status.setText("Nenhum arquivo .json válido na pasta \"" + PASTA_DADOS + "\".");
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

    private Medicao menor() {
        return medicoes.get(0);
    }

    private long operacoes(int estacoes) {
        return (long) estacoes * estacoes * estacoes; // o Floyd-Warshall tem 3 laços aninhados: n × n × n
    }
}