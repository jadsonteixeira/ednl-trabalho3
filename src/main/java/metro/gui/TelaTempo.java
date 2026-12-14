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

    // >>> AJUSTE AQUI: a comparação usa só estes três arquivos (qualquer outro .json da pasta é ignorado)
    private static final List<String> ARQUIVOS = List.of("metro-10.json", "metro-20.json", "metro-50.json");

    private static final int REPETICOES = 1000; // execuções em cada lote de medição

    private final TableView<Medicao> tabela = new TableView<>();
    private final ProgressIndicator indicador = new ProgressIndicator();
    private final Label status = new Label();
    private final Label resumo = new Label();
    private final Button botaoMedir = new Button("Medir novamente");

    // >>> AJUSTE AQUI: o campo "medicoes" e o método "menor()" foram removidos,
    // pois só serviam para as colunas "× o menor", que saíram da tabela.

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

        // >>> AJUSTE AQUI: texto da nota agora fala em segundos (antes citava microssegundos)
        Label nota = new Label("Tempos em segundos, por execução do algoritmo. Cada tempo é a mediana de "
                + MedidorTempo.LOTES + " lotes de " + REPETICOES + " execuções, medidos depois de um"
                + " aquecimento da JVM. Por isso os valores variam um pouco de uma medição para outra.");
        nota.getStyleClass().add("resultado-info");
        nota.setWrapText(true);

        VBox painel = new VBox(14,
                Componentes.criarTituloPainel("Comparação do Floyd-Warshall entre os arquivos"),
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
        // >>> AJUSTE AQUI: agora são só 4 colunas (saíram Trechos, "Tempo × o menor" e "n³ × o menor"),
        // e o tempo médio aparece em segundos (microssegundos dividido por 1.000.000)
        tabela.getColumns().add(criarColuna("Arquivo", 300, false, m -> m.arquivo()));
        tabela.getColumns().add(criarColuna("Estações (n)", 240, true, m -> String.valueOf(m.estacoes())));
        tabela.getColumns().add(criarColuna("Operações (n³)", 290, true,
                m -> String.format("%,d", operacoes(m.estacoes()))));
        tabela.getColumns().add(criarColuna("Tempo médio", 340, true,
                m -> String.format("%.7f s", m.mediaMicros() / 1_000_000.0)));

        tabela.setPlaceholder(new Label("Aguardando a medição..."));

        // >>> AJUSTE AQUI: tabela maior (antes: altura 230 e letra e linhas no tamanho padrão)
        tabela.setStyle("-fx-font-size: 17px;"); // letra maior
        tabela.setFixedCellSize(56);             // altura de cada linha
        tabela.setPrefHeight(300);               // altura total da tabela
        tabela.setMinHeight(300);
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
                // >>> AJUSTE AQUI: antes chamava MedidorTempo.medirPasta(PASTA_DADOS, REPETICOES)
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
        // >>> AJUSTE AQUI: removida a linha "medicoes = resultado;"
        tabela.getItems().setAll(resultado);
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
}