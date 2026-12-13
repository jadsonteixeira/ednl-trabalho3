package metro.gui;

import java.util.List;
import java.util.function.Function;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import metro.Estacao;
import metro.Grafo;
import metro.Trecho;

public class TelaTrechos extends VBox {

    private final Grafo grafo;
    private final PainelGrafo painelGrafo;
    private final TableView<Trecho> tabela = new TableView<>();
    private final Label rotuloFiltro = new Label();

    // A tabela mostra esta "visão filtrada" da lista de todos os trechos
    private final FilteredList<Trecho> trechosFiltrados;

    public TelaTrechos(Grafo grafo, Runnable aoVoltar) {
        this.grafo = grafo;
        this.painelGrafo = new PainelGrafo(grafo);
        this.trechosFiltrados = new FilteredList<>(
                FXCollections.observableArrayList(grafo.getTrechosDiretos()));
        getStyleClass().add("tela");

        HBox corpo = criarCorpo();
        VBox.setVgrow(corpo, Priority.ALWAYS);

        getChildren().addAll(
                Componentes.criarCabecalho(
                        "Trechos diretos",
                        grafo.getTrechosDiretos().size()
                                + " ligações diretas entre estações, e cada uma vale nos dois sentidos",
                        aoVoltar),
                corpo);

        mostrarTodos(); // estado inicial: sem filtro e sem destaque
    }

    // ===== Layout =====

    private HBox criarCorpo() {
        rotuloFiltro.getStyleClass().add("resultado-info");
        rotuloFiltro.setWrapText(true);

        VBox painelTabela = new VBox(12,
                Componentes.criarTituloPainel("Trechos diretos (arestas)"),
                rotuloFiltro,
                criarTabela());
        painelTabela.getStyleClass().add("painel");
        painelTabela.setMinWidth(580);
        painelTabela.setPrefWidth(580);

        VBox.setVgrow(painelGrafo, Priority.ALWAYS);

        // Clicar numa estação do desenho filtra a tabela só com os trechos dela
        painelGrafo.setAoClicarEstacao(this::filtrarPorEstacao);

        // Clicar em área vazia do desenho volta a mostrar todos os trechos
        painelGrafo.setOnMouseClicked(evento -> mostrarTodos());

        VBox painelDireito = new VBox(12,
                Componentes.criarTituloPainel("Grafo da rede (selecione um trecho na tabela para destacá-lo)"),
                painelGrafo,
                PainelGrafo.criarLegenda());
        painelDireito.getStyleClass().add("painel");
        HBox.setHgrow(painelDireito, Priority.ALWAYS);

        HBox corpo = new HBox(20, painelTabela, painelDireito);
        corpo.setPadding(new Insets(0, 32, 24, 32));
        return corpo;
    }

    // ===== Tabela =====

    private TableView<Trecho> criarTabela() {
        tabela.getColumns().add(criarColunaTexto("Estação 1", 200, trecho -> descrever(trecho.getOrigem())));
        tabela.getColumns().add(criarColunaTexto("Estação 2", 200, trecho -> descrever(trecho.getDestino())));
        tabela.getColumns().add(criarColunaDistancia());

        // SortedList permite ordenar clicando no cabeçalho, mesmo com o filtro ativo
        SortedList<Trecho> ordenados = new SortedList<>(trechosFiltrados);
        ordenados.comparatorProperty().bind(tabela.comparatorProperty());
        tabela.setItems(ordenados);

        // Ao selecionar um trecho, destacamos essa aresta no grafo
        // (reaproveitamos o destaque de "caminho" com apenas duas estações)
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antigo, selecionado) -> {
            if (selecionado == null) {
                painelGrafo.setCaminho(List.of());
            } else {
                int origem = grafo.indiceDe(selecionado.getOrigem());
                int destino = grafo.indiceDe(selecionado.getDestino());
                painelGrafo.setCaminho(List.of(origem, destino));
            }
        });

        VBox.setVgrow(tabela, Priority.ALWAYS);
        return tabela;
    }

    private TableColumn<Trecho, String> criarColunaTexto(String titulo, double largura,
                                                         Function<Trecho, String> valor) {
        TableColumn<Trecho, String> coluna = new TableColumn<>(titulo);
        coluna.setPrefWidth(largura);
        coluna.setCellValueFactory(celula -> new SimpleStringProperty(valor.apply(celula.getValue())));
        return coluna;
    }

    // Coluna numérica: guarda o número (para ordenar certo) e só formata na hora de exibir
    private TableColumn<Trecho, Double> criarColunaDistancia() {
        TableColumn<Trecho, Double> coluna = new TableColumn<>("Distância");
        coluna.setPrefWidth(130);
        coluna.setCellValueFactory(celula -> new SimpleObjectProperty<>(celula.getValue().getDistanciaKm()));
        coluna.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double km, boolean vazia) {
                super.updateItem(km, vazia);
                setText((vazia || km == null) ? null : String.format("%.1f km", km));
            }
        });
        return coluna;
    }

    // "Nome (SIGLA)" a partir da sigla guardada no trecho
    private String descrever(String sigla) {
        Estacao estacao = grafo.getEstacoes().get(grafo.indiceDe(sigla));
        return estacao.getNome() + " (" + estacao.getSigla() + ")";
    }

    // ===== Filtro =====

    private void filtrarPorEstacao(Estacao estacao) {
        String sigla = estacao.getSigla();

        tabela.getSelectionModel().clearSelection();
        trechosFiltrados.setPredicate(trecho ->
                trecho.getOrigem().equals(sigla) || trecho.getDestino().equals(sigla));

        painelGrafo.setEstacaoSelecionada(grafo.indiceDe(sigla)); // destaca os trechos dela no desenho
        painelGrafo.setCaminho(List.of());

        int total = trechosFiltrados.size();
        rotuloFiltro.setText((total == 1 ? "1 trecho ligado a " : total + " trechos ligados a ")
                + estacao.getNome() + " (" + sigla + "). Clique numa área vazia do grafo para ver todos.");
    }

    private void mostrarTodos() {
        tabela.getSelectionModel().clearSelection();
        trechosFiltrados.setPredicate(trecho -> true);

        painelGrafo.setEstacaoSelecionada(-1);
        painelGrafo.setCaminho(List.of());

        rotuloFiltro.setText("Mostrando todos os " + trechosFiltrados.size()
                + " trechos. Clique numa estação do grafo para ver só os dela.");
    }
}