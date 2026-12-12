package metro.gui;

import java.util.function.Function;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import metro.Estacao;
import metro.Grafo;

public class TelaEstacoes extends VBox {

    private final Grafo grafo;
    private final TableView<Estacao> tabela = new TableView<>();
    private final PainelGrafo painelGrafo; // área onde o grafo é desenhado

    public TelaEstacoes(Grafo grafo, Runnable aoVoltar) {
        this.grafo = grafo;
        this.painelGrafo = new PainelGrafo(grafo);
        getStyleClass().add("tela");

        HBox corpo = criarCorpo();
        VBox.setVgrow(corpo, Priority.ALWAYS);

        getChildren().addAll(criarCabecalho(aoVoltar), corpo);
    }

    // ===== Cabeçalho: botão voltar + título + contagem =====
    private HBox criarCabecalho(Runnable aoVoltar) {
        Button voltar = new Button("←  Voltar");
        voltar.getStyleClass().add("botao-voltar");
        voltar.setOnAction(evento -> aoVoltar.run());

        Label titulo = new Label("Estações da rede");
        titulo.getStyleClass().add("tela-titulo");

        Label subtitulo = new Label(grafo.getTamanho() + " estações (vértices) e "
                + grafo.getTrechosDiretos().size() + " trechos diretos (arestas)");
        subtitulo.getStyleClass().add("tela-subtitulo");

        HBox cabecalho = new HBox(20, voltar, new VBox(2, titulo, subtitulo));
        cabecalho.getStyleClass().add("tela-cabecalho");
        return cabecalho;
    }

    // ===== Corpo: tabela à esquerda, grafo à direita =====
    private HBox criarCorpo() {
        VBox painelTabela = new VBox(12, criarTituloPainel("Estações (vértices)"), criarTabela());
        painelTabela.getStyleClass().add("painel");
        painelTabela.setMinWidth(580);
        painelTabela.setPrefWidth(580);

        VBox.setVgrow(painelGrafo, Priority.ALWAYS);

        // Clicar numa estação do desenho seleciona a linha correspondente da tabela
        painelGrafo.setAoClicarEstacao(estacao -> {
            tabela.getSelectionModel().select(estacao);
            tabela.scrollTo(estacao);
        });

        // Clicar em área vazia do desenho remove a seleção
        painelGrafo.setOnMouseClicked(evento -> tabela.getSelectionModel().clearSelection());

        VBox painelDireito = new VBox(12,
                criarTituloPainel("Grafo da rede (linhas = trechos, números = km)"),
                painelGrafo,
                PainelGrafo.criarLegenda());
        painelDireito.getStyleClass().add("painel");
        HBox.setHgrow(painelDireito, Priority.ALWAYS);

        HBox corpo = new HBox(20, painelTabela, painelDireito);
        corpo.setPadding(new Insets(0, 32, 24, 32));
        return corpo;
    }

    private Label criarTituloPainel(String texto) {
        Label titulo = new Label(texto);
        titulo.getStyleClass().add("painel-titulo");
        return titulo;
    }

    // ===== Tabela de estações =====
    private TableView<Estacao> criarTabela() {
        tabela.getColumns().add(criarColuna("Sigla", 70, Estacao::getSigla));
        tabela.getColumns().add(criarColuna("Nome", 200, Estacao::getNome));
        tabela.getColumns().add(criarColuna("Bairro", 160, Estacao::getBairro));
        tabela.getColumns().add(criarColuna("Linhas", 120, e -> String.join(", ", e.getLinhas())));

        tabela.getItems().setAll(grafo.getEstacoes());

        // Quando a seleção muda, avisamos o painel para destacar a estação
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antiga, selecionada) -> {
            int indice = (selecionada == null) ? -1 : grafo.indiceDe(selecionada.getSigla());
            painelGrafo.setEstacaoSelecionada(indice);
        });

        VBox.setVgrow(tabela, Priority.ALWAYS);
        return tabela;
    }

    // Cria uma coluna de texto; "valor" diz qual dado da estação aparece nela
    private TableColumn<Estacao, String> criarColuna(String titulo, double largura, Function<Estacao, String> valor) {
        TableColumn<Estacao, String> coluna = new TableColumn<>(titulo);
        coluna.setPrefWidth(largura);
        coluna.setCellValueFactory(celula -> new SimpleStringProperty(valor.apply(celula.getValue())));
        return coluna;
    }
}