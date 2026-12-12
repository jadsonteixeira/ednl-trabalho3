package metro.gui;

import java.util.function.Function;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.layout.VBox;
import metro.Estacao;
import metro.Grafo;
import metro.Trecho;

public class TelaEstacoes extends VBox {

    private static final Color COR_AZUL = Color.web("#1E5BB8");
    private static final Color COR_VERDE = Color.web("#0A9B4B");
    private static final Color COR_AMARELA = Color.web("#F5B800");
    private static final Color COR_VERMELHA = Color.web("#E3262E");
    private static final Color COR_INTEGRACAO = Color.web("#0B2A5B");

    private final Grafo grafo;
    private final TableView<Estacao> tabela = new TableView<>();
    private final Pane painelGrafo = new Pane(); // área onde o grafo é desenhado

    // Posição (na lista do grafo) da estação selecionada; -1 = nenhuma
    private int indiceSelecionado = -1;

    public TelaEstacoes(Grafo grafo, Runnable aoVoltar) {
        this.grafo = grafo;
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

        painelGrafo.getStyleClass().add("painel-grafo");
        painelGrafo.setMinSize(0, 0);
        VBox.setVgrow(painelGrafo, Priority.ALWAYS);

        // Redesenha o grafo quando o tamanho da área muda (inclusive na primeira vez que aparece)
        painelGrafo.widthProperty().addListener((obs, antigo, novo) -> desenharGrafo());
        painelGrafo.heightProperty().addListener((obs, antigo, novo) -> desenharGrafo());

        // Clicar em área vazia do desenho remove a seleção
        painelGrafo.setOnMouseClicked(evento -> tabela.getSelectionModel().clearSelection());

        VBox painelDireito = new VBox(12,
                criarTituloPainel("Grafo da rede (linhas = trechos, números = km)"),
                painelGrafo,
                criarLegenda());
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

        // Quando a seleção muda, guardamos qual estação é e redesenhamos o grafo
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antiga, selecionada) -> {
            indiceSelecionado = (selecionada == null) ? -1 : grafo.indiceDe(selecionada.getSigla());
            desenharGrafo();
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

    // ===== Desenho do grafo =====
    private void desenharGrafo() {
        painelGrafo.getChildren().clear();

        double largura = painelGrafo.getWidth();
        double altura = painelGrafo.getHeight();
        if (largura < 100 || altura < 100) {
            return; // a área ainda não tem tamanho
        }

        int total = grafo.getTamanho();
        boolean poucasEstacoes = total <= 20;
        double raioVertice = poucasEstacoes ? 15 : 10;   // com muitas estações, círculos menores
        double tamanhoFonte = poucasEstacoes ? 11 : 8;
        double raioCircunferencia = Math.min(largura, altura) / 2 - raioVertice - 25;

        // Layout circular: cada estação ganha uma posição numa circunferência
        double[] x = new double[total];
        double[] y = new double[total];
        for (int i = 0; i < total; i++) {
            double angulo = 2 * Math.PI * i / total - Math.PI / 2; // a primeira fica no topo
            x[i] = largura / 2 + raioCircunferencia * Math.cos(angulo);
            y[i] = altura / 2 + raioCircunferencia * Math.sin(angulo);
        }

        // 1º as arestas (ficam atrás dos círculos)
        for (Trecho trecho : grafo.getTrechosDiretos()) {
            int origem = grafo.indiceDe(trecho.getOrigem());
            int destino = grafo.indiceDe(trecho.getDestino());
            boolean destacada = (origem == indiceSelecionado || destino == indiceSelecionado);

            Line linha = new Line(x[origem], y[origem], x[destino], y[destino]);
            linha.setStroke(destacada ? Color.web("#1565C0") : Color.web("#9FB2CC"));
            linha.setStrokeWidth(destacada ? 4 : 2);
            painelGrafo.getChildren().add(linha);

            if (poucasEstacoes) { // o peso só aparece quando cabe sem poluir
                Text peso = new Text(String.format("%.1f", trecho.getDistanciaKm()));
                peso.setFont(Font.font("System", FontWeight.BOLD, 11));
                peso.setFill(Color.web("#4A5A75"));
                peso.setX((x[origem] + x[destino]) / 2 - peso.getLayoutBounds().getWidth() / 2);
                peso.setY((y[origem] + y[destino]) / 2);
                peso.setMouseTransparent(true);
                painelGrafo.getChildren().add(peso);
            }
        }

        // 2º os vértices (círculo com a sigla dentro)
        for (int i = 0; i < total; i++) {
            Estacao estacao = grafo.getEstacoes().get(i);
            boolean selecionada = (i == indiceSelecionado);

            Circle circulo = new Circle(x[i], y[i], raioVertice);
            circulo.setFill(selecionada ? Color.web("#EAF2FF") : Color.WHITE);
            circulo.setStroke(corDaEstacao(estacao));
            circulo.setStrokeWidth(selecionada ? 6 : (poucasEstacoes ? 4 : 3));
            circulo.setCursor(Cursor.HAND);
            circulo.setOnMouseClicked(evento -> {
                tabela.getSelectionModel().select(estacao);
                tabela.scrollTo(estacao);
                evento.consume(); // não deixa o clique "vazar" para o painel
            });

            Text sigla = new Text(estacao.getSigla());
            sigla.setFont(Font.font("System", FontWeight.BOLD, tamanhoFonte));
            sigla.setFill(COR_INTEGRACAO);
            sigla.setX(x[i] - sigla.getLayoutBounds().getWidth() / 2);
            sigla.setY(y[i] + tamanhoFonte / 3);
            sigla.setMouseTransparent(true); // o clique passa para o círculo

            painelGrafo.getChildren().addAll(circulo, sigla);
        }
    }

    // Integração = azul-escuro; senão, a cor da única linha da estação
    private Color corDaEstacao(Estacao estacao) {
        if (estacao.getLinhas().isEmpty()) {
            return Color.GRAY;
        }
        if (estacao.isIntegracao()) {
            return COR_INTEGRACAO;
        }
        return switch (estacao.getLinhas().get(0)) {
            case "Azul" -> COR_AZUL;
            case "Verde" -> COR_VERDE;
            case "Amarela" -> COR_AMARELA;
            case "Vermelha" -> COR_VERMELHA;
            default -> Color.GRAY;
        };
    }

    // ===== Legenda das cores =====
    private HBox criarLegenda() {
        HBox legenda = new HBox(20,
                criarItemLegenda("Azul", COR_AZUL),
                criarItemLegenda("Verde", COR_VERDE),
                criarItemLegenda("Amarela", COR_AMARELA),
                criarItemLegenda("Vermelha", COR_VERMELHA),
                criarItemLegenda("Integração", COR_INTEGRACAO));
        legenda.setAlignment(Pos.CENTER);
        return legenda;
    }

    private HBox criarItemLegenda(String texto, Color cor) {
        Circle marcador = new Circle(7, Color.WHITE);
        marcador.setStroke(cor);
        marcador.setStrokeWidth(3);

        HBox item = new HBox(6, marcador, new Label(texto));
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }
}
